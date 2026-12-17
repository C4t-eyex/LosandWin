package com.pennywiseai.tracker.data.email

import com.pennywiseai.parser.core.TransactionType
import com.pennywiseai.parser.core.bank.BankParserFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class BankEmailTextTest {

    // Recorte del HTML real de una alerta de Bancolombia (datos inventados).
    private fun alertHtml(sms: String) = """
        <td class='text-yellow'>Todo sali&oacute; bien con tus movimientos</td> </tr>
        <tr><td height='38'>&nbsp;</td></tr>
        <tr><td style='font-size:13px;' valign='middle'>$sms</td> </tr>
        <tr><td>Tus gastos tienen nombre</td></tr>
    """.trimIndent()

    @Test
    fun `extrae el texto del SMS que viene dentro del correo`() {
        val html = alertHtml(
            "Bancolombia: Recibiste un pago por $1,500,000.00 de Empresa Ejemplo a tu cuenta AHORROS, " +
                "el 15:40 a las 01/12/2026. &iquest;Tienes dudas? Encuentranos aqui. Estamos cerca"
        )

        assertEquals(
            "Bancolombia: Recibiste un pago por $1,500,000.00 de Empresa Ejemplo a tu cuenta AHORROS, " +
                "el 15:40 a las 01/12/2026. ¿Tienes dudas? Encuentranos aqui. Estamos cerca",
            BankEmailText.smsBody(html)
        )
    }

    @Test
    fun `correo sin movimiento devuelve null`() {
        assertNull(BankEmailText.smsBody("<td>Actualizamos el reglamento de tu cuenta</td>"))
        assertNull(BankEmailText.smsBody("<td>Bancolombia:</td>"))
    }

    @Test
    fun `solo el remitente de alertas de Bancolombia tiene codigo SMS`() {
        assertEquals("85540", BankEmailText.smsSenderFor("AlertasYNotificaciones@ayn.notificacionesbancolombia.com "))
        assertEquals("85540", BankEmailText.smsSenderFor("alertasynotificaciones@an.notificacionesbancolombia.com"))
        assertNull(BankEmailText.smsSenderFor("alertasynotificaciones@notificacionesbancolombia.com.example.com"))
        assertNull(BankEmailText.smsSenderFor("info@mercadeo.correobancolombia.com"))
    }

    @Test
    fun `el parser de Bancolombia lee el texto sacado del correo`() {
        val sender = BankEmailText.BANCOLOMBIA_SMS_SENDER
        val cases = listOf(
            "Bancolombia: Recibiste un pago por $1,228,000.00 de Empresa Ejemplo a tu cuenta AHORROS, " +
                "el 15:40 a las 01/12/2026. &iquest;Tienes dudas? Estamos cerca" to
                (BigDecimal("1228000.00") to TransactionType.INCOME),
            "Bancolombia: PERSONA, transferiste $100,000.00 a la llave @ejemplo desde tu cuenta *1234 a " +
                "OTRA PERSONA el 01/12/26 a las 09:51. Con Bre-b es de una y gratis." to
                (BigDecimal("100000.00") to TransactionType.EXPENSE)
        )
        for ((sms, expected) in cases) {
            val body = BankEmailText.smsBody(alertHtml(sms))
            assertNotNull(body)
            val parsed = BankParserFactory.getParsers(sender)
                .firstNotNullOfOrNull { it.parse(body!!, sender, 0L) }
            assertNotNull("No se leyó: $body", parsed)
            assertEquals(0, expected.first.compareTo(parsed!!.amount))
            assertEquals(expected.second, parsed.type)
        }
    }
}
