package com.pennywiseai.tracker.data.email

/**
 * LosandWin "Leer correo": convierte un correo de alertas del banco en el mismo texto
 * que llega por SMS, para que lo lea el parser de siempre.
 *
 * El correo de Bancolombia trae, dentro de una celda del HTML, el SMS tal cual
 * ("Bancolombia: Recibiste un pago por $… de … a tu cuenta …"). Se toma esa celda.
 */
object BankEmailText {
    /** Parte común de los remitentes, para buscar en el correo. */
    const val BANCOLOMBIA_FROM = "notificacionesbancolombia.com"

    // El banco envía las alertas desde los dos subdominios.
    private val bancolombiaSenders = setOf(
        "alertasynotificaciones@an.notificacionesbancolombia.com",
        "alertasynotificaciones@ayn.notificacionesbancolombia.com",
    )

    /** Código de SMS de Bancolombia que reconoce [com.pennywiseai.parser.core.bank.BancolombiaParser]. */
    const val BANCOLOMBIA_SMS_SENDER = "85540"

    // Texto de una celda que empieza por "Bancolombia:" (hasta la siguiente etiqueta).
    private val smsCell = Regex(""">\s*(Bancolombia:[^<]+)<""")
    private val numericEntity = Regex("""&#(x[0-9a-fA-F]+|\d+);""")
    private val namedEntity = Regex("""&([a-zA-Z]+);""")
    private val spaces = Regex("""\s+""")

    private val entities = mapOf(
        "nbsp" to " ", "amp" to "&", "quot" to "\"", "apos" to "'", "lt" to "<", "gt" to ">",
        "aacute" to "á", "eacute" to "é", "iacute" to "í", "oacute" to "ó", "uacute" to "ú",
        "Aacute" to "Á", "Eacute" to "É", "Iacute" to "Í", "Oacute" to "Ó", "Uacute" to "Ú",
        "ntilde" to "ñ", "Ntilde" to "Ñ", "uuml" to "ü", "iquest" to "¿", "iexcl" to "¡"
    )

    /** Remitente → código SMS, o null si el correo no es de un banco conocido. */
    fun smsSenderFor(fromAddress: String): String? =
        if (fromAddress.trim().lowercase() in bancolombiaSenders) BANCOLOMBIA_SMS_SENDER else null

    /** Texto tipo SMS dentro del correo, o null si el correo no trae un movimiento. */
    fun smsBody(html: String): String? {
        val cell = smsCell.find(html)?.groupValues?.get(1) ?: return null
        return decode(cell).replace(spaces, " ").trim().takeIf { it.length > "Bancolombia:".length }
    }

    private fun decode(text: String): String {
        val numeric = numericEntity.replace(text) { m ->
            val code = m.groupValues[1]
            val value = if (code.startsWith("x")) code.drop(1).toIntOrNull(16) else code.toIntOrNull()
            value?.let { String(Character.toChars(it)) } ?: m.value
        }
        return namedEntity.replace(numeric) { m -> entities[m.groupValues[1]] ?: m.value }
    }
}
