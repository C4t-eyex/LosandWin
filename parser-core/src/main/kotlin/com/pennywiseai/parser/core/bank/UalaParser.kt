package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.TransactionType
import java.math.BigDecimal

/**
 * Parser for Ualá Colombia (digital account + prepaid Mastercard) SMS messages
 *
 * Sender IDs: 890505, 890509, 890200, 890809. These short codes are shared with other
 * brands (OTP codes, insurers, clinics), so a message must also name Ualá to be parsed;
 * anything else returns null and stays available to later parsers.
 * Language: Spanish
 * Currency: COP. Purchases abroad are charged in COP; the trailing "SWE"/"USA" is the
 * merchant's country, not a currency.
 *
 * Shapes (2025–2026):
 * - "Ualá Pagaste $18500 en SPOTIFY        BOGOTA        COL 🏦" (card purchase)
 * - "Ualá Recibiste $18.7 como abono de interés a tu cuenta 💰" (interest)
 * - "Ualá Devolvimos $180.19 a tu Ualá 💸" (cashback)
 * - "Ualá - Devolvimos $2000 Por tu compra en SPOTIFY        BOGOTA        COL." (refund)
 * - "¡Tu recarga por PSE está lista! 💰 Realizaste una recarga por $20000 a tu cuenta Ualá."
 *
 * Ignored: declined purchases ("Se rechazó tu compra"), password changes, OTP codes.
 * Amounts carry no thousands separator ("$150000"); a dot is the decimal mark.
 */
class UalaParser : BankParser() {

    override fun getBankName() = "Ualá"

    // El alias "Ualá" es el de las notificaciones de la app (BankNotificationConfig).
    override fun canHandle(sender: String): Boolean = sender.trim() in SENDERS || sender.trim() == ALIAS

    override fun getCurrency() = "COP"

    override fun isTransactionMessage(message: String): Boolean {
        if (isNonTransactionMessage(message)) return false
        // La notificación de la app no nombra a Ualá: "¡Recibiste $1,00!" / "De NOMBRE."
        if (NOTIF_RECIBIDO.containsMatchIn(message)) return true
        if (!message.contains("Ualá", ignoreCase = true)) return false
        if (message.contains("rechaz", ignoreCase = true)) return false
        return SHAPE.containsMatchIn(message)
    }

    override fun extractAmount(message: String): BigDecimal? =
        NOTIF_RECIBIDO.find(message)?.groupValues?.get(1)
            ?.let { it.replace(".", "").replace(",", ".").toBigDecimalOrNull() }
            ?: SHAPE.find(message)?.groupValues?.get(2)?.replace(",", "")?.toBigDecimalOrNull()

    override fun extractTransactionType(message: String): TransactionType? =
        if (NOTIF_RECIBIDO.containsMatchIn(message)) TransactionType.INCOME else when (SHAPE.find(message)?.groupValues?.get(1)?.lowercase()) {
            "pagaste" -> TransactionType.EXPENSE
            "recibiste", "devolvimos", "recarga por" -> TransactionType.INCOME
            else -> null
        }

    override fun extractMerchant(message: String, sender: String): String? {
        if (NOTIF_RECIBIDO.containsMatchIn(message)) {
            return NOTIF_DE.find(message)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() } ?: "Ualá"
        }
        MERCHANT.find(message)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        val lower = message.lowercase()
        return when {
            lower.contains("abono de inter") -> "Intereses Ualá"
            lower.contains("recarga por pse") -> "Recarga PSE"
            lower.contains("devolvimos") -> "Devolución Ualá"
            else -> "Ualá"
        }
    }

    // Lo que se paga con Ualá sale de la propia cuenta: marcarlo como tarjeta lo dejaba sin
    // cuenta asignada y el saldo no se movía.
    override fun detectIsCard(message: String): Boolean = false

    private companion object {
        val SENDERS = setOf("890505", "890509", "890200", "890809")
        const val ALIAS = "Ualá"

        // Notificación de la app (monto con coma decimal): "¡Recibiste $1,00!" y "De NOMBRE APELLIDO."
        val NOTIF_RECIBIDO = Regex("""recibiste\s+\$\s?([0-9][0-9.]*(?:,[0-9]+)?)\s*!""", RegexOption.IGNORE_CASE)
        val NOTIF_DE = Regex("""(?:^|\n)\s*de\s+(.+?)\s*\.?\s*$""", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))

        // Verb and the amount that follows it.
        val SHAPE = Regex(
            """\b(pagaste|recibiste|devolvimos|recarga por)\s+\$\s?([0-9][0-9,]*(?:\.[0-9]+)?)""",
            RegexOption.IGNORE_CASE
        )

        // "… en SPOTIFY        BOGOTA        COL": the merchant ends at the first run of
        // padding spaces, a trailing dot/emoji, or the end of the message.
        val MERCHANT = Regex("""\ben\s+(.+?)(?:\s{2,}|\s*🏦|\s*\.?\s*$)""", RegexOption.IGNORE_CASE)
    }
}
