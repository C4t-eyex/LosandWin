package com.pennywiseai.tracker.data.pcexport

import com.pennywiseai.tracker.data.database.entity.TransactionEntity
import com.pennywiseai.tracker.data.database.entity.TransactionType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Datos de uso que la persona aceptó compartir: comercio, categoría, banco y veces.
 * Solo compras: los envíos, pagos e ingresos suelen llevar nombres de personas.
 * Nunca montos, fechas, cuentas ni SMS.
 */
object UsageRecords {
    data class Row(val merchant: String, val category: String, val bank: String, val count: Int)

    private const val MAX_ROWS = 3000

    // Teléfonos, cédulas y cuentas: un comercio con muchos dígitos seguidos no se envía.
    private val longNumber = Regex("""\d{6,}""")
    // Lista de permitidos: el mensaje del banco tiene que decir que fue una compra.
    private val purchase = Regex("""\b(compra|compraste|purchase|purchased)\b""", RegexOption.IGNORE_CASE)

    fun from(transactions: List<TransactionEntity>): List<Row> =
        transactions
            .asSequence()
            .filter {
                !it.isDeleted &&
                    (it.transactionType == TransactionType.EXPENSE || it.transactionType == TransactionType.CREDIT) &&
                    purchase.containsMatchIn(it.smsBody.orEmpty())
            }
            .map { Triple(it.merchantName.trim(), it.category.trim(), it.bankName.orEmpty().trim()) }
            .filter { (merchant, category, _) ->
                merchant.isNotEmpty() && category.isNotEmpty() && !longNumber.containsMatchIn(merchant)
            }
            .groupingBy { it }
            .eachCount()
            .map { (key, count) -> Row(key.first.take(200), key.second.take(100), key.third.take(100), count) }
            .sortedByDescending { it.count }
            .take(MAX_ROWS)

    fun json(source: String, rows: List<Row>): String = Json.encodeToString(
        kotlinx.serialization.json.JsonObject.serializer(),
        buildJsonObject {
            put("source", source)
            putJsonArray("items") {
                rows.forEach {
                    addJsonObject {
                        put("merchant", it.merchant)
                        put("category", it.category)
                        put("bank", it.bank)
                        put("count", it.count)
                    }
                }
            }
        }
    )
}
