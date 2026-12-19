package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.TransactionType
import java.math.BigDecimal

/**
 * Parser de las notificaciones de la app de Nu Colombia (no manda SMS de movimientos).
 *
 * El alias "Nu" lo pone BankNotificationConfig; no hay remitente SMS.
 * Idioma: español. Moneda: COP. Los montos usan punto de miles y coma decimal.
 *
 * Formas vistas (2026), título + texto de la notificación:
 * - "Recibiste 1,00 en tu cuenta" / "Te llegó dinero de NOMBRE APELLIDO con tu llave."
 * - "Enviaste $1.000,00" / "Le enviaste a Mar***** Duq**** en su cuenta de Bancolombia." (nombre enmascarado)
 */
class NuParser : BankParser() {

    override fun getBankName() = "Nu"

    override fun canHandle(sender: String): Boolean = sender.trim() == ALIAS

    override fun getCurrency() = "COP"

    override fun isTransactionMessage(message: String): Boolean {
        if (isNonTransactionMessage(message)) return false
        return RECIBIDO.containsMatchIn(message) || ENVIADO.containsMatchIn(message)
    }

    override fun extractAmount(message: String): BigDecimal? {
        val texto = (RECIBIDO.find(message) ?: ENVIADO.find(message))?.groupValues?.get(1)?.trimEnd('.', ',') ?: return null
        return texto.replace(".", "").replace(",", ".").toBigDecimalOrNull()
    }

    override fun extractTransactionType(message: String): TransactionType? =
        when {
            RECIBIDO.containsMatchIn(message) -> TransactionType.INCOME
            ENVIADO.containsMatchIn(message) -> TransactionType.EXPENSE
            else -> null
        }

    override fun extractMerchant(message: String, sender: String): String? =
        DESTINATARIO.find(message)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() && !RECIBIDO.containsMatchIn(message) }
            ?: REMITENTE.find(message)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() } ?: "Nu"

    private companion object {
        const val ALIAS = "Nu"

        // "Recibiste 1,00 en tu cuenta" (el monto puede traer "$" y puntos de miles)
        val RECIBIDO = Regex("""recibiste\s+\$?\s?([0-9][0-9.,]*)\s+en\s+tu\s+cuenta""", RegexOption.IGNORE_CASE)

        // "Enviaste $1.000,00" (el texto dice a quién: "Le enviaste a Mar***** … en su cuenta de Bancolombia.")
        val ENVIADO = Regex("""\benviaste\s+\$?\s?([0-9][0-9.,]*)""", RegexOption.IGNORE_CASE)
        val DESTINATARIO = Regex("""le\s+enviaste\s+a\s+(.+?)\s+en\s+su\s+cuenta""", RegexOption.IGNORE_CASE)
        // "Te llegó dinero de NOMBRE con tu llave."
        val REMITENTE = Regex("""lleg[oó]\s+dinero\s+de\s+(.+?)\s+con\s+tu\s+llave""", RegexOption.IGNORE_CASE)
    }
}
