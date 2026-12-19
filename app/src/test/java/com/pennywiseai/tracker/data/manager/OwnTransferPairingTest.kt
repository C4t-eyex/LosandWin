package com.pennywiseai.tracker.data.manager

import com.pennywiseai.tracker.data.database.entity.TransactionEntity
import com.pennywiseai.tracker.data.database.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class OwnTransferPairingTest {
    private val t0 = LocalDateTime.of(2026, 12, 19, 12, 46)

    private fun row(id: Long, type: TransactionType, bank: String, name: String, minutes: Long = 0, amount: String = "1000") =
        TransactionEntity(
            id = id, amount = BigDecimal(amount), merchantName = name, category = "Otros",
            transactionType = type, dateTime = t0.plusMinutes(minutes), transactionHash = "h$id",
            bankName = bank, currency = "COP"
        )

    @Test
    fun gastoEnUnBancoEIngresoEnOtroSeEmparejan() {
        val sent = row(1, TransactionType.EXPENSE, "Bancolombia", "Persona Ejemplo")
        val received = row(2, TransactionType.INCOME, "Nequi", "Bre-B Nequi", minutes = 1)
        assertEquals(received, OwnTransferPairing.pickCounterpart(sent, listOf(sent, received)))
        assertEquals(sent, OwnTransferPairing.pickCounterpart(received, listOf(sent, received)))
    }

    @Test
    fun mismoBancoMontoDistintoOMuyLejosNoSeEmparejan() {
        val sent = row(1, TransactionType.EXPENSE, "Bancolombia", "Persona Ejemplo")
        assertNull(OwnTransferPairing.pickCounterpart(sent, listOf(row(2, TransactionType.INCOME, "Bancolombia", "Persona Ejemplo"))))
        assertNull(OwnTransferPairing.pickCounterpart(sent, listOf(row(3, TransactionType.INCOME, "Nu", "Persona Ejemplo", amount = "1200"))))
        assertNull(OwnTransferPairing.pickCounterpart(sent, listOf(row(4, TransactionType.INCOME, "Nu", "Persona Ejemplo", minutes = 9))))
    }

    @Test
    fun dosCandidatosIgualDeCercanosNoSeAdivina() {
        val sent = row(1, TransactionType.EXPENSE, "Bancolombia", "Persona Ejemplo")
        val a = row(2, TransactionType.INCOME, "Nu", "Persona Ejemplo", minutes = 1)
        val b = row(3, TransactionType.INCOME, "Nequi", "Persona Ejemplo", minutes = -1)
        assertNull(OwnTransferPairing.pickCounterpart(sent, listOf(a, b)))
        // Si uno está más cerca, gana ese.
        val c = row(4, TransactionType.INCOME, "Nequi", "Persona Ejemplo", minutes = 0)
        assertEquals(c, OwnTransferPairing.pickCounterpart(sent, listOf(a, c)))
    }

    @Test
    fun nombresRealesDebenCoincidirYLosEnmascaradosPorElInicio() {
        assertTrue(OwnTransferPairing.namesCompatible("Marcos Duque Jaramillo", "MARCOS DUQUE JARAMILLO"))
        assertTrue(OwnTransferPairing.namesCompatible("Mar***** Duq**** Jar********", "MARCOS DUQUE JARAMILLO"))
        assertFalse(OwnTransferPairing.namesCompatible("Ana Pérez Gómez", "Luis Mora Rojas"))
        assertTrue(OwnTransferPairing.namesCompatible("Transferencia", "Luis Mora Rojas"))
        assertTrue(OwnTransferPairing.namesCompatible("Envío Nequi", "Luis Mora Rojas"))
    }

    @Test
    fun filasYaEmparejadasOConPrestamoSeIgnoran() {
        val sent = row(1, TransactionType.EXPENSE, "Bancolombia", "Persona Ejemplo")
        val paired = row(2, TransactionType.INCOME, "Nu", "Persona Ejemplo").copy(transferPairId = "x")
        val loan = row(3, TransactionType.INCOME, "Nu", "Persona Ejemplo").copy(loanId = 9)
        assertNull(OwnTransferPairing.pickCounterpart(sent, listOf(paired, loan)))
    }
}
