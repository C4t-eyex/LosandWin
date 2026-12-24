package com.pennywiseai.tracker.data.pcexport

import com.pennywiseai.tracker.data.database.entity.TransactionEntity
import com.pennywiseai.tracker.data.database.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class UsageRecordsTest {
    // Datos inventados.
    private fun txn(
        merchant: String,
        type: TransactionType = TransactionType.EXPENSE,
        sms: String? = "Compraste en un comercio"
    ) = TransactionEntity(
        amount = BigDecimal("12345"),
        merchantName = merchant,
        category = "Comida",
        transactionType = type,
        dateTime = LocalDateTime.of(2026, 1, 5, 10, 0),
        transactionHash = merchant + type,
        bankName = "Banco",
        smsBody = sms
    )

    @Test
    fun `only purchases are shared`() {
        val rows = UsageRecords.from(
            listOf(
                txn("Tienda"), txn("Tienda"), txn("Ana", TransactionType.TRANSFER),
                txn("Ana", sms = "Pagaste a una persona"), txn("Ana", TransactionType.INCOME),
                txn("Manual", sms = null), txn("Nequi 3001234567"), txn("Borrada").copy(isDeleted = true)
            )
        )

        assertEquals(listOf(UsageRecords.Row("Tienda", "Comida", "Banco", 2)), rows)
    }

    @Test
    fun `the json carries no amounts or dates`() {
        val json = UsageRecords.json("id", UsageRecords.from(listOf(txn("Tienda"))))

        assertEquals(
            """{"source":"id","items":[{"merchant":"Tienda","category":"Comida","bank":"Banco","count":1}]}""",
            json
        )
        assertFalse(json.contains("12345"))
    }
}
