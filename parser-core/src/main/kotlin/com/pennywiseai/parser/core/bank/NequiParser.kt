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
 * - Notificación de la app: "Envío de plata exitoso" / "el envío de plata por $1.200 fue exitoso"
 * - Texto del correo (llega como notificación de Gmail): "Recibiste 1.000 de NOMBRE el 19 de diciembre de 2026 …"
 * - "Hola!, Ya esta lista tu recarga de 10000 en tu Civica. …" (transit card top-up)
 *
 * Ignored: "No te alcanzo para pagar …" (declined), the amount-less "acabas de realizar
 * un pago" notice, package purchases without an amount, and security tips.
 * Nequi also emails most movements (Bre-B, top-ups, bills); those are not SMS.
 */
class NequiParser : BankParser() {

    override fun getBankName() = "Nequi"

    // El alias "Nequi" es el de las notificaciones de la app (BankNotificationConfig).
    override fun canHandle(sender: String): Boolean = sender.trim() == SENDER || sender.trim() == ALIAS

    override fun getCurrency() = "COP"

    override fun isTransactionMessage(message: String): Boolean {
        if (isNonTransactionMessage(message)) return false
        if (message.contains("no te alcanz", ignoreCase = true)) return false
        return SHAPE.containsMatchIn(message) || BREB_RECIBIDO.containsMatchIn(message) ||
            ENVIO_EXITOSO.containsMatchIn(message) || CORREO_RECIBIDO.containsMatchIn(message)
    }

    override fun extractAmount(message: String): BigDecimal? {
        SHAPE.find(message)?.groupValues?.get(2)?.replace(",", "")?.toBigDecimalOrNull()?.let { return it }
        (CORREO_RECIBIDO.find(message) ?: BREB_RECIBIDO.find(message) ?: ENVIO_EXITOSO.find(message))
            ?.groupValues?.get(1)?.let { return montoColombiano(it) }
        return null
    }

    override fun extractTransactionType(message: String): TransactionType? =
        when (SHAPE.find(message)?.groupValues?.get(1)?.lowercase()) {
            "pagaste", "recarga de" -> TransactionType.EXPENSE
            "reversamos" -> TransactionType.INCOME
            else -> when {
                CORREO_RECIBIDO.containsMatchIn(message) || BREB_RECIBIDO.containsMatchIn(message) -> TransactionType.INCOME
                ENVIO_EXITOSO.containsMatchIn(message) -> TransactionType.EXPENSE
                else -> null
            }
        }

    override fun extractMerchant(message: String, sender: String): String? {
        // El texto del correo sí trae el nombre de quien envía.
        CORREO_RECIBIDO.find(message)?.groupValues?.get(2)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        // La notificación de la app no dice a quién se envió.
        if (ENVIO_EXITOSO.containsMatchIn(message) && !SHAPE.containsMatchIn(message)) return "Envío Nequi"
        // La notificación de Bre-B no trae el nombre de quien envía.
        if (!SHAPE.containsMatchIn(message) && BREB_RECIBIDO.containsMatchIn(message)) return "Bre-B Nequi"
        MERCHANT.find(message)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        CIVICA.find(message)?.let { return "Cívica" }
        return if (message.contains("reversamos", ignoreCase = true)) "Reverso Nequi" else "Nequi"
    }

    // Lo que se paga con Nequi sale de la propia cuenta: marcarlo como tarjeta lo dejaba sin
    // cuenta asignada y el saldo no se movía.
    override fun detectIsCard(message: String): Boolean = false

    private companion object {
        const val SENDER = "85954"
        const val ALIAS = "Nequi"

        // Notificación de la app (no hay SMS): "Te enviaron plata por Bre-B" / "Te enviaron $1. Entra a tu app…"
        val BREB_RECIBIDO = Regex("""te\s+enviaron\s+\$\s?([0-9][0-9.,]*)""", RegexOption.IGNORE_CASE)

        // "…el envío de plata por $1.200 fue exitoso."
        val ENVIO_EXITOSO = Regex("""env[ií]o\s+de\s+plata\s+por\s+\$\s?([0-9][0-9.,]*)""", RegexOption.IGNORE_CASE)
        // Correo: "Recibiste 1.000 de NOMBRE el 19 de diciembre de 2026 a las 12:46 p.m, desde el banco X."
        val CORREO_RECIBIDO = Regex("""recibiste\s+\$?\s?([0-9][0-9.,]*)\s+de\s+(.+?)\s+el\s+\d{1,2}\s+de\s""", RegexOption.IGNORE_CASE)
        /** "10.000" o "10.000,50" (puntos de miles) y "1,5" (coma decimal); "1" y "13300.00" quedan igual. */
        fun montoColombiano(texto: String): BigDecimal? {
            val limpio = texto.trimEnd('.', ',')
            val normal = if (Regex("""\d{1,3}(\.\d{3})+(,\d+)?""").matches(limpio)) {
                limpio.replace(".", "").replace(",", ".")
            } else {
                limpio.replace(",", ".")
            }
            return normal.toBigDecimalOrNull()
        }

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
