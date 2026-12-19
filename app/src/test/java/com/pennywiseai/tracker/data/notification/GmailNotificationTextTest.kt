package com.pennywiseai.tracker.data.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** LosandWin: de una notificación de Gmail solo se toma el aviso de movimiento del banco. */
class GmailNotificationTextTest {
    @Test
    fun bancolombiaTomaSoloLaLineaDelMovimiento() {
        val text = "Alertas y Notificaciones\n \nBancolombia: PERSONA, transferiste \$1,000.00 a la llave 3000000000 " +
            "desde tu cuenta *0000 a Persona Ejemplo el 19/12/26 a las 12:46. Dudas al 018000000000. \nConsejos de seguridad"
        val message = GmailNotificationText.toBankMessage(text)!!
        assertEquals("85540", message.sender)
        assertEquals(
            "Bancolombia: PERSONA, transferiste \$1,000.00 a la llave 3000000000 desde tu cuenta *0000 a Persona Ejemplo " +
                "el 19/12/26 a las 12:46. Dudas al 018000000000.",
            message.body
        )
    }

    @Test
    fun nequiRecibidoConNombre() {
        val text = "¡Recibiste plata por Bre-B!\n¡Hola, Persona!\nRecibiste 1.000 de PERSONA EJEMPLO el 19 de diciembre de 2026 " +
            "a las 12:46 p.m, desde el banco Ejemplo. Revisa el detalle.\nEscríbenos en www.nequi.com.co"
        val message = GmailNotificationText.toBankMessage(text)!!
        assertEquals("Nequi", message.sender)
    }

    @Test
    fun psePagoAprobadoVaConAliasPse() {
        val text = "PSE - Transacción Aprobada ✅ CUS 000000001\nHola, Persona! Valor: \$ 195.005,00 Empresa: EMPRESA EJEMPLO Descripción: FACTURA"
        assertEquals("PSE", GmailNotificationText.toBankMessage(text)!!.sender)
        // Sin la palabra "Aprobada" (rechazada, pendiente o un correo cualquiera) se ignora.
        assertNull(GmailNotificationText.toBankMessage("PSE - Transacción Rechazada Valor: \$ 5.000,00 Empresa: EJEMPLO"))
    }

    @Test
    fun otrosCorreosSeIgnoran() {
        assertNull(GmailNotificationText.toBankMessage("2 mensajes nuevos"))
        assertNull(GmailNotificationText.toBankMessage("Oferta: recibiste 20% de descuento el 19 de diciembre de 2026"))
        assertNull(GmailNotificationText.toBankMessage("Recibiste 5 de Ana el 3 de enero de 2026, mira la foto"))
        // Publicidad que empieza igual que un aviso del banco.
        assertNull(GmailNotificationText.toBankMessage("Bancolombia: tu crédito preaprobado de \$28.700.000 te espera, solicítalo hoy"))
        assertNull(GmailNotificationText.toBankMessage("Bancolombia: aprovecha el calendario de Adviento y gana premios"))
    }
}
