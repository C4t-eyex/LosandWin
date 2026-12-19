package com.pennywiseai.tracker.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.pennywiseai.parser.core.bank.BankParserFactory
import com.pennywiseai.tracker.data.email.BankEmailText
import com.pennywiseai.tracker.data.email.EmailImportPreferences
import com.pennywiseai.tracker.data.email.GmailImapClient
import com.pennywiseai.tracker.data.manager.OwnTransferPairing
import com.pennywiseai.tracker.data.manager.SmsTransactionProcessor
import com.pennywiseai.tracker.data.manager.TransactionDeduplication
import com.pennywiseai.tracker.data.mapper.toEntity
import com.pennywiseai.tracker.data.repository.TransactionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Date
import javax.mail.AuthenticationFailedException
import javax.mail.MessagingException

/**
 * LosandWin "Leer correo": trae de Gmail las alertas del banco y registra los
 * movimientos que no llegaron por SMS. Un movimiento que ya entró por SMS o por
 * notificación no se duplica (mismo banco, comercio y monto en ±30 minutos).
 */
@HiltWorker
class EmailImportWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val preferences: EmailImportPreferences,
    private val client: GmailImapClient,
    private val processor: SmsTransactionProcessor,
    private val transactionRepository: TransactionRepository,
    private val ownTransferPairing: OwnTransferPairing
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val (address, password) = preferences.account() ?: return Result.failure()
        val now = System.currentTimeMillis()
        // Primera vez: últimos 3 días. Después: desde la revisión anterior, con 1 hora de margen.
        val since = preferences.lastCheckAt.first()?.minus(OVERLAP_MS) ?: (now - FIRST_LOOKBACK_MS)

        val emails = try {
            withContext(Dispatchers.IO) {
                client.fetch(address, password, BankEmailText.BANCOLOMBIA_FROM, Date(since))
            }
        } catch (e: AuthenticationFailedException) {
            Log.w(TAG, "Gmail rechazó la contraseña de aplicación")
            return Result.failure()
        } catch (e: MessagingException) {
            Log.w(TAG, "No se pudo leer el correo", e)
            return Result.retry()
        }

        var added = 0
        for (email in emails.sortedBy { it.receivedAtMillis }) {
            val sender = BankEmailText.smsSenderFor(email.from) ?: continue
            val body = BankEmailText.smsBody(email.body)
            if (body == null) {
                Log.d(TAG, "Alerta sin texto de movimiento")
                continue
            }
            if (alreadyBooked(sender, body, email.receivedAtMillis)) continue
            val result = processor.processAndSaveTransaction(sender, body, email.receivedAtMillis)
            // Solo el motivo: el texto del correo no va al registro del sistema.
            if (result.success && result.transactionId != null) {
                added++
                runCatching { ownTransferPairing.pairIfOwnTransfer(result.transactionId) }
            } else Log.d(TAG, "No se registró: ${result.reason}")
        }
        preferences.recordCheck(now, added)
        Log.d(TAG, "Correo revisado: ${emails.size} alertas, $added movimientos nuevos")
        return Result.success()
    }

    // Igual que el lector de notificaciones: mismo hash, o mismo cargo cerca en el tiempo.
    private suspend fun alreadyBooked(sender: String, body: String, timestamp: Long): Boolean {
        val parsed = BankParserFactory.getParsers(sender)
            .firstNotNullOfOrNull { it.parse(body, sender, timestamp) } ?: return false
        val incoming = parsed.toEntity()
        if (incoming.transactionHash?.let { transactionRepository.getTransactionByHash(it) } != null) return true
        val nearby = transactionRepository.getTransactionByAmountAndDate(
            parsed.amount,
            incoming.dateTime.minusMinutes(DUPLICATE_WINDOW_MIN),
            incoming.dateTime.plusMinutes(DUPLICATE_WINDOW_MIN)
        )
        return nearby.any { TransactionDeduplication.isSameCharge(it, incoming) }
    }

    companion object {
        private const val TAG = "EmailImport"
        private const val OVERLAP_MS = 60 * 60 * 1000L
        private const val FIRST_LOOKBACK_MS = 3 * 24 * 60 * 60 * 1000L
        // El correo puede llegar varios minutos después del SMS del mismo movimiento.
        private const val DUPLICATE_WINDOW_MIN = 30L
    }
}
