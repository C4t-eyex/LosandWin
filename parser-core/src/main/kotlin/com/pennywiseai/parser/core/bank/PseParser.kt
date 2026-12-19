package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.TransactionType
import java.math.BigDecimal

/**
 * Parser del correo "PSE - Transacción Aprobada" (ACH Colombia) de un pago hecho por PSE.
 *
 * El correo llega como notificación de Gmail (alias "PSE"); no hay SMS. Es el respaldo de
 * los avisos del banco: el SMS del banco trae la cuenta y esta fila se descarta si ya existe.
 *
 * Forma (2026), con la etiqueta de cada dato:
 * - "PSE - Transacción Aprobada ✅ CUS 000000000"
 * - "Valor: $ 195.005,00  Empresa: EMPRESA EJEMPLO  Descripción: FACTURA WEB PSE  Fecha de la transacción: 02/12/2026"
 *
 * Se ignoran las transacciones rechazadas, fallidas o pendientes (el estado va en el asunto).
 */
class PseParser : BankParser() {

    override fun getBankName() = "PSE"

    override fun canHandle(sender: String): Boolean = sender.trim() == ALIAS

    override fun getCurrency() = "COP"

    override fun isTransactionMessage(message: String): Boolean =
        APROBADA.containsMatchIn(message) && VALOR.containsMatchIn(message) && EMPRESA.containsMatchIn(message)

    override fun extractAmount(message: String): BigDecimal? =
        VALOR.find(message)?.groupValues?.get(1)?.let { montoColombiano(it) }

    // PSE es un pago: siempre sale plata.
    override fun extractTransactionType(message: String): TransactionType? = TransactionType.EXPENSE

    override fun extractMerchant(message: String, sender: String): String? =
        EMPRESA.find(message)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

    override fun extractReference(message: String): String? =
        CUS.find(message)?.groupValues?.get(1)

    private companion object {
        const val ALIAS = "PSE"

        // El estado "Aprobada" va en el asunto; rechazada/fallida/pendiente no lo traen.
        val APROBADA = Regex("""transacci[oó]n\s+aprobada""", RegexOption.IGNORE_CASE)
        val VALOR = Regex("""Valor:\s*\$?\s?([0-9][0-9.,]*)""", RegexOption.IGNORE_CASE)
        // La empresa llega hasta la etiqueta siguiente o el fin de la línea.
        val EMPRESA = Regex("""Empresa:\s*(.+?)(?=\s+Descripci[oó]n:|\s+Fecha\s+de\s+la\s+transacci[oó]n:|\s*[\r\n]|$)""", RegexOption.IGNORE_CASE)
        val CUS = Regex("""CUS\s*:?\s*([0-9]+)""", RegexOption.IGNORE_CASE)

        /** "195.005,00" o "195,005.00" (el último separador es el decimal) y "10.000" (miles). */
        fun montoColombiano(texto: String): BigDecimal? {
            val limpio = texto.trimEnd('.', ',')
            val normal = when {
                Regex("""\d{1,3}(\.\d{3})+(,\d+)?""").matches(limpio) -> limpio.replace(".", "").replace(",", ".")
                Regex("""\d{1,3}(,\d{3})+(\.\d+)?""").matches(limpio) -> limpio.replace(",", "")
                else -> limpio.replace(",", ".")
            }
            return normal.toBigDecimalOrNull()
        }
    }
}
