package com.pennywiseai.tracker.worker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebAddressTest {
    private val key = "clave-de-prueba"
    private val good = "https://ejemplo.trycloudflare.com 1b733e0b0cf13c80f8a41946c6439163e0ffd57ad24e8f29c7affe2eceedb733"

    @Test
    fun channelComesFromTheKey() {
        assertEquals("https://ntfy.sh/lw-90e0d64be275e314dc21b197757bac24", WebAddress.channelUrl(key))
    }

    @Test
    fun onlySignedAddressesCount() {
        assertEquals("https://ejemplo.trycloudflare.com", WebAddress.latest(listOf(good, "https://falsa.example 1b733e0b0cf13c80f8a41946c6439163e0ffd57ad24e8f29c7affe2eceedb733"), key))
        assertNull(WebAddress.latest(listOf("https://falsa.example", good), "otra"))
    }
}
