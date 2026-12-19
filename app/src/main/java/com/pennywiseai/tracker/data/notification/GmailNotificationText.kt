package com.pennywiseai.tracker.data.notification

import com.pennywiseai.tracker.data.email.BankEmailText

/**
 * LosandWin: las alertas del banco también llegan como notificación de Gmail, y esa
 * notificación trae el cuerpo del correo. Aquí se reconoce solo lo que es un aviso de
 * movimiento (Bancolombia y Nequi) y se convierte en el mismo texto que ya entienden los
 * parsers. Cualquier otro correo se descarta sin leerlo ni guardarlo.
 */
object GmailNotificationText {
    const val GMAIL_PACKAGE = "com.google.android.gm"

    /** Remitente (alias del parser) y texto listo para el parser. */
    data class Message(val sender: String, val body: String)

    // "Bancolombia: <NOMBRE>, transferiste $… a la llave …" (la línea del SMS dentro del correo).
    private val bancolombiaLine = Regex("""Bancolombia:\s*[^\n]+""")

    // El correo de Nequi nombra a la empresa en el pie; el cuerpo trae "Recibiste X de NOMBRE el …".
    private val nequiReceived = Regex("""recibiste\s+\$?\s?[0-9][0-9.,]*\s+de\s+.+?\s+el\s+\d{1,2}\s+de\s""", RegexOption.IGNORE_CASE)

    // Un aviso de movimiento nombra un monto y un verbo de movimiento; la publicidad
    // ("Bancolombia: tu crédito preaprobado…") no.
    private val movement = Regex(
        """(transferiste|recibiste|compraste|pagaste|retiraste|enviaste|te llegó|te enviaron)""",
        RegexOption.IGNORE_CASE
    )
    private val pseApproved = Regex("""transacci[oó]n\s+aprobada""", RegexOption.IGNORE_CASE)
    private val amount = Regex("""[$]\s?[0-9]""")

    fun toBankMessage(text: String): Message? {
        bancolombiaLine.find(text)?.value?.trim()
            ?.takeIf { movement.containsMatchIn(it) && amount.containsMatchIn(it) }
            ?.let { return Message(BankEmailText.BANCOLOMBIA_SMS_SENDER, it) }
        // Correo de ACH Colombia: pago por PSE aprobado, con valor y empresa.
        if (pseApproved.containsMatchIn(text) && text.contains("Valor:") && text.contains("Empresa:")) {
            return Message("PSE", text.trim())
        }
        if (text.contains("nequi", ignoreCase = true) && nequiReceived.containsMatchIn(text)) {
            return Message("Nequi", text.trim())
        }
        return null
    }
}
