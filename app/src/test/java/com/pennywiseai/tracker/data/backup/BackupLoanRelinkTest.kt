package com.pennywiseai.tracker.data.backup

import com.pennywiseai.tracker.data.database.PennyWiseDatabase
import com.pennywiseai.tracker.data.database.entity.TransactionEntity
import com.pennywiseai.tracker.data.database.entity.TransactionType
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

/** MERGE: un pago que ya existe aquí sin vínculo recupera el vínculo con su préstamo. */
class BackupLoanRelinkTest {
    private val importer = BackupImporter(
        mockk(relaxed = true), mockk<PennyWiseDatabase>(), mockk(relaxed = true), mockk(relaxed = true),
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true)
    )

    private val source = TransactionEntity(
        id = 7, amount = BigDecimal("23000"), merchantName = "Persona de prueba", category = "Otros",
        transactionType = TransactionType.INCOME, dateTime = LocalDateTime.of(2026, 12, 13, 10, 0),
        transactionHash = "hash-sintetico", loanId = 3, loanContribution = BigDecimal("22000")
    )
    private val local = source.copy(id = 40, loanId = null, loanContribution = null)

    @Test
    fun filaLocalSinVinculoRecibeElPrestamoYElAporte() {
        val result = importer.relinkToLoan(local, source, 99)!!
        assertEquals(99L, result.loanId)
        assertEquals(BigDecimal("22000"), result.loanContribution)
        assertEquals(40L, result.id)
    }

    @Test
    fun filaLocalYaVinculadaNoSeToca() {
        assertNull(importer.relinkToLoan(local.copy(loanId = 5), source, 99))
        assertNull(importer.relinkToLoan(local.copy(loanContribution = BigDecimal.ONE), source, 99))
    }

    @Test
    fun filaLocalEliminadaNoSeVincula() {
        assertNull(importer.relinkToLoan(local.copy(isDeleted = true), source, 99))
    }
}
