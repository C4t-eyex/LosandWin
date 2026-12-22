package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.ParsedTransaction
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
 * - "Compra aprobada por $44.000,00" / "Tu compra en COMERCIO por $44.000,00 con tu tarjeta
 *   terminada en 1234 ha sido APROBADA." (tarjeta de crédito)
 * - "Enviaste $1.000,00" / "Le enviaste a Mar***** Duq**** en su cuenta de Bancolombia." (nombre enmascarado)
 */
class NuParser : BankParser() {

    override fun getBankName() = "Nu"

    override fun canHandle(sender: String): Boolean = sender.trim() == ALIAS || sender.trim() == WALLET

    /**
     * El texto de una compra no trae fecha: dos compras iguales solo se distinguen por la hora
     * de la notificación, que va en el hash (prefijo "at:").
     */
    override fun parse(smsBody: String, sender: String, timestamp: Long): ParsedTransaction? {
        val parsed = super.parse(smsBody, sender, timestamp) ?: return null
        if (parsed.type != TransactionType.CREDIT) return parsed
        return parsed.copy(transactionHash = "at:$timestamp:${parsed.generateTransactionId()}")
    }

    override fun getCurrency() = "COP"

    override fun isTransactionMessage(message: String): Boolean {
        if (isNonTransactionMessage(message)) return false
        return RECIBIDO.containsMatchIn(message) || ENVIADO.containsMatchIn(message) || COMPRA.containsMatchIn(message) || PAGO_WALLET.containsMatchIn(message)
    }

    override fun extractAmount(message: String): BigDecimal? {
        // Wallet escribe los miles con coma ("COP 44,000").
        PAGO_WALLET.find(message)?.let { return it.groupValues[2].replace(",", "").toBigDecimalOrNull() }
        val match = COMPRA.find(message)?.groups?.get(2) ?: (RECIBIDO.find(message) ?: ENVIADO.find(message))?.groups?.get(1)
        val texto = match?.value?.trimEnd('.', ',') ?: return null
        return texto.replace(".", "").replace(",", ".").toBigDecimalOrNull()
    }

    override fun extractTransactionType(message: String): TransactionType? =
        when {
            COMPRA.containsMatchIn(message) || PAGO_WALLET.containsMatchIn(message) -> TransactionType.CREDIT
            RECIBIDO.containsMatchIn(message) -> TransactionType.INCOME
            ENVIADO.containsMatchIn(message) -> TransactionType.EXPENSE
            else -> null
        }

    override fun extractAccountLast4(message: String): String? = COMPRA.find(message)?.groupValues?.get(3) ?: PAGO_WALLET.find(message)?.groupValues?.get(3)

    override fun detectIsCard(message: String): Boolean =
        COMPRA.containsMatchIn(message) || PAGO_WALLET.containsMatchIn(message)

    override fun extractMerchant(message: String, sender: String): String? =
        (COMPRA.find(message) ?: PAGO_WALLET.find(message))?.groupValues?.get(1)?.trim() ?: DESTINATARIO.find(message)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() && !RECIBIDO.containsMatchIn(message) }
            ?: REMITENTE.find(message)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() } ?: "Nu"

    private companion object {
        const val ALIAS = "Nu"

        // "Recibiste 1,00 en tu cuenta" (el monto puede traer "$" y puntos de miles)
        val RECIBIDO = Regex("""recibiste\s+\$?\s?([0-9][0-9.,]*)\s+en\s+tu\s+cuenta""", RegexOption.IGNORE_CASE)

        // "Enviaste $1.000,00" (el texto dice a quién: "Le enviaste a Mar***** … en su cuenta de Bancolombia.")
        val ENVIADO = Regex("""\benviaste\s+\$?\s?([0-9][0-9.,]*)""", RegexOption.IGNORE_CASE)
        val DESTINATARIO = Regex("""le\s+enviaste\s+a\s+(.+?)\s+en\s+su\s+cuenta""", RegexOption.IGNORE_CASE)
        // "Tu compra en COMERCIO por $44.000,00 con tu tarjeta terminada en 1234 ha sido APROBADA."
        val COMPRA = Regex(
            """tu\s+compra\s+en\s+(.+?)\s+por\s+\$\s?([0-9][0-9.,]*)\s+con\s+tu\s+tarjeta\s+terminada\s+en\s+(\d{4})\s+ha\s+sido\s+aprobada""",
            RegexOption.IGNORE_CASE
        )
        // Google Wallet: título "COMERCIO", texto "COP 44,000 con Nu Mastercard Platinum ••1234"
        const val WALLET = "Google Wallet"
        val PAGO_WALLET = Regex(
            """^(.+)\n\s*COP\s?([0-9][0-9,]*(?:\.\d{1,2})?)\s+con\s+Nu\b[^\n]*?(\d{4})\s*$""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
        )
        // "Te llegó dinero de NOMBRE con tu llave."
        val REMITENTE = Regex("""lleg[oó]\s+dinero\s+de\s+(.+?)\s+con\s+tu\s+llave""", RegexOption.IGNORE_CASE)
    }
}
