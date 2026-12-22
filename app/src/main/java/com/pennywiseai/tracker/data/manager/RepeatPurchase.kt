package com.pennywiseai.tracker.data.manager

import android.content.Context
import android.provider.Telephony
import com.pennywiseai.parser.core.ParsedTransaction

/** LosandWin: prefijo del hash de una compra repetida; su texto ya está en otra fila y es otro cargo. */
const val REPEAT_HASH_PREFIX = "rep:"

/**
 * Posición del SMS recibido en [timestamp] entre los de texto idéntico, según la hora del
 * operador (date_sent). [rows] son pares (date, date_sent) de la bandeja.
 */
fun repeatNumber(rows: List<Pair<Long, Long>>, timestamp: Long): Int {
    // El receptor en vivo trae date_sent; el escaneo de la bandeja trae date.
    val sent = rows.firstOrNull { it.first == timestamp }?.second ?: timestamp
    if (sent <= 0) return 1
    return rows.map { it.second }.filter { it in 1 until sent }.distinct().size + 1
}

/** Da un hash propio a la segunda compra (y siguientes) cuyo SMS es idéntico al de una anterior. */
fun ParsedTransaction.distinctIfRepeatPurchase(context: Context, timestamp: Long): ParsedTransaction {
    // Solo compras: los abonos repetidos de Bancolombia pueden ser reenvíos del mismo pago.
    if (!isDatedBancolombiaAlert(smsBody, bankName) || !smsBody.contains("compraste", ignoreCase = true)) return this
    val rows = runCatching {
        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.DATE, Telephony.Sms.DATE_SENT),
            "${Telephony.Sms.ADDRESS} = ? AND ${Telephony.Sms.BODY} = ?",
            arrayOf(sender, smsBody),
            null
        )?.use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getLong(1)) }
        }
    }.getOrNull().orEmpty()
    val number = repeatNumber(rows, timestamp)
    if (number == 1) return this
    val base = transactionHash?.takeIf { it.isNotBlank() } ?: generateTransactionId()
    return copy(transactionHash = "$REPEAT_HASH_PREFIX$number:$base")
}
