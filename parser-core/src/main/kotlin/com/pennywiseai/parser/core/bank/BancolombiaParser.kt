package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.TransactionType
import java.math.BigDecimal

/**
 * Parser for Bancolombia (Colombian bank) SMS messages
 *
 * Sender IDs: 87400, 85540, 85784
 * Language: Spanish
 * Currency: COP (Colombian Peso); card purchases abroad come as "Compraste USD…"
 *
 * Shapes (2025–2026):
 * - "Compraste COP45.900,00 en <COMERCIO> con tu T.Cred *1234, …" (card purchase)
 * - "Compraste USD20,00 en <COMERCIO>, … asociada a T.Cred *1234"
 * - "Pagaste $125,400.00 a <COMERCIO> desde tu producto 5678 …"
 * - "Transferiste $55,000.00 por Boton Bancolombia a <COMERCIO> desde producto *5678"
 * - "Transferiste $30,000 desde tu cuenta *5678 a la cuenta *…"
 * - "<NOMBRE>, transferiste $7,500.00 a la llave … desde tu cuenta *5678 a <PERSONA> el …"
 * - "<NOMBRE> pagaste $12,300.00 por codigo QR desde tu cuenta *5678 …"
 * - "<NOMBRE>, recibiste una transferencia de <PERSONA> por $80,000.00 en tu producto *5678"
 * - "Recibiste una transferencia|un pago por $45,000 de <PERSONA> en|a tu cuenta …"
 * - "Hiciste un avance de $1,970,000 en tu SUC VIRTUAL … desde tu T.Credito *1234 a la cuenta *5678"
 *   (cash advance: a charge on the card, booked on the card)
 * - "Recibiste la devolucion de $398,385.00 por <COMERCIO> en tu tarjeta de credito *1234"
 *
 * Amounts mix two formats in the same inbox: "COP45.900,00" (dot thousands, comma
 * decimals) and "$125,400.00" / "$30,000" (comma thousands, dot decimals), so the
 * decimal separator is decided per amount, never assumed.
 */
class BancolombiaParser : BankParser() {

    override fun getBankName() = "Bancolombia"

    override fun canHandle(sender: String): Boolean {
        // "Bancolombia" is the alias of the Mi Bancolombia app's notifications.
        return sender.trim() in SENDERS || sender.trim() == NOTIFICATION_ALIAS
    }

    override fun getCurrency() = "COP"

    override fun isTransactionMessage(message: String): Boolean {
        if (isNonTransactionMessage(message)) return false
        val lower = message.lowercase()
        // Declined card purchase: no money moved.
        if (lower.contains("no fue exitosa")) return false
        return VERB.containsMatchIn(message)
    }

    override fun extractAmount(message: String): BigDecimal? {
        val raw = AMOUNT.find(message)?.groupValues?.get(2) ?: return null
        return parseAmount(raw)
    }

    override fun transactionCurrency(message: String): String =
        if (AMOUNT.find(message)?.groupValues?.get(1).equals("USD", ignoreCase = true)) "USD" else getCurrency()

    override fun extractTransactionType(message: String): TransactionType? {
        val verb = VERB.find(message)?.value?.lowercase()?.replace(SPACES, " ") ?: return null
        return when (verb) {
            "compraste" -> if (message.contains("T.Cred", ignoreCase = true)) TransactionType.CREDIT else TransactionType.EXPENSE
            "pagaste", "transferiste", "retiraste" -> TransactionType.EXPENSE
            "recibiste" -> TransactionType.INCOME
            AVANCE -> TransactionType.CREDIT
            else -> null
        }
    }

