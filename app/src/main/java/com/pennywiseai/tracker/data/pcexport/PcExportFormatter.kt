package com.pennywiseai.tracker.data.pcexport

import com.pennywiseai.tracker.data.database.entity.TransactionEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * LosandWin "Enviar al PC": convierte los movimientos en el JSON que lee el script del PC.
 *
 * Cada movimiento lleva su propia moneda y el monto como texto exacto (nunca se suman
 * monedas aquí). No incluye el texto del SMS: al PC solo va lo necesario.
 */
object PcExportFormatter {

    const val FORMAT_VERSION = 1

    @Serializable
    data class PcExportFile(
        val app: String = "LosandWin",
        val version: Int = FORMAT_VERSION,
        val exportedAt: String = "",
        val transactions: List<PcTransaction> = emptyList(),
        val categories: List<PcCategory> = emptyList(),
        val brands: Map<String, String> = emptyMap(),
        val logos: Map<String, String> = emptyMap(),
        val appearance: PcAppearance? = null,
        val userName: String? = null,
        val photo: String? = null,
    )

    @Serializable
    data class PcTransaction(
        val id: Long = 0,
        val dateTime: String = "",
        val amount: String = "0",
        val currency: String = "",
        val type: String = "",
        val merchant: String = "",
        val category: String = "",
        val bank: String? = null,
        val account: String? = null,
        val description: String? = null,
        val reference: String? = null,
    )

    private val json = Json {
        prettyPrint = true
        // Escribe también "app", "version" y los campos nulos: el PC espera todas las claves.
        encodeDefaults = true
    }

    // Formato fijo con segundos: LocalDateTime.toString() los omite cuando son cero.
    private val dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

    fun format(
        transactions: List<TransactionEntity>,
        exportedAt: LocalDateTime,
        extra: PcPersonalization = PcPersonalization(),
    ): String = encode(transactions, exportedAt.format(dateFormat), extra)

    private fun encode(transactions: List<TransactionEntity>, exportedAt: String, extra: PcPersonalization) =
        json.encodeToString(
            PcExportFile.serializer(),
            PcExportFile(
                exportedAt = exportedAt,
                transactions = transactions.map { it.toPc() },
                categories = extra.categories,
                brands = extra.brands,
                logos = extra.logos,
                appearance = extra.appearance,
                userName = extra.userName,
                photo = extra.photo,
            ),
        )

    /**
     * Huella (SHA-256) de los movimientos que se enviarían, sin la hora del envío:
     * si no cambia, el envío diario no reescribe el archivo (ahorra batería y datos).
     */
    fun fingerprint(
        transactions: List<TransactionEntity>,
        extra: PcPersonalization = PcPersonalization(),
    ): String {
        val text = encode(transactions, "", extra)
        return java.security.MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }

    private fun TransactionEntity.toPc() = PcTransaction(
        id = id,
        dateTime = dateTime.format(dateFormat),
        amount = amount.toPlainString(),
        currency = currency,
        type = transactionType.name,
        merchant = merchantName,
        category = category,
        bank = bankName,
        account = accountNumber,
        description = description,
        reference = reference,
    )
}
