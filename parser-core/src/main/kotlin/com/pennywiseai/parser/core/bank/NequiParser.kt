package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.TransactionType
import java.math.BigDecimal

/**
 * Parser for Nequi (Colombian digital wallet by Bancolombia) SMS messages
 *
 * Sender ID: 85954
 * Language: Spanish
 * Currency: COP
 *
 * Shapes (2025–2026):
 * - "Nequi: Pagaste $13300.00 en GOOGLE PLAY YOUTUBE D." (virtual card purchase)
 * - "Nequi: Reversamos $3000.00 a tu Tarjeta ;) [ http://… ]" (card reversal)
 * - "Hola!, Ya esta lista tu recarga de 10000 en tu Civica. …" (transit card top-up)
 *
 * Ignored: "No te alcanzo para pagar …" (declined), the amount-less "acabas de realizar
 * un pago" notice, package purchases without an amount, and security tips.
 * Nequi also emails most movements (Bre-B, top-ups, bills); those are not SMS.
 */
class NequiParser : BankParser() {

    override fun getBankName() = "Nequi"

    override fun canHandle(sender: String): Boolean = sender.trim() == SENDER

    override fun getCurrency() = "COP"

    override fun isTransactionMessage(message: String): Boolean {
        if (isNonTransactionMessage(message)) return false
        if (message.contains("no te alcanz", ignoreCase = true)) return false
        return SHAPE.containsMatchIn(message)
    }

    override fun extractAmount(message: String): BigDecimal? =
        SHAPE.find(message)?.groupValues?.get(2)?.replace(",", "")?.toBigDecimalOrNull()

    override fun extractTransactionType(message: String): TransactionType? =
        when (SHAPE.find(message)?.groupValues?.get(1)?.lowercase()) {
            "pagaste", "recarga de" -> TransactionType.EXPENSE
            "reversamos" -> TransactionType.INCOME
            else -> null
        }

    override fun extractMerchant(message: String, sender: String): String? {
        MERCHANT.find(message)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        CIVICA.find(message)?.let { return "Cívica" }
        return if (message.contains("reversamos", ignoreCase = true)) "Reverso Nequi" else "Nequi"
    }

    override fun detectIsCard(message: String): Boolean =
        SHAPE.find(message)?.groupValues?.get(1)?.lowercase() in setOf("pagaste", "reversamos")

    private companion object {
        const val SENDER = "85954"

        // Verb and amount; the Cívica top-up writes the amount without "$".
        val SHAPE = Regex(
            """\b(pagaste|reversamos|recarga de)\s+\$?\s?([0-9][0-9,]*(?:\.[0-9]+)?)""",
            RegexOption.IGNORE_CASE
        )

        // "Pagaste $X en MERCHANT ." — the merchant runs until the closing " ." or the end.
        val MERCHANT = Regex("""pagaste\s+\S+\s+en\s+(.+?)\s*\.?\s*$""", RegexOption.IGNORE_CASE)

        // "Ya esta lista tu recarga de 10000 en tu Civica." (Medellín transit card)
        val CIVICA = Regex("""recarga\s+de\s+\S+\s+en\s+tu\s+c[ií]vica""", RegexOption.IGNORE_CASE)
    }
}
