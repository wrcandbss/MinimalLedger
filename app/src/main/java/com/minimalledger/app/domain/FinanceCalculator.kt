package com.minimalledger.app.domain

import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.data.db.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

object FinanceCalculator {

    /**
     * Global currency formatter supporting the 'showDecimals' preference.
     * When showDecimals is false, decimals are truncated directly WITHOUT rounding (e.g. 1400.99 -> ¥1,400).
     */
    fun formatMoney(
        amount: Double,
        showDecimals: Boolean = true,
        showSymbol: Boolean = true
    ): String {
        val safeAmount = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val isNegative = safeAmount < 0.0
        val absVal = abs(safeAmount)
        val formattedAbs = if (showDecimals) {
            val bd = BigDecimal.valueOf(absVal).setScale(2, RoundingMode.HALF_UP)
            DecimalFormat("#,##0.00").format(bd)
        } else {
            // Truncate toward zero without rounding
            val truncated = BigDecimal.valueOf(absVal).setScale(0, RoundingMode.DOWN)
            DecimalFormat("#,##0").format(truncated)
        }
        val prefix = buildString {
            if (isNegative) append("-")
            if (showSymbol) append("¥")
        }
        return "$prefix$formattedAbs"
    }

    /**
     * Formats daily net balance (income - expense) for calendar cells without visual rounding
     * so values stay consistent with period totals (e.g. 1042.60 -> "-1042.6", never "-1043").
     * Only abbreviates when >= 10,000 using explicit unit ("w").
     */
    fun formatCalendarNetAmount(
        netAmount: Double,
        showDecimals: Boolean = true
    ): String {
        val safe = if (netAmount.isNaN() || netAmount.isInfinite()) 0.0 else netAmount
        val roundedCents = BigDecimal.valueOf(abs(safe)).setScale(2, RoundingMode.HALF_UP)
        if (roundedCents.compareTo(BigDecimal.ZERO) == 0) {
            return "0"
        }
        val sign = if (safe > 0.0) "+" else "-"
        if (roundedCents >= BigDecimal(10000)) {
            val wBig = roundedCents
                .divide(BigDecimal(10000), 1, RoundingMode.DOWN)
                .stripTrailingZeros()
            return "$sign${wBig.toPlainString()}w"
        }
        val formattedAbs = if (showDecimals) {
            roundedCents.stripTrailingZeros().toPlainString()
        } else {
            roundedCents.setScale(0, RoundingMode.DOWN).toPlainString()
        }
        return "$sign$formattedAbs"
    }

    /**
     * Evaluates a simple arithmetic expression supporting '+' and '-' (e.g. "35+12.5-4").
     * Returns null if empty or invalid, or rounded to 2 decimal places if valid.
     */
    fun evaluateAmountExpression(raw: String): Double? {
        val cleaned = raw.replace(" ", "").trim()
        if (cleaned.isEmpty()) return null

        var total = 0.0
        var currentSign = 1.0
        var idx = 0
        var hasDigit = false

        while (idx < cleaned.length) {
            val ch = cleaned[idx]
            if (ch == '+' || ch == '-') {
                currentSign = if (ch == '+') 1.0 else -1.0
                idx++
                continue
            }
            val start = idx
            var dotCount = 0
            while (idx < cleaned.length && (cleaned[idx].isDigit() || cleaned[idx] == '.')) {
                if (cleaned[idx] == '.') dotCount++
                if (dotCount > 1) return null
                idx++
            }
            if (idx == start) return null
            val numStr = cleaned.substring(start, idx)
            val num = numStr.toDoubleOrNull() ?: return null
            total += currentSign * num
            hasDigit = true
        }

        if (!hasDigit) return null
        val rounded = (total * 100.0).roundToLong() / 100.0
        return if (rounded >= 0.0) rounded else 0.0
    }

    data class AssetMetrics(
        val daysUsed: Long,
        val dailyCost: Double
    )

    /**
     * Computes days used and daily average cost for a fixed asset.
     * Minimum 1 day used to avoid division by zero on same-day purchases.
     */
    fun calculateAssetMetrics(
        purchasePrice: Double,
        purchaseDateEpochDay: Long,
        todayEpochDay: Long,
        isRetired: Boolean = false,
        retiredEpochDay: Long? = null
    ): AssetMetrics {
        val effectiveEndDay = if (isRetired && retiredEpochDay != null) {
            retiredEpochDay
        } else {
            todayEpochDay
        }
        val rawDays = (effectiveEndDay - purchaseDateEpochDay) + 1L
        val daysUsed = max(1L, rawDays)
        val dailyCost = if (purchasePrice <= 0.0) 0.0 else purchasePrice / daysUsed.toDouble()
        return AssetMetrics(daysUsed = daysUsed, dailyCost = dailyCost)
    }

