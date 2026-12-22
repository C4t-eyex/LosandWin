package com.pennywiseai.tracker.data.manager

import com.pennywiseai.tracker.data.database.entity.TransactionEntity
import com.pennywiseai.tracker.data.database.entity.TransactionType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class WalletDeduplicationTest {
    private fun purchase(sender: String, merchant: String) = TransactionEntity(
        amount = BigDecimal("44000"),
        merchantName = merchant,
        category = "Otros",
        transactionType = TransactionType.CREDIT,
        dateTime = LocalDateTime.of(2026, 1, 1, 12, 0),
        bankName = "Nu",
        smsSender = sender,
        transactionHash = "at:$sender:$merchant"
    )

    @Test
    fun `Wallet y Nu son la misma compra aunque nombren distinto el comercio`() {
        assertTrue(
            TransactionDeduplication.isSameCharge(purchase("Google Wallet", "Comercio 12"), purchase("Nu", "COMERCIO SAS"))
        )
    }

    @Test
    fun `dos avisos de Wallet en comercios distintos son dos compras`() {
        assertFalse(
            TransactionDeduplication.isSameCharge(purchase("Google Wallet", "Comercio A"), purchase("Google Wallet", "Comercio B"))
        )
    }
}
