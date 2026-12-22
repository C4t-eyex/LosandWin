package com.pennywiseai.tracker.data.manager

import org.junit.Assert.assertEquals
import org.junit.Test

/** Dos compras iguales en el mismo minuto llegan como dos SMS con texto idéntico. */
class RepeatPurchaseTest {
    // (date = recibido en el teléfono, date_sent = hora del operador)
    private val inbox = listOf(675_026L to 672_000L, 821_060L to 819_000L)

    @Test
    fun `el primer SMS es la compra numero 1, por cualquiera de sus dos horas`() {
        assertEquals(1, repeatNumber(inbox, 672_000L))
        assertEquals(1, repeatNumber(inbox, 675_026L))
    }

    @Test
    fun `el segundo SMS con el mismo texto es la compra numero 2`() {
        assertEquals(2, repeatNumber(inbox, 819_000L))
        assertEquals(2, repeatNumber(inbox, 821_060L))
    }

    @Test
    fun `en vivo, el segundo cuenta aunque aun no este guardado en la bandeja`() {
        assertEquals(2, repeatNumber(inbox.take(1), 819_000L))
    }

    @Test
    fun `una reentrega de la red con la misma hora de operador no es otra compra`() {
        val redelivered = listOf(675_026L to 672_000L, 900_000L to 672_000L)
        assertEquals(1, repeatNumber(redelivered, 900_000L))
    }

    @Test
    fun `sin hora de operador no se cuenta como repetida`() {
        assertEquals(1, repeatNumber(listOf(675_026L to 0L, 821_060L to 0L), 821_060L))
    }
}
