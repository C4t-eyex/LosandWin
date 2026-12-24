package com.pennywiseai.tracker.worker

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Cuando la dirección de la web cambia, el servidor la publica en ntfy.sh. El canal sale de la
 * clave y cada mensaje va firmado con ella: quien conozca el canal no puede colar otra dirección.
 */
object WebAddress {
    fun channelUrl(key: String): String =
        "https://ntfy.sh/lw-" + hex(MessageDigest.getInstance("SHA-256").digest("losandwin-topic:$key".toByteArray())).take(32)

    /** La última dirección https con firma válida, o null. Cada línea es "dirección firma". */
    fun latest(lines: List<String>, key: String): String? {
        if (key.isBlank()) return null
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(key.toByteArray(), "HmacSHA256")) }
        return lines.asReversed().firstNotNullOfOrNull { line ->
            val parts = line.trim().split(' ')
            val address = parts.first()
            val valid = parts.size == 2 &&
                address.startsWith("https://") &&
                MessageDigest.isEqual(hex(mac.doFinal(address.toByteArray())).toByteArray(), parts[1].toByteArray())
            address.takeIf { valid }
        }
    }

    private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }
}
