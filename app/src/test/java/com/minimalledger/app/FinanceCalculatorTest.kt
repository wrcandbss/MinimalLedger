package com.minimalledger.app

import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.data.db.TransactionType
import com.minimalledger.app.data.prefs.CalendarDateMarker
import com.minimalledger.app.domain.FinanceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class FinanceCalculatorTest {

    @Test
    fun `evaluateAmountExpression supports addition and subtraction`() {
        assertEquals(43.5, FinanceCalculator.evaluateAmountExpression("35+12.5-4")!!, 0.001)
        assertEquals(100.0, FinanceCalculator.evaluateAmountExpression("100")!!, 0.001)
        assertEquals(0.0, FinanceCalculator.evaluateAmountExpression("10-25")!!, 0.001)
        assertNull(FinanceCalculator.evaluateAmountExpression(""))
        assertNull(FinanceCalculator.evaluateAmountExpression("12..3"))
    }

    @Test
    fun `calculateAssetMetrics handles same day and multi day depreciation`() {
        val day0 = LocalDate.of(2026, 1, 1).toEpochDay()
        val sameDay = FinanceCalculator.calculateAssetMetrics(1000.0, day0, day0)
        assertEquals(1L, sameDay.daysUsed)
        assertEquals(1000.0, sameDay.dailyCost, 0.001)

        val day10 = LocalDate.of(2026, 1, 10).toEpochDay()
        val tenDays = FinanceCalculator.calculateAssetMetrics(1000.0, day0, day10)
        assertEquals(10L, tenDays.daysUsed)
        assertEquals(100.0, tenDays.dailyCost, 0.001)

        val retired = FinanceCalculator.calculateAssetMetrics(
            purchasePrice = 1000.0,
            purchaseDateEpochDay = day0,
            todayEpochDay = LocalDate.of(2026, 12, 1).toEpochDay(),
            isRetired = true,
            retiredEpochDay = LocalDate.of(2026, 1, 5).toEpochDay()
        )
        assertEquals(5L, retired.daysUsed)
        assertEquals(200.0, retired.dailyCost, 0.001)
    }

    @Test
    fun `calculateGoalWaterline caps progress when real balance drops below nominal`() {
        // Case 1: Real balance >= nominal saved -> normal progress
        val healthy = FinanceCalculator.calculateGoalWaterline(
            nominalSaved = 3000.0,
            realTotalBalance = 5000.0,
            targetAmount = 6000.0
        )
        assertEquals(3000.0, healthy.effectiveSaved, 0.001)
        assertEquals(0.5f, healthy.effectiveProgress, 0.001f)
        assertFalse(healthy.isWaterlineDropped)

        // Case 2: Daily spending reduced real balance below nominal -> auto rollback
        val dropped = FinanceCalculator.calculateGoalWaterline(
            nominalSaved = 3000.0,
            realTotalBalance = 1500.0,
            targetAmount = 6000.0
        )
        assertEquals(1500.0, dropped.effectiveSaved, 0.001)
        assertEquals(0.5f, dropped.nominalProgress, 0.001f)
        assertEquals(0.25f, dropped.effectiveProgress, 0.001f)
        assertTrue(dropped.isWaterlineDropped)

        // Case 3: Negative real balance -> effective saved floors at 0
        val negative = FinanceCalculator.calculateGoalWaterline(
            nominalSaved = 2000.0,
            realTotalBalance = -200.0,
            targetAmount = 4000.0
        )
        assertEquals(0.0, negative.effectiveSaved, 0.001)
        assertEquals(0.0f, negative.effectiveProgress, 0.001f)
        assertTrue(negative.isWaterlineDropped)
    }

    @Test
    fun `formatMoney truncates decimals without rounding when showDecimals is false`() {
        assertEquals("¥1,400.50", FinanceCalculator.formatMoney(1400.5, showDecimals = true))
        assertEquals("¥1,400.99", FinanceCalculator.formatMoney(1400.99, showDecimals = true))
        assertEquals("¥1,400", FinanceCalculator.formatMoney(1400.99, showDecimals = false))
        assertEquals("-¥1,400", FinanceCalculator.formatMoney(-1400.99, showDecimals = false))
        assertEquals("1,400", FinanceCalculator.formatMoney(1400.99, showDecimals = false, showSymbol = false))
    }

    @Test
    fun `calculateNextOccurrence handles monthly end-of-month clamping`() {
        val jan31 = LocalDate.of(2026, 1, 31).toEpochDay()
        val next = FinanceCalculator.calculateNextOccurrence(
            fromEpochDay = jan31,
            frequency = "MONTHLY",
            dayOfWeek = 6,
            dayOfMonth = 31,
            monthOfYear = 1
        )
        assertEquals(LocalDate.of(2026, 2, 28), LocalDate.ofEpochDay(next))
    }

    @Test
    fun `computeReportSummary computes weekly monthly yearly totals delta and trend points`() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 2) // Wednesday of ISO week 49
        val dec1 = LocalDate.of(2026, 12, 1).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val dec2 = LocalDate.of(2026, 12, 2).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val nov15 = LocalDate.of(2026, 11, 15).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()

        val txs = listOf(
            TransactionEntity(id = 1, type = TransactionType.EXPENSE, amount = 100.0, categoryNameSnapshot = "餐饮", categoryIconSnapshot = "restaurant", categoryColorSnapshot = 0, timestampMillis = dec1),
            TransactionEntity(id = 2, type = TransactionType.EXPENSE, amount = 200.0, categoryNameSnapshot = "购物", categoryIconSnapshot = "shopping_bag", categoryColorSnapshot = 0, timestampMillis = dec2),
            TransactionEntity(id = 3, type = TransactionType.INCOME, amount = 1000.0, categoryNameSnapshot = "工资", categoryIconSnapshot = "payments", categoryColorSnapshot = 0, timestampMillis = dec2),
            TransactionEntity(id = 4, type = TransactionType.EXPENSE, amount = 500.0, categoryNameSnapshot = "餐饮", categoryIconSnapshot = "restaurant", categoryColorSnapshot = 0, timestampMillis = nov15)
        )

        val monthlyExpense = FinanceCalculator.computeReportSummary(
            transactions = txs,
            periodType = FinanceCalculator.ReportPeriodType.MONTHLY,
            periodOffset = 0,
            txType = TransactionType.EXPENSE,
            today = today,
            zone = zone
        )
        assertEquals("2026年12月", monthlyExpense.periodLabel)
        assertEquals("12月支出趋势", monthlyExpense.chartTitle)
        assertEquals(300.0, monthlyExpense.totalSelected, 0.001)
        assertEquals(150.0, monthlyExpense.dailyAverage, 0.001) // 2 elapsed days (Dec 1-2)
        assertEquals(-200.0, monthlyExpense.deltaVsPrevious, 0.001) // 300 - 500
        assertEquals(700.0, monthlyExpense.netBalance, 0.001) // 1000 - 300
        assertEquals(31, monthlyExpense.trendPoints.size)
        assertEquals(2, monthlyExpense.plottedCount) // Stops at Dec 2 (today), does not draw future 0s
        assertEquals(100.0, monthlyExpense.trendPoints[0].amount, 0.001)
        assertEquals(200.0, monthlyExpense.trendPoints[1].amount, 0.001)

        val weeklyExpense = FinanceCalculator.computeReportSummary(
            transactions = txs,
            periodType = FinanceCalculator.ReportPeriodType.WEEKLY,
            periodOffset = 0,
            txType = TransactionType.EXPENSE,
            today = today,
            zone = zone
        )
        assertEquals(7, weeklyExpense.trendPoints.size)
        assertEquals(3, weeklyExpense.plottedCount) // Mon-Wed (3 days)
        assertEquals("11/30-12/06", weeklyExpense.periodLabel)

        val pastWeek = FinanceCalculator.computeReportSummary(
            transactions = txs,
            periodType = FinanceCalculator.ReportPeriodType.WEEKLY,
            periodOffset = -1,
            txType = TransactionType.EXPENSE,
            today = today,
            zone = zone
        )
        assertEquals("11/23-11/29", pastWeek.periodLabel)
        assertEquals(7, pastWeek.plottedCount)

        val janMonthly = FinanceCalculator.computeReportSummary(
            transactions = txs,
            periodType = FinanceCalculator.ReportPeriodType.MONTHLY,
            periodOffset = 1,
            txType = TransactionType.EXPENSE,
            today = today,
            zone = zone
        )
        assertEquals("2027年01月", janMonthly.periodLabel)

        val janWeekly = FinanceCalculator.computeReportSummary(
            transactions = txs,
            periodType = FinanceCalculator.ReportPeriodType.WEEKLY,
            periodOffset = 5,
            txType = TransactionType.EXPENSE,
            today = today,
            zone = zone
        )
        assertEquals("01/04-01/10", janWeekly.periodLabel)

        val yearlyIncome = FinanceCalculator.computeReportSummary(
            transactions = txs,
            periodType = FinanceCalculator.ReportPeriodType.YEARLY,
            periodOffset = 0,
            txType = TransactionType.INCOME,
            today = today,
            zone = zone
        )
        assertEquals(12, yearlyIncome.trendPoints.size)
        assertEquals(12, yearlyIncome.plottedCount) // Dec is month 12
        assertEquals(1000.0, yearlyIncome.trendPoints[11].amount, 0.001) // December
    }

    @Test
    fun `allocateGoalsWaterline supports normal partial and full frozen states`() {
        val alloc = FinanceCalculator.allocateGoalsWaterline(
            goalNominalPairs = listOf(1L to 3000.0, 2L to 2000.0, 3L to 1000.0),
            targetAmounts = mapOf(1L to 5000.0, 2L to 4000.0, 3L to 2000.0),
            realTotalBalance = 4000.0
        )
        // Goal 1: Normal (3000 / 3000)
        assertEquals(3000.0, alloc[1L]!!.effectiveSaved, 0.001)
        assertFalse(alloc[1L]!!.isWaterlineDropped)
        // Goal 2: Partial frozen (1000 available, 1000 frozen)
        assertEquals(1000.0, alloc[2L]!!.effectiveSaved, 0.001)
        assertTrue(alloc[2L]!!.isWaterlineDropped)
        // Goal 3: Full frozen even though realTotalBalance > 0
        assertEquals(0.0, alloc[3L]!!.effectiveSaved, 0.001)
        assertTrue(alloc[3L]!!.isWaterlineDropped)
    }

    @Test
    fun `CalendarDateMarker matches fixed days and last day of month`() {
        val fixed15 = CalendarDateMarker(
            id = "m1",
            label = "薪",
            dayOfMonth = 15,
            colorHex = 0xFFD97706L,
            enabled = true
        )
        assertTrue(fixed15.matchesDate(LocalDate.of(2026, 12, 15)))
        assertFalse(fixed15.matchesDate(LocalDate.of(2026, 12, 16)))

        val lastDay = CalendarDateMarker(
            id = "m2",
            label = "结",
            dayOfMonth = CalendarDateMarker.LAST_DAY_OF_MONTH,
            colorHex = 0xFF059669L,
            enabled = true
        )
        assertTrue(lastDay.matchesDate(LocalDate.of(2026, 2, 28)))
        assertFalse(lastDay.matchesDate(LocalDate.of(2024, 2, 28)))
        assertTrue(lastDay.matchesDate(LocalDate.of(2024, 2, 29)))
        assertTrue(lastDay.matchesDate(LocalDate.of(2026, 11, 30)))

        val disabled = fixed15.copy(enabled = false)
        assertFalse(disabled.matchesDate(LocalDate.of(2026, 12, 15)))
    }

    @Test
    fun `formatCalendarNetAmount avoids visual rounding and formats zero and large values`() {
        assertEquals("-90.48", FinanceCalculator.formatCalendarNetAmount(-90.48, showDecimals = true))
        assertEquals("+325", FinanceCalculator.formatCalendarNetAmount(325.00, showDecimals = true))
        assertEquals("-1042.6", FinanceCalculator.formatCalendarNetAmount(-1042.60, showDecimals = true))
        assertEquals("-1042", FinanceCalculator.formatCalendarNetAmount(-1042.60, showDecimals = false))
        assertEquals("0", FinanceCalculator.formatCalendarNetAmount(0.0, showDecimals = true))
        assertEquals("-1.2w", FinanceCalculator.formatCalendarNetAmount(-12400.0, showDecimals = true))
        assertEquals("+1w", FinanceCalculator.formatCalendarNetAmount(10000.0, showDecimals = false))
    }
}
