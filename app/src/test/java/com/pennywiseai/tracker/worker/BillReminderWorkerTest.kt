package com.pennywiseai.tracker.worker

import com.pennywiseai.tracker.data.database.entity.AccountBalanceEntity
import com.pennywiseai.tracker.data.database.entity.SubscriptionDirection
import com.pennywiseai.tracker.data.database.entity.SubscriptionEntity
import com.pennywiseai.tracker.data.database.entity.SubscriptionState
import com.pennywiseai.tracker.domain.spending.CardBill
import com.pennywiseai.tracker.domain.spending.CardBillStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

/** The reminder picks only active expense bills due exactly tomorrow. */
class BillReminderWorkerTest {

    private val today = LocalDate.of(2026, 3, 10)

    private fun sub(
        id: Long,
        due: LocalDate?,
        state: SubscriptionState = SubscriptionState.ACTIVE,
        direction: SubscriptionDirection = SubscriptionDirection.EXPENSE
    ) = SubscriptionEntity(
        id = id, merchantName = "Sub $id", amount = BigDecimal("10"), nextPaymentDate = due,
        state = state, currency = "SAR", direction = direction
    )

    @Test
    fun `only active expense subscriptions due tomorrow are reminded`() {
        val tomorrow = today.plusDays(1)
        val subs = listOf(
            sub(1, tomorrow),
            sub(2, today),
            sub(3, today.plusDays(2)),
            sub(4, tomorrow, direction = SubscriptionDirection.INCOME),
            sub(5, tomorrow, state = SubscriptionState.HIDDEN),
            sub(6, tomorrow, state = SubscriptionState.ENDED),
            sub(7, null)
        )
        assertEquals(listOf(1L), BillReminderWorker.dueTomorrow(subs, today).map { it.id })
    }

    @Test
    fun `an unpaid card bill is reminded three days and one day before it is due`() {
        fun bill(last4: String, due: LocalDate, paid: String = "0") = CardBill(
            bankName = "Bank", accountLast4 = last4, label = "Card $last4", currency = "SAR",
            amount = BigDecimal("500"), paid = BigDecimal(paid), statementDate = due.minusDays(20), dueDate = due
        )
        val bills = listOf(
            bill("0001", today.plusDays(1)),
            bill("0002", today.plusDays(3)),
            bill("0003", today.plusDays(2)),
            bill("0004", today),
            bill("0005", today.minusDays(1)),
            bill("0006", today.plusDays(3), paid = "500"),
            bill("0007", today.plusDays(1), paid = "200")
        )
        assertEquals(listOf("0001", "0002", "0007"), BillReminderWorker.cardBillsDue(bills, today).map { it.accountLast4 })
    }

    @Test
    fun `pide el extracto a los 3 y 6 dias del corte si no se ha anotado`() {
        fun status(entered: LocalDate?) = CardBillStatus(
            card = AccountBalanceEntity(
                bankName = "Test Bank", accountLast4 = "0000", balance = BigDecimal("5000"),
                timestamp = LocalDate.of(2026, 12, 22).atStartOfDay(), isCreditCard = true, statementDay = 22
            ),
            bill = null, needsBill = true, enteredStatement = entered
        )
        fun asked(entered: LocalDate?, day: Int) =
            BillReminderWorker.statementsToAsk(listOf(status(entered)), LocalDate.of(2026, 12, day)).size

        assertEquals(1, asked(null, 25))
        assertEquals(1, asked(LocalDate.of(2026, 11, 22), 28))
        assertEquals(0, asked(null, 24))
        assertEquals(0, asked(LocalDate.of(2026, 12, 22), 25))
    }
}
