package com.pennywiseai.tracker.data.pcexport

import com.pennywiseai.tracker.data.database.entity.TransactionEntity
import com.pennywiseai.tracker.data.database.entity.TransactionType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class PcExportFormatterTest {

    private fun tx(
        id: Long,
        amount: String,
        currency: String = "COP",
        smsBody: String? = "Bancolombia: Compraste COP1.000,00 en TIENDA",
    ) = TransactionEntity(
        id = id,
        amount = BigDecimal(amount),
        merchantName = "TIENDA EJEMPLO",
        category = "Compras",
        transactionType = TransactionType.CREDIT,
        dateTime = LocalDateTime.of(2026, 11, 15, 13, 5),
        bankName = "Bancolombia",
        accountNumber = "1234",
        transactionHash = "hash$id",
        currency = currency,
        smsBody = smsBody,
    )

    @Test
    fun `writes every transaction with its own currency and exact amount`() {
        val json = PcExportFormatter.format(
            listOf(tx(1, "45900.00"), tx(2, "20.00", currency = "USD")),
            exportedAt = LocalDateTime.of(2026, 12, 1, 2, 0),
        )
        val root = Json.parseToJsonElement(json).jsonObject

        assertEquals("LosandWin", root["app"]!!.jsonPrimitive.content)
        assertEquals("2026-12-01T02:00:00", root["exportedAt"]!!.jsonPrimitive.content)
        val items = root["transactions"]!!.jsonArray
        assertEquals(2, items.size)

        val first = items[0].jsonObject
        assertEquals("1", first["id"]!!.jsonPrimitive.content)
        assertEquals("2026-11-15T13:05:00", first["dateTime"]!!.jsonPrimitive.content)
        // Monto como texto: sin redondeos de punto flotante.
        assertEquals("45900.00", first["amount"]!!.jsonPrimitive.content)
        assertEquals("COP", first["currency"]!!.jsonPrimitive.content)
        assertEquals("CREDIT", first["type"]!!.jsonPrimitive.content)
        assertEquals("TIENDA EJEMPLO", first["merchant"]!!.jsonPrimitive.content)
        assertEquals("Compras", first["category"]!!.jsonPrimitive.content)
        assertEquals("Bancolombia", first["bank"]!!.jsonPrimitive.content)
        assertEquals("1234", first["account"]!!.jsonPrimitive.content)

        assertEquals("USD", items[1].jsonObject["currency"]!!.jsonPrimitive.content)
    }

    @Test
    fun `never includes the raw sms text`() {
        val json = PcExportFormatter.format(listOf(tx(1, "1000.00")), LocalDateTime.of(2026, 12, 1, 2, 0))
        assertFalse(json.contains("Compraste"))
    }

    @Test
    fun `fingerprint changes only when the movements change`() {
        val base = PcExportFormatter.fingerprint(listOf(tx(1, "1000.00")))
        assertEquals(base, PcExportFormatter.fingerprint(listOf(tx(1, "1000.00"))))
        // El texto del SMS no se envía, así que no cambia la huella.
        assertEquals(base, PcExportFormatter.fingerprint(listOf(tx(1, "1000.00", smsBody = "otro"))))
        assertNotEquals(base, PcExportFormatter.fingerprint(listOf(tx(1, "2000.00"))))
        assertNotEquals(base, PcExportFormatter.fingerprint(listOf(tx(1, "1000.00"), tx(2, "5.00"))))
    }
}
