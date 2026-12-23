package com.pennywiseai.tracker.domain.spending

import com.pennywiseai.tracker.data.database.entity.TransactionType
import com.pennywiseai.tracker.data.database.entity.TransactionWithSplits
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

/** What each category usually costs a month. Callers pass one currency only. */
object CategoryAverages {
    private const val HISTORY_MONTHS = 3
    private const val MINIMUM_MONTHS = 2

    /** Spending (debit and card) per month and category. */
    fun byMonth(transactions: List<TransactionWithSplits>): Map<YearMonth, Map<String, BigDecimal>> =
        transactions
            .filter { it.transaction.transactionType in setOf(TransactionType.EXPENSE, TransactionType.CREDIT) }
            .groupBy { YearMonth.from(it.transaction.dateTime) }
            .mapValues { (_, month) ->
                month.flatMap { it.getAmountByCategory().entries }
                    .groupBy({ it.key }, { it.value })
                    .mapValues { (_, amounts) -> amounts.fold(BigDecimal.ZERO, BigDecimal::add) }
            }

    /**
     * Average of the three months before [month]. Only months with any spending
     * count, and it takes two of them to call something usual.
     */
    fun before(
        month: YearMonth,
        byMonth: Map<YearMonth, Map<String, BigDecimal>>
    ): Map<String, BigDecimal> {
        val history = (1L..HISTORY_MONTHS).mapNotNull { byMonth[month.minusMonths(it)] }
        if (history.size < MINIMUM_MONTHS) return emptyMap()
        return history.flatMap { it.keys }.toSet().associateWith { category ->
            history.fold(BigDecimal.ZERO) { sum, spent -> sum + (spent[category] ?: BigDecimal.ZERO) }
                .divide(history.size.toBigDecimal(), 0, RoundingMode.HALF_UP)
        }
    }

    /** Categories that spent more than their average in [month]. */
    fun exceeded(
        month: YearMonth,
        byMonth: Map<YearMonth, Map<String, BigDecimal>>
    ): List<String> {
        val average = before(month, byMonth)
        return byMonth[month].orEmpty()
            .filter { (category, spent) ->
                val usual = average[category] ?: return@filter false
                usual.signum() > 0 && spent > usual
            }
            .keys.sorted()
    }
}
