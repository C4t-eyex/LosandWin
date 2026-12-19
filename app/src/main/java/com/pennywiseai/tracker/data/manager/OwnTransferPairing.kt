package com.pennywiseai.tracker.data.manager

import com.pennywiseai.tracker.data.database.entity.TransactionEntity
import com.pennywiseai.tracker.data.database.entity.TransactionType
import com.pennywiseai.tracker.data.repository.TransactionRepository
import java.text.Normalizer
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * LosandWin: plata que pasas de una cuenta tuya a otra de OTRO banco (Bancolombia → Nequi → Nu)
 * llega como un gasto en una y un ingreso en la otra, cada uno por su canal. Si los dos
 * avisos son del mismo monto y llegan con pocos minutos de diferencia, se marcan como una
 * sola transferencia: así no cuentan como gasto ni como ingreso.
 */
@Singleton
class OwnTransferPairing @Inject constructor(
    private val transactionRepository: TransactionRepository
) {
    /** Si la fila [id] tiene su otra mitad en otro banco, las enlaza como transferencia; devuelve si lo hizo. */
    suspend fun pairIfOwnTransfer(id: Long): Boolean {
        val row = transactionRepository.getTransactionById(id) ?: return false
        if (!isCandidate(row)) return false
        val candidates = transactionRepository.getTransactionByAmountAndDate(
            row.amount, row.dateTime.minus(WINDOW), row.dateTime.plus(WINDOW)
        )
        val other = pickCounterpart(row, candidates) ?: return false
        val (expense, income) = if (row.transactionType == TransactionType.EXPENSE) row to other else other to row
        return transactionRepository.markAsTransferPair(expense, income)
    }

    companion object {
        val WINDOW: Duration = Duration.ofMinutes(5)

        // Nombres que no dicen quién es la otra parte: no sirven para descartar un par.
        private val generic = setOf("transferencia", "envio nequi", "bre-b nequi", "nequi", "nu", "bancolombia")

        private fun isCandidate(row: TransactionEntity): Boolean =
            !row.isDeleted && row.transferPairId == null && row.loanId == null && row.bankName != null &&
                (row.transactionType == TransactionType.EXPENSE || row.transactionType == TransactionType.INCOME)

        /** La mitad de [row] entre [candidates], o null si no hay una única y clara. */
        fun pickCounterpart(row: TransactionEntity, candidates: List<TransactionEntity>): TransactionEntity? {
            if (!isCandidate(row)) return null
            val wanted = if (row.transactionType == TransactionType.EXPENSE) TransactionType.INCOME else TransactionType.EXPENSE
            val fits = candidates.filter {
                it.id != row.id && isCandidate(it) && it.transactionType == wanted &&
                    it.currency.equals(row.currency, ignoreCase = true) &&
                    it.amount.compareTo(row.amount) == 0 &&
                    !it.bankName.equals(row.bankName, ignoreCase = true) &&
                    abs(Duration.between(it.dateTime, row.dateTime).seconds) <= WINDOW.seconds &&
                    namesCompatible(row.merchantName, it.merchantName)
            }
            if (fits.isEmpty()) return null
            val gaps = fits.map { abs(Duration.between(it.dateTime, row.dateTime).seconds) }
            val best = gaps.min()
            // Dos candidatos igual de cercanos: no se adivina.
            return fits.filterIndexed { i, _ -> gaps[i] == best }.singleOrNull()
        }

        /** Dos nombres reales deben coincidir (un nombre enmascarado "Mar*****" coincide por el inicio); uno genérico no descarta. */
        fun namesCompatible(a: String, b: String): Boolean {
            val x = normalize(a)
            val y = normalize(b)
            if (x in generic || y in generic || x.isBlank() || y.isBlank()) return true
            val xs = x.split(' ').filter { it.isNotBlank() }
            val ys = y.split(' ').filter { it.isNotBlank() }
            if (xs.size != ys.size) return false
            return xs.zip(ys).all { (p, q) -> wordMatches(p, q) }
        }

        private fun wordMatches(p: String, q: String): Boolean {
            val mp = p.indexOf('*')
            val mq = q.indexOf('*')
            return when {
                mp < 0 && mq < 0 -> p == q
                mp >= 0 && mq >= 0 -> p.take(mp.coerceAtMost(mq)) == q.take(mp.coerceAtMost(mq))
                mp >= 0 -> q.startsWith(p.take(mp))
                else -> p.startsWith(q.take(mq))
            }
        }

        private fun normalize(name: String): String =
            Normalizer.normalize(name, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase().trim()
    }
}