    data class GoalWaterlineResult(
        val nominalSaved: Double,
        val realTotalBalance: Double,
        val effectiveSaved: Double,
        val nominalProgress: Float,
        val effectiveProgress: Float,
        val isWaterlineDropped: Boolean
    )

    /**
     * Implements the Real Waterline Linkage Rule:
     * - realTotalBalance = totalIncome - totalExpense
     * - When realTotalBalance >= nominalSaved, effectiveSaved = nominalSaved
     * - When realTotalBalance < nominalSaved, effectiveSaved drops to max(0.0, realTotalBalance)
     */
    fun calculateGoalWaterline(
        nominalSaved: Double,
        realTotalBalance: Double,
        targetAmount: Double
    ): GoalWaterlineResult {
        val safeNominal = max(0.0, nominalSaved)
        val safeTarget = max(0.01, targetAmount)
        val effective = max(0.0, min(safeNominal, realTotalBalance))
        val nominalProgress = (safeNominal / safeTarget).toFloat().coerceIn(0f, 1f)
        val effectiveProgress = (effective / safeTarget).toFloat().coerceIn(0f, 1f)
        val isDropped = realTotalBalance < safeNominal && safeNominal > 0.0
        return GoalWaterlineResult(
            nominalSaved = safeNominal,
            realTotalBalance = realTotalBalance,
            effectiveSaved = effective,
            nominalProgress = nominalProgress,
            effectiveProgress = effectiveProgress,
            isWaterlineDropped = isDropped
        )
    }

    fun calculateNextOccurrence(
        fromEpochDay: Long,
        frequency: String,
        dayOfWeek: Int,
        dayOfMonth: Int,
        monthOfYear: Int
    ): Long {
        val date = LocalDate.ofEpochDay(fromEpochDay)
        return when (frequency) {
            "DAILY" -> date.plusDays(1).toEpochDay()
            "WEEKLY" -> {
                val targetDow = DayOfWeek.of(dayOfWeek.coerceIn(1, 7))
                var next = date.plusDays(1)
                while (next.dayOfWeek != targetDow) {
                    next = next.plusDays(1)
                }
                next.toEpochDay()
            }
            "MONTHLY" -> {
                val nextMonth = YearMonth.from(date).plusMonths(1)
                val clampedDay = dayOfMonth.coerceIn(1, nextMonth.lengthOfMonth())
                nextMonth.atDay(clampedDay).toEpochDay()
            }
            "YEARLY" -> {
                val nextYear = date.year + 1
                val ym = YearMonth.of(nextYear, monthOfYear.coerceIn(1, 12))
                val clampedDay = dayOfMonth.coerceIn(1, ym.lengthOfMonth())
                ym.atDay(clampedDay).toEpochDay()
            }
            else -> date.plusMonths(1).toEpochDay()
        }
    }

    /**
     * Waterfall allocation of global real balance across ordered savings goals.
     * Ensures:
     * - When realTotalBalance >= sum(nominal), every goal is fully funded (State A).
     * - When realTotalBalance drops, earlier goals consume available balance first; later goals
     *   may drop to partial freeze (State B) or full freeze (State C: effective == 0 && nominal > 0).
     */
    fun allocateGoalsWaterline(
        goalNominalPairs: List<Pair<Long, Double>>,
        targetAmounts: Map<Long, Double>,
        realTotalBalance: Double
    ): Map<Long, GoalWaterlineResult> {
        var remaining = max(0.0, realTotalBalance)
        val result = mutableMapOf<Long, GoalWaterlineResult>()
        for ((goalId, nominal) in goalNominalPairs) {
            val safeNominal = max(0.0, nominal)
            val safeTarget = max(0.01, targetAmounts[goalId] ?: 1.0)
            val effective = max(0.0, min(safeNominal, remaining))
            remaining = max(0.0, remaining - effective)
            val nominalProgress = (safeNominal / safeTarget).toFloat().coerceIn(0f, 1f)
            val effectiveProgress = (effective / safeTarget).toFloat().coerceIn(0f, 1f)
            result[goalId] = GoalWaterlineResult(
                nominalSaved = safeNominal,
                realTotalBalance = realTotalBalance,
                effectiveSaved = effective,
                nominalProgress = nominalProgress,
                effectiveProgress = effectiveProgress,
                isWaterlineDropped = effective < safeNominal && safeNominal > 0.0
            )
        }
        return result
    }

