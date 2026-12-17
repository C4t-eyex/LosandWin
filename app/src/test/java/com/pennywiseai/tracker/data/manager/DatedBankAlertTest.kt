package com.pennywiseai.tracker.data.manager

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DatedBankAlertTest {

    private val purchase =
        "Bancolombia: Compraste COP10.000,00 en TIENDA con tu T.Cred *1234, el 16/12/2026 a las 19:47."

    @Test
    fun `alerta de Bancolombia con fecha y hora identifica el movimiento`() {
        assertTrue(isDatedBancolombiaAlert(purchase, "Bancolombia"))
    }

    @Test
    fun `sin fecha o de otro banco no se deduplica solo por texto`() {
        assertFalse(isDatedBancolombiaAlert("Te enviaron plata por Bre-B", "Bancolombia"))
        assertFalse(isDatedBancolombiaAlert(purchase, "Nequi"))
    }
}