    override fun extractMerchant(message: String, sender: String): String? {
        if (QR_PAYMENT.containsMatchIn(message)) return "Pago QR"
        for (pattern in MERCHANT_PATTERNS) {
            pattern.find(message)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        return when (VERB.find(message)?.value?.lowercase()?.replace(SPACES, " ")) {
            "transferiste" -> "Transferencia"
            "compraste" -> "Compra"
            "pagaste" -> "Pago"
            // Retiro en cajero: "Retiraste $50.000,00 en CAJERO de tu T.Deb **1234 …"
            "retiraste" -> "Retiro de efectivo"
            "recibiste" -> "Dinero recibido"
            AVANCE -> "Avance"
            else -> "Bancolombia"
        }
    }

    override fun extractAccountLast4(message: String): String? =
        ACCOUNT.find(message)?.groupValues?.get(1)

    override fun detectIsCard(message: String): Boolean =
        message.contains("T.Cred", ignoreCase = true) || message.contains("T.Deb", ignoreCase = true) ||
            message.contains("tarjeta de credito", ignoreCase = true)

    /**
     * "45.900,00" → 45900.00, "125,400.00" → 125400.00, "30,000" → 30000, "900,00" → 900.00.
     * With both separators the last one is the decimal; with one kind only, it is the
     * decimal only when exactly two digits follow it.
     */
    private fun parseAmount(raw: String): BigDecimal? {
        val lastDot = raw.lastIndexOf('.')
        val lastComma = raw.lastIndexOf(',')
        val last = maxOf(lastDot, lastComma)
        val decimalIdx = when {
            lastDot >= 0 && lastComma >= 0 -> last
            last >= 0 && raw.length - last - 1 == 2 -> last
            else -> -1
        }
        val normalized = if (decimalIdx >= 0) {
            raw.substring(0, decimalIdx).filter { it in '0'..'9' } + "." +
                raw.substring(decimalIdx + 1).filter { it in '0'..'9' }
        } else {
            raw.filter { it in '0'..'9' }
        }
        return normalized.toBigDecimalOrNull()
    }

    private companion object {
        val SENDERS = setOf("87400", "85540", "85784")
        const val NOTIFICATION_ALIAS = "Bancolombia"

        const val AVANCE = "hiciste un avance"
        val SPACES = Regex("""\s+""")

        val VERB = Regex("""\b(compraste|pagaste|transferiste|recibiste|retiraste|hiciste\s+un\s+avance)\b""", RegexOption.IGNORE_CASE)

        // First amount after the verb: currency token, then the number.
        val AMOUNT = Regex(
            """\b(?:compraste|pagaste|transferiste|recibiste|retiraste|hiciste\s+un\s+avance)\b.*?(COP|USD|\$)\s?([0-9][0-9.,]*[0-9]|[0-9])""",
            RegexOption.IGNORE_CASE
        )

        val QR_PAYMENT = Regex("""pagaste\s+\S+\s+por\s+codigo\s+QR""", RegexOption.IGNORE_CASE)

        val MERCHANT_PATTERNS = listOf(
            // Compraste COP45.900,00 en COMERCIO con tu T.Cred … / en COMERCIO, el …
            Regex("""compraste\s+\S+\s+en\s+(.+?)(?:\s+con\s+tu\b|,\s+el\s)""", RegexOption.IGNORE_CASE),
            // Transferiste $X por Boton Bancolombia a COMERCIO desde producto …
            Regex("""transferiste\s+\S+\s+por\s+.+?\s+a\s+(.+?)\s+desde\b""", RegexOption.IGNORE_CASE),
            // transferiste $X a la llave K desde tu cuenta *5678 a PERSONA el …
            Regex("""transferiste\s+\S+\s+a\s+la\s+llave\s+\S+\s+desde\s+tu\s+\w+\s+\*?\d+\s+a\s+(.+?)\s+el\s""", RegexOption.IGNORE_CASE),
            // transferiste $X de tu producto *5678 a la llave K de PERSONA el …
            Regex("""transferiste\s+\S+\s+de\s+tu\s+\w+\s+\*?\d+\s+a\s+la\s+llave\s+\S+\s+de\s+(.+?)\s+el\s""", RegexOption.IGNORE_CASE),
            // Pagaste $X a COMERCIO desde tu producto …
            Regex("""pagaste\s+\S+\s+a\s+(.+?)\s+desde\b""", RegexOption.IGNORE_CASE),
            // Pagaste $X desde tu cuenta *5678 a COMERCIO, el …
            Regex("""pagaste\s+\S+\s+desde\s+tu\s+\w+\s+\*?\d+\s+a\s+(.+?),?\s+el\s""", RegexOption.IGNORE_CASE),
            // recibiste una transferencia de PERSONA por $X …
            Regex("""recibiste\s+una\s+transferencia\s+de\s+(.+?)\s+por\s""", RegexOption.IGNORE_CASE),
            // Recibiste una transferencia|un pago por $X de PERSONA en|a tu …
            Regex("""recibiste\s+(?:una\s+transferencia|un\s+pago)\s+por\s+\S+\s+de\s+(.+?)\s+(?:en|a)\s+tu\b""", RegexOption.IGNORE_CASE),
            // Recibiste la devolucion de $X por COMERCIO en tu tarjeta de credito *1234
            Regex("""recibiste\s+la\s+devolucion\s+de\s+\S+\s+por\s+(.+?)\s+en\s+tu\b""", RegexOption.IGNORE_CASE)
        )

        // The user's own product: first card/account/product number in the message
        // ("desde tu T.Credito *1234 a la cuenta *5678" is the card).
        val ACCOUNT = Regex("""(?:T\.Cred(?:ito)?|T\.Deb(?:ito)?|tarjeta\s+de\s+credito|cuenta|producto)\s+\*{0,2}(\d{4})\b""", RegexOption.IGNORE_CASE)
    }
}