    fun daysRemaining(targetEpochDay: Long, todayEpochDay: Long): Long {
        return ChronoUnit.DAYS.between(
            LocalDate.ofEpochDay(todayEpochDay),
            LocalDate.ofEpochDay(targetEpochDay)
        )
    }

    enum class ReportPeriodType(val label: String) {
        WEEKLY("周报"),
        MONTHLY("月报"),
        YEARLY("年报")
    }

    data class TrendPoint(
        val axisLabel: String,
        val tooltipPrefix: String,
        val amount: Double
    )

    data class ReportSummary(
        val periodLabel: String,
        val chartTitle: String,
        val startDate: LocalDate,
        val endDate: LocalDate,
        val totalSelected: Double,
        val dailyAverage: Double,
        val deltaVsPrevious: Double,
        val netBalance: Double,
        val trendPoints: List<TrendPoint>,
        val plottedCount: Int,
        val filteredTransactions: List<TransactionEntity>
    )

    fun computeReportSummary(
        transactions: List<TransactionEntity>,
        periodType: ReportPeriodType,
        periodOffset: Int, // 0 = current, -1 = previous, etc.
        txType: String,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): ReportSummary {
        val isExpense = txType == TransactionType.EXPENSE
        val typeLabel = if (isExpense) "支出" else "收入"

        val bounds = when (periodType) {
            ReportPeriodType.WEEKLY -> {
                val targetRef = today.plusWeeks(periodOffset.toLong())
                val monday = targetRef.with(DayOfWeek.MONDAY)
                val sunday = monday.plusDays(6)
                val pMonday = monday.minusWeeks(1)
                val pSunday = sunday.minusWeeks(1)
                val m1 = monday.monthValue.toString().padStart(2, '0')
                val d1 = monday.dayOfMonth.toString().padStart(2, '0')
                val m2 = sunday.monthValue.toString().padStart(2, '0')
                val d2 = sunday.dayOfMonth.toString().padStart(2, '0')
                val label = "$m1/$d1-$m2/$d2"
                val isCurrentWeek = !today.isBefore(monday) && !today.isAfter(sunday)
                val weekNum = monday.get(WeekFields.ISO.weekOfWeekBasedYear())
                PeriodBounds(
                    start = monday,
                    end = sunday,
                    prevStart = pMonday,
                    prevEnd = pSunday,
                    label = label,
                    shortName = if (isCurrentWeek) "本周" else "第${weekNum}周"
                )
            }
            ReportPeriodType.MONTHLY -> {
                val ym = YearMonth.from(today).plusMonths(periodOffset.toLong())
                val pYm = ym.minusMonths(1)
                val mm = ym.monthValue.toString().padStart(2, '0')
                PeriodBounds(
                    start = ym.atDay(1),
                    end = ym.atEndOfMonth(),
                    prevStart = pYm.atDay(1),
                    prevEnd = pYm.atEndOfMonth(),
                    label = "${ym.year}年${mm}月",
                    shortName = "${ym.monthValue}月"
                )
            }
            ReportPeriodType.YEARLY -> {
                val y = today.year + periodOffset
                PeriodBounds(
                    start = LocalDate.of(y, 1, 1),
                    end = LocalDate.of(y, 12, 31),
                    prevStart = LocalDate.of(y - 1, 1, 1),
                    prevEnd = LocalDate.of(y - 1, 12, 31),
                    label = "${y}年",
                    shortName = "${y}年"
                )
            }
        }

        val startDate = bounds.start
        val endDate = bounds.end

        val currentPeriodTxs = transactions.filter { tx ->
            val d = Instant.ofEpochMilli(tx.timestampMillis).atZone(zone).toLocalDate()
            !d.isBefore(startDate) && !d.isAfter(endDate)
        }
        val prevPeriodTxs = transactions.filter { tx ->
            val d = Instant.ofEpochMilli(tx.timestampMillis).atZone(zone).toLocalDate()
            !d.isBefore(bounds.prevStart) && !d.isAfter(bounds.prevEnd)
        }

        val totalExpense = currentPeriodTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val totalIncome = currentPeriodTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val totalSelected = if (isExpense) totalExpense else totalIncome
        val netBalance = totalIncome - totalExpense

        val prevSelected = prevPeriodTxs.filter { it.type == txType }.sumOf { it.amount }
        val deltaVsPrevious = totalSelected - prevSelected

        val effectiveEndForAvg = when {
            today.isBefore(startDate) -> endDate
            today.isAfter(endDate) -> endDate
            else -> today
        }
        val elapsedDays = max(1L, ChronoUnit.DAYS.between(startDate, effectiveEndForAvg) + 1L)
        val dailyAverage = totalSelected / elapsedDays.toDouble()

        val selectedTxs = currentPeriodTxs.filter { it.type == txType }

        val trendPoints = when (periodType) {
            ReportPeriodType.WEEKLY -> {
                val byDate = selectedTxs.groupBy {
                    Instant.ofEpochMilli(it.timestampMillis).atZone(zone).toLocalDate()
                }
                (0..6).map { offset ->
                    val d = startDate.plusDays(offset.toLong())
                    val sum = byDate[d]?.sumOf { it.amount } ?: 0.0
                    TrendPoint(
                        axisLabel = "${d.monthValue}/${d.dayOfMonth}",
                        tooltipPrefix = "${d.monthValue}/${d.dayOfMonth}",
                        amount = sum
                    )
                }
            }
            ReportPeriodType.MONTHLY -> {
                val byDay = selectedTxs.groupBy {
                    Instant.ofEpochMilli(it.timestampMillis).atZone(zone).toLocalDate().dayOfMonth
                }
                val daysInMonth = endDate.dayOfMonth
                (1..daysInMonth).map { day ->
                    val sum = byDay[day]?.sumOf { it.amount } ?: 0.0
                    TrendPoint(
                        axisLabel = "${startDate.monthValue}/$day",
                        tooltipPrefix = "${startDate.monthValue}/$day",
                        amount = sum
                    )
                }
            }
            ReportPeriodType.YEARLY -> {
                val byMonth = selectedTxs.groupBy {
                    Instant.ofEpochMilli(it.timestampMillis).atZone(zone).toLocalDate().monthValue
                }
                (1..12).map { m ->
                    val sum = byMonth[m]?.sumOf { it.amount } ?: 0.0
                    TrendPoint(
                        axisLabel = "${m}月",
                        tooltipPrefix = "${startDate.year}/$m",
                        amount = sum
                    )
                }
            }
        }

        // Stop plotting future blank days in ongoing periods: draw up to max(todayIndex, lastNonZeroIndex)
        val lastNonZeroIdx = trendPoints.indexOfLast { it.amount > 0.0 }
        val plottedCount = when {
            today.isAfter(endDate) -> trendPoints.size // Completed past period -> full plot
            today.isBefore(startDate) -> {
                if (lastNonZeroIdx >= 0) lastNonZeroIdx + 1 else 0
            }
            else -> {
                val todayIdx = when (periodType) {
                    ReportPeriodType.WEEKLY -> ChronoUnit.DAYS.between(startDate, today).toInt().coerceIn(0, 6)
                    ReportPeriodType.MONTHLY -> (today.dayOfMonth - 1).coerceIn(0, trendPoints.lastIndex)
                    ReportPeriodType.YEARLY -> (today.monthValue - 1).coerceIn(0, 11)
                }
                max(todayIdx, lastNonZeroIdx) + 1
            }
        }.coerceIn(0, trendPoints.size)

        return ReportSummary(
            periodLabel = bounds.label,
            chartTitle = "${bounds.shortName}${typeLabel}趋势",
            startDate = startDate,
            endDate = endDate,
            totalSelected = totalSelected,
            dailyAverage = dailyAverage,
            deltaVsPrevious = deltaVsPrevious,
            netBalance = netBalance,
            trendPoints = trendPoints,
            plottedCount = plottedCount,
            filteredTransactions = selectedTxs
        )
    }

    private data class PeriodBounds(
        val start: LocalDate,
        val end: LocalDate,
        val prevStart: LocalDate,
        val prevEnd: LocalDate,
        val label: String,
        val shortName: String
    )
}
