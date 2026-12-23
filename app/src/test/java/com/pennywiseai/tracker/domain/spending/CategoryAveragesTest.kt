package com.pennywiseai.tracker.domain.spending

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

class CategoryAveragesTest {
    private val month = YearMonth.of(2026, 12)
    private fun spent(vararg pairs: Pair<String, Int>) = pairs.associate { it.first to BigDecimal(it.second) }

    @Test
    fun averagesOnlyMonthsWithSpendingAndFlagsWhatWentOver() {
        val data = mapOf(
            month.minusMonths(1) to spent("Food" to 100, "Home" to 50),
            month.minusMonths(2) to spent("Food" to 200),
            month to spent("Food" to 151, "Home" to 25, "New" to 9)
        )
        assertEquals(spent("Food" to 150, "Home" to 25), CategoryAverages.before(month, data))
        assertEquals(listOf("Food"), CategoryAverages.exceeded(month, data))
    }

    @Test
    fun oneMonthOfHistoryIsNotAnAverage() {
        val data = mapOf(month.minusMonths(1) to spent("Food" to 1), month to spent("Food" to 2))
        assertEquals(emptyList<String>(), CategoryAverages.exceeded(month, data))
    }
}
