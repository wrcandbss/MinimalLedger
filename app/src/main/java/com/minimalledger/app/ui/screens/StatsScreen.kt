package com.minimalledger.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.minimalledger.app.data.db.CategoryEntity
import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.data.db.TransactionType
import com.minimalledger.app.data.prefs.CalendarDateMarker
import com.minimalledger.app.domain.FinanceCalculator
import com.minimalledger.app.domain.FinanceCalculator.ReportPeriodType
import com.minimalledger.app.domain.FinanceCalculator.TrendPoint
import com.minimalledger.app.ui.components.AdaptiveAmountText
import com.minimalledger.app.ui.components.AppLayoutTokens
import com.minimalledger.app.ui.components.CategoryVectorIcon
import com.minimalledger.app.ui.components.CenteredWheelPickerDialog
import com.minimalledger.app.ui.components.CleanCard
import com.minimalledger.app.ui.components.SlidingSegmentedPill
import com.minimalledger.app.ui.components.StringWheelPicker
import com.minimalledger.app.ui.components.formatGlobalCurrency
import com.minimalledger.app.ui.components.resolveTransactionCategory
import com.minimalledger.app.ui.theme.LocalIsDarkTheme
import com.minimalledger.app.ui.theme.LocalSemanticColors
import com.minimalledger.app.ui.theme.LocalShowDecimals
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private val ChartFallbackColors = listOf(
    0xFF2563EB,
    0xFF0EA5E9,
    0xFF10B981,
    0xFFF59E0B,
    0xFF8B5CF6,
    0xFFEC4899,
    0xFF14B8A6,
    0xFFF97316,
    0xFF6366F1,
    0xFFEF4444
)

@Composable
fun StatsScreen(
    selectedTab: Int,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    calendarMarkers: List<CalendarDateMarker> = CalendarDateMarker.defaultMarkers(),
    onOpenCalendarMarkers: () -> Unit = {},
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {}
) {
    val safeTab = selectedTab.coerceIn(0, 1)
    var txPendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }
    var calScrolled by remember { mutableStateOf(false) }
    var repScrolled by remember { mutableStateOf(false) }

    LaunchedEffect(safeTab, calScrolled, repScrolled) {
        onScrolledChange(if (safeTab == 0) calScrolled else repScrolled)
    }

    AnimatedContent(
        targetState = safeTab,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            fadeIn(tween(150, easing = FastOutSlowInEasing))
                .togetherWith(fadeOut(tween(100, easing = FastOutSlowInEasing)))
        },
        label = "statsSubTabTransition"
    ) { targetTab ->
        when (targetTab) {
            0 -> CalendarReviewTab(
                transactions = transactions,
                categories = categories,
                calendarMarkers = calendarMarkers,
                onOpenCalendarMarkers = onOpenCalendarMarkers,
                onEditTransaction = onEditTransaction,
                onRequestDelete = { txPendingDelete = it },
                onScrolledChange = { calScrolled = it }
            )
            else -> ReportTab(
                transactions = transactions,
                categories = categories,
                onEditTransaction = onEditTransaction,
                onRequestDelete = { txPendingDelete = it },
                onScrolledChange = { repScrolled = it }
            )
        }
    }

    if (txPendingDelete != null) {
        AlertDialog(
            onDismissRequest = { txPendingDelete = null },
            title = { Text("删除账单") },
            text = { Text("确定要删除该条账单吗？删除后不可恢复") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(txPendingDelete!!)
                        txPendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { txPendingDelete = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun CalendarReviewTab(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    calendarMarkers: List<CalendarDateMarker>,
    onOpenCalendarMarkers: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onRequestDelete: (TransactionEntity) -> Unit,
    onScrolledChange: (Boolean) -> Unit
) {
    val semantic = LocalSemanticColors.current
    val showDecimals = LocalShowDecimals.current
    val isDark = LocalIsDarkTheme.current
    val zone = ZoneId.systemDefault()
    val today = remember { LocalDate.now(zone) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }
    var isDetailsExpanded by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(listState.canScrollBackward) {
        onScrolledChange(listState.canScrollBackward)
    }

    val categoriesById = remember(categories) { categories.associateBy { it.id } }
    val categoriesByName = remember(categories) { categories.associateBy { it.name } }

    val monthTxs = remember(transactions, currentMonth) {
        transactions.filter { tx ->
            val d = Instant.ofEpochMilli(tx.timestampMillis).atZone(zone).toLocalDate()
            YearMonth.from(d) == currentMonth
        }
    }

    val dailyMap = remember(monthTxs) {
        monthTxs.groupBy { tx ->
            Instant.ofEpochMilli(tx.timestampMillis).atZone(zone).toLocalDate()
        }
    }

    val monthExpense = remember(monthTxs) {
        monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }
    val monthIncome = remember(monthTxs) {
        monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }

    val displayedTxs = remember(dailyMap, selectedDate) {
        dailyMap[selectedDate].orEmpty().sortedByDescending { it.timestampMillis }
    }
    val dayExpTotal = remember(displayedTxs) {
        displayedTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }
    val dayIncTotal = remember(displayedTxs) {
        displayedTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }

    // Default collapsed on date switch and whenever day has no records
    LaunchedEffect(selectedDate) {
        isDetailsExpanded = false
    }
    LaunchedEffect(displayedTxs.isEmpty()) {
        if (displayedTxs.isEmpty()) {
            isDetailsExpanded = false
        }
    }

    val firstOfMonth = currentMonth.atDay(1)
    val leadingEmptyDays = firstOfMonth.dayOfWeek.value - 1
    val gridStartDate = firstOfMonth.minusDays(leadingEmptyDays.toLong())

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AppLayoutTokens.ContentHorizontalPadding,
            end = AppLayoutTokens.ContentHorizontalPadding,
            top = AppLayoutTokens.ContentTopPadding,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Card 1: Minimalist Calendar Card (borderless internal grid)
        item {
            CleanCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                    // Header: Left bold clickable month trigger | Right exact month expense & income totals
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val monthHeaderText = if (currentMonth.year == today.year) {
                            "${currentMonth.monthValue}月"
                        } else {
                            "${currentMonth.year}年${currentMonth.monthValue}月"
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showMonthPicker = true }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = monthHeaderText,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "选择年月",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.padding(start = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdaptiveAmountText(
                                text = "支 ${formatGlobalCurrency(monthExpense)}",
                                fontSize = 12.5.sp,
                                minFontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = semantic.expenseRed
                            )
                            AdaptiveAmountText(
                                text = "收 ${formatGlobalCurrency(monthIncome)}",
                                fontSize = 12.5.sp,
                                minFontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = semantic.incomeGreen
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Pure-text weekday bar (Mon-Fri neutral gray, Sat-Sun highlighted primary + semi-bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { idx, w ->
                            val isWeekend = idx >= 5
                            Text(
                                text = w,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                fontWeight = if (isWeekend) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isWeekend) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Fixed 6-row (42-cell) flat grid with single-line daily net amount (no cell borders/shadows)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (week in 0 until 6) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                for (dow in 0 until 7) {
                                    val cellDate = gridStartDate.plusDays((week * 7 + dow).toLong())
                                    val isCurrentMonth = YearMonth.from(cellDate) == currentMonth

                                    if (isCurrentMonth) {
                                        val dayTxs = dailyMap[cellDate].orEmpty()
                                        val hasCellTxs = dayTxs.isNotEmpty()
                                        val dayExp = dayTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                                        val dayInc = dayTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
                                        val dayNet = dayInc - dayExp
                                        val isSelected = cellDate == selectedDate
                                        val isToday = cellDate == today
                                        val matchedMarkers = calendarMarkers.filter { it.matchesDate(cellDate) }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    selectedDate = cellDate
                                                    isDetailsExpanded = false
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 2.dp, vertical = 3.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = cellDate.dayOfMonth.toString(),
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    style = TextStyle(
                                                        fontFeatureSettings = "tnum",
                                                        lineHeight = 14.sp,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Spacer(modifier = Modifier.height(1.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(12.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (hasCellTxs) {
                                                        val netText = FinanceCalculator.formatCalendarNetAmount(
                                                            netAmount = dayNet,
                                                            showDecimals = showDecimals
                                                        )
                                                        val netColor = when {
                                                            netText == "0" -> MaterialTheme.colorScheme.onSurfaceVariant
                                                            dayNet < 0.0 -> semantic.expenseRed
                                                            else -> semantic.incomeGreen
                                                        }
                                                        AdaptiveAmountText(
                                                            text = netText,
                                                            fontSize = 8.5.sp,
                                                            minFontSize = 5.sp,
                                                            color = netColor,
                                                            textAlign = TextAlign.Center,
                                                            style = TextStyle(lineHeight = 10.sp)
                                                        )
                                                    }
                                                }
                                            }

                                            // Top-right overlaid corner badges ('今' / custom markers like '薪') without shifting number alignment
                                            if (isToday || matchedMarkers.isNotEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = (-2).dp, y = 2.dp)
                                                ) {
                                                    when {
                                                        isToday && matchedMarkers.isEmpty() -> {
                                                            MiniCalendarCornerBadge(
                                                                text = "今",
                                                                backgroundColor = MaterialTheme.colorScheme.primary,
                                                                size = 11.dp
                                                            )
                                                        }
                                                        !isToday && matchedMarkers.size == 1 -> {
                                                            MiniCalendarCornerBadge(
                                                                text = matchedMarkers[0].label.take(1),
                                                                backgroundColor = Color(matchedMarkers[0].colorHex),
                                                                size = 11.dp
                                                            )
                                                        }
                                                        isToday && matchedMarkers.isNotEmpty() -> {
                                                            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                                                MiniCalendarCornerBadge(
                                                                    text = "今",
                                                                    backgroundColor = MaterialTheme.colorScheme.primary,
                                                                    size = 9.5.dp
                                                                )
                                                                MiniCalendarCornerBadge(
                                                                    text = matchedMarkers[0].label.take(1),
                                                                    backgroundColor = Color(matchedMarkers[0].colorHex),
                                                                    size = 9.5.dp
                                                                )
                                                            }
                                                        }
                                                        else -> {
                                                            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                                                matchedMarkers.take(2).forEach { marker ->
                                                                    MiniCalendarCornerBadge(
                                                                        text = marker.label.take(1),
                                                                        backgroundColor = Color(marker.colorHex),
                                                                        size = 9.5.dp
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        // Adjacent month muted day number integrated cleanly with no border/amount/badge
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .padding(horizontal = 2.dp, vertical = 3.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = cellDate.dayOfMonth.toString(),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                                                style = TextStyle(
                                                    fontFeatureSettings = "tnum",
                                                    lineHeight = 14.sp,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Spacer(modifier = Modifier.height(13.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Collapsible Day Details Card (default collapsed, shows day expense/income summary)
        item {
            val hasTxs = displayedTxs.isNotEmpty()
            val chevronRotation by animateFloatAsState(
                targetValue = if (isDetailsExpanded && hasTxs) 180f else 0f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "calendarDetailsChevron"
            )

            CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hasTxs) {
                                isDetailsExpanded = !isDetailsExpanded
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日",
                            style = MaterialTheme.typography.titleMedium.merge(TextStyle(fontFeatureSettings = "tnum")),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (dayExpTotal > 0.0) {
                                AdaptiveAmountText(
                                    text = "支 ${formatGlobalCurrency(dayExpTotal, showSymbol = false)}",
                                    fontSize = 13.sp,
                                    minFontSize = 9.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = semantic.expenseRed
                                )
                            }
                            if (dayIncTotal > 0.0) {
                                AdaptiveAmountText(
                                    text = "收 ${formatGlobalCurrency(dayIncTotal, showSymbol = false)}",
                                    fontSize = 13.sp,
                                    minFontSize = 9.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = semantic.incomeGreen
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isDetailsExpanded && hasTxs) "收起流水详情" else "展开流水详情",
                                tint = if (hasTxs) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                                },
                                modifier = Modifier
                                    .size(22.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isDetailsExpanded && hasTxs,
                        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            displayedTxs.forEachIndexed { idx, tx ->
                                val resolved = resolveTransactionCategory(tx, categoriesById, categoriesByName)
                                TransactionRowContent(
                                    tx = tx,
                                    resolvedCategory = resolved,
                                    useSoftBadgeIcon = true,
                                    onClick = { onEditTransaction(tx) },
                                    onLongClick = { onRequestDelete(tx) }
                                )
                                if (idx < displayedTxs.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 64.dp, end = 16.dp),
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMonthPicker) {
        PeriodWheelPickerDialog(
            mode = PeriodWheelMode.YearMonthMode(
                initialMonth = currentMonth,
                onConfirmMonth = { targetMonth ->
                    currentMonth = targetMonth
                    selectedDate = if (targetMonth == YearMonth.from(today)) {
                        today
                    } else {
                        targetMonth.atDay(selectedDate.dayOfMonth.coerceAtMost(targetMonth.lengthOfMonth()))
                    }
                    isDetailsExpanded = false
                    showMonthPicker = false
                }
            ),
            onDismiss = { showMonthPicker = false }
        )
    }
}

@Composable
private fun MiniCalendarCornerBadge(
    text: String,
    backgroundColor: Color,
    size: Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = if (size >= 11.dp) 6.5.sp else 5.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            style = TextStyle(
                lineHeight = 7.5.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

private data class CategoryBreakdownItem(
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val amount: Double,
    val count: Int,
    val percentage: Float,
    val transactions: List<TransactionEntity>
) {
    val color: Color get() = Color(colorHex)
}

@Composable
private fun ReportTab(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    onEditTransaction: (TransactionEntity) -> Unit,
    onRequestDelete: (TransactionEntity) -> Unit,
    onScrolledChange: (Boolean) -> Unit
) {
    val semantic = LocalSemanticColors.current
    val isDark = LocalIsDarkTheme.current
    val chartBlue = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

    var periodType by remember { mutableStateOf(ReportPeriodType.WEEKLY) }
    var periodOffset by remember { mutableIntStateOf(0) }
    var txType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedChartIdx by remember { mutableStateOf<Int?>(null) }
    var selectedCategoryIdx by remember { mutableIntStateOf(0) }
    var showPeriodPickerSheet by remember { mutableStateOf(false) }
    var drilldownCategoryName by remember { mutableStateOf<String?>(null) }

    val categoriesById = remember(categories) { categories.associateBy { it.id } }
    val categoriesByName = remember(categories) { categories.associateBy { it.name } }

    val summary = remember(transactions, periodType, periodOffset, txType) {
        FinanceCalculator.computeReportSummary(
            transactions = transactions,
            periodType = periodType,
            periodOffset = periodOffset,
            txType = txType
        )
    }

    val isExpense = txType == TransactionType.EXPENSE
    val typeWord = if (isExpense) "支出" else "收入"
    val metricColor = if (isExpense) semantic.expenseRed else semantic.incomeGreen
    val hasPeriodData = summary.filteredTransactions.isNotEmpty() && summary.totalSelected > 0.0

    val categoryItems = remember(summary.filteredTransactions, summary.totalSelected, categoriesById, categoriesByName) {
        if (summary.totalSelected <= 0.0) {
            emptyList()
        } else {
            val grouped = summary.filteredTransactions.groupBy { tx ->
                resolveTransactionCategory(tx, categoriesById, categoriesByName).name
            }
            val usedColors = mutableSetOf<Long>()
            grouped.entries
                .map { (name, list) ->
                    val firstResolved = resolveTransactionCategory(list.first(), categoriesById, categoriesByName)
                    val amt = list.sumOf { it.amount }
                    Triple(name, firstResolved, list to amt)
                }
                .sortedByDescending { it.third.second }
                .mapIndexed { idx, (name, resolved, pair) ->
                    val (list, amt) = pair
                    var chosenHex = resolved.colorHex
                    if (!usedColors.add(chosenHex)) {
                        chosenHex = ChartFallbackColors[idx % ChartFallbackColors.size]
                        usedColors.add(chosenHex)
                    }
                    CategoryBreakdownItem(
                        name = name,
                        iconKey = resolved.iconKey,
                        colorHex = chosenHex,
                        amount = amt,
                        count = list.size,
                        percentage = (amt / summary.totalSelected).toFloat().coerceIn(0f, 1f),
                        transactions = list.sortedByDescending { it.timestampMillis }
                    )
                }
        }
    }

    val safeSelectedCatIdx = if (categoryItems.isEmpty()) 0 else selectedCategoryIdx.coerceIn(0, categoryItems.lastIndex)
    val listState = rememberLazyListState()

    LaunchedEffect(listState.canScrollBackward) {
        onScrolledChange(listState.canScrollBackward)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AppLayoutTokens.ContentHorizontalPadding,
            end = AppLayoutTokens.ContentHorizontalPadding,
            top = AppLayoutTokens.ContentTopPadding,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Top Control Area: Weekly | Monthly | Yearly + clickable BottomSheet Period selector & Expense/Income
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SlidingSegmentedPill(
                    options = ReportPeriodType.entries.map { it.label },
                    selectedIndex = ReportPeriodType.entries.indexOf(periodType),
                    onSelect = { idx ->
                        periodType = ReportPeriodType.entries[idx]
                        periodOffset = 0
                        selectedChartIdx = null
                        selectedCategoryIdx = 0
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 38.dp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showPeriodPickerSheet = true }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = summary.periodLabel,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "选择日期",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    SlidingSegmentedPill(
                        options = listOf("支出", "收入"),
                        selectedIndex = if (isExpense) 0 else 1,
                        onSelect = { idx ->
                            txType = if (idx == 0) TransactionType.EXPENSE else TransactionType.INCOME
                            selectedChartIdx = null
                            selectedCategoryIdx = 0
                        },
                        modifier = Modifier.width(102.dp),
                        height = 34.dp
                    )
                }
            }
        }

        // 2. 2x2 Core Metrics Overview Card
        item {
            CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ReportMetricCell(
                            label = "本期总$typeWord",
                            value = formatGlobalCurrency(summary.totalSelected),
                            valueColor = metricColor,
                            modifier = Modifier.weight(1f)
                        )
                        ReportMetricCell(
                            label = "日均$typeWord",
                            value = formatGlobalCurrency(summary.dailyAverage),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val deltaSign = if (summary.deltaVsPrevious >= 0) "+" else ""
                        val deltaColor = when {
                            summary.deltaVsPrevious == 0.0 -> MaterialTheme.colorScheme.onSurfaceVariant
                            isExpense -> if (summary.deltaVsPrevious > 0) semantic.expenseRed else semantic.incomeGreen
                            else -> if (summary.deltaVsPrevious > 0) semantic.incomeGreen else semantic.expenseRed
                        }
                        ReportMetricCell(
                            label = "比上期$typeWord",
                            value = "$deltaSign${formatGlobalCurrency(summary.deltaVsPrevious, showSymbol = false)}",
                            valueColor = deltaColor,
                            modifier = Modifier.weight(1f)
                        )

                        val netSign = if (summary.netBalance > 0) "+" else ""
                        ReportMetricCell(
                            label = "收支结余",
                            value = "$netSign${formatGlobalCurrency(summary.netBalance, showSymbol = false)}",
                            valueColor = if (summary.netBalance >= 0) semantic.incomeGreen else semantic.expenseRed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Trend Line & Area Chart Card (Blue theme, stops at today/last data, or unified Empty State)
        item {
            if (!hasPeriodData || summary.plottedCount <= 0) {
                EmptyReportCard(
                    title = summary.chartTitle,
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    accentColor = chartBlue
                )
            } else {
                TrendLineChartCard(
                    title = summary.chartTitle,
                    typeWord = typeWord,
                    lineColor = chartBlue,
                    points = summary.trendPoints,
                    plottedCount = summary.plottedCount,
                    selectedIdx = selectedChartIdx,
                    onSelectIdx = { selectedChartIdx = it }
                )
            }
        }

        // 4. Category Breakdown Module (Donut with callouts + ranked progress list, or unified Empty State)
        item {
            if (!hasPeriodData || categoryItems.isEmpty()) {
                EmptyReportCard(
                    title = "${typeWord}分类构成",
                    icon = Icons.Rounded.PieChart,
                    accentColor = chartBlue
                )
            } else {
                CategoryBreakdownCard(
                    title = "${typeWord}分类构成",
                    items = categoryItems,
                    selectedIdx = safeSelectedCatIdx,
                    onSelectIdx = { selectedCategoryIdx = it },
                    onRowClick = { item -> drilldownCategoryName = item.name }
                )
            }
        }
    }

    if (showPeriodPickerSheet) {
        val today = remember { LocalDate.now() }
        val wheelMode: PeriodWheelMode = when (periodType) {
            ReportPeriodType.WEEKLY -> {
                val currentMonday = today.plusWeeks(periodOffset.toLong()).with(DayOfWeek.MONDAY)
                PeriodWheelMode.Week(
                    initialWeekMonday = currentMonday,
                    onConfirmWeekMonday = { selectedMonday ->
                        periodOffset = ChronoUnit.WEEKS.between(today.with(DayOfWeek.MONDAY), selectedMonday).toInt()
                        selectedChartIdx = null
                        selectedCategoryIdx = 0
                        showPeriodPickerSheet = false
                    }
                )
            }
            ReportPeriodType.MONTHLY -> {
                val currentYm = YearMonth.from(today).plusMonths(periodOffset.toLong())
                PeriodWheelMode.YearMonthMode(
                    initialMonth = currentYm,
                    onConfirmMonth = { selectedYm ->
                        periodOffset = ChronoUnit.MONTHS.between(YearMonth.from(today), selectedYm).toInt()
                        selectedChartIdx = null
                        selectedCategoryIdx = 0
                        showPeriodPickerSheet = false
                    }
                )
            }
            ReportPeriodType.YEARLY -> {
                val currentYear = today.year + periodOffset
                PeriodWheelMode.Year(
                    initialYear = currentYear,
                    onConfirmYear = { selectedYear ->
                        periodOffset = selectedYear - today.year
                        selectedChartIdx = null
                        selectedCategoryIdx = 0
                        showPeriodPickerSheet = false
                    }
                )
            }
        }
        PeriodWheelPickerDialog(
            mode = wheelMode,
            onDismiss = { showPeriodPickerSheet = false }
        )
    }

    if (drilldownCategoryName != null) {
        val targetItem = categoryItems.find { it.name == drilldownCategoryName }
        if (targetItem != null) {
            CategoryTransactionsBottomSheet(
                categoryName = targetItem.name,
                typeWord = typeWord,
                totalAmount = targetItem.amount,
                transactions = targetItem.transactions,
                categoriesById = categoriesById,
                categoriesByName = categoriesByName,
                onDismiss = { drilldownCategoryName = null },
                onEditTransaction = { tx ->
                    drilldownCategoryName = null
                    onEditTransaction(tx)
                },
                onDeleteTransaction = { tx ->
                    onRequestDelete(tx)
                }
            )
        }
    }
}

@Composable
private fun EmptyReportCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color
) {
    CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = accentColor)
                Spacer(modifier = Modifier.width(6.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor.copy(alpha = 0.65f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "无数据",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportMetricCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        AdaptiveAmountText(
            text = value,
            fontSize = 18.sp,
            minFontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun TrendLineChartCard(
    title: String,
    typeWord: String,
    lineColor: Color,
    points: List<TrendPoint>,
    plottedCount: Int,
    selectedIdx: Int?,
    onSelectIdx: (Int?) -> Unit
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val safeSelectedIdx = selectedIdx?.takeIf { it in 0 until plottedCount }
    val showDecimals = LocalShowDecimals.current

    val maxRaw = remember(points, plottedCount) {
        points.take(plottedCount).maxOfOrNull { it.amount } ?: 0.0
    }
    val (yMax, yTicks) = remember(maxRaw) { computeNiceAxisTicks(maxRaw, 5) }

    val xAxisTickIndices = remember(points.size) {
        when {
            points.size <= 7 -> points.indices.toList() // Weekly: all 7 days M/D
            points.size == 12 -> listOf(0, 2, 4, 6, 8, 10, 11) // Yearly: 1月,3月,5月,7月,9月,11月,12月
            else -> {
                // Monthly: every ~5 days
                val step = 5
                val list = (0 until points.size step step).toMutableList()
                if (list.lastOrNull() != points.lastIndex) {
                    if (points.lastIndex - list.last() < 3) {
                        list[list.lastIndex] = points.lastIndex
                    } else {
                        list.add(points.lastIndex)
                    }
                }
                list
            }
        }
    }

    CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ShowChart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = lineColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }

                if (safeSelectedIdx != null) {
                    val pt = points[safeSelectedIdx]
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = lineColor.copy(alpha = 0.12f)
                    ) {
                        AdaptiveAmountText(
                            text = "${pt.tooltipPrefix} $typeWord ${FinanceCalculator.formatMoney(pt.amount, showDecimals, showSymbol = false)}",
                            fontSize = 12.sp,
                            minFontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = lineColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Text(
                        text = "点击或滑动查看明细",
                        style = MaterialTheme.typography.labelMedium,
                        color = labelColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                // Left Y-axis column (6 ticks from yMax down to 0)
                Column(
                    modifier = Modifier
                        .width(42.dp)
                        .height(168.dp)
                        .padding(top = 6.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    yTicks.reversed().forEach { tick ->
                        Text(
                            text = formatAxisTick(tick),
                            fontSize = 10.sp,
                            color = labelColor,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }

                // Right Plot Area + X-axis labels
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .pointerInput(points, plottedCount) {
                                detectTapGestures { offset ->
                                    if (plottedCount <= 0) return@detectTapGestures
                                    val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val rawIdx = (ratio * (points.size - 1).coerceAtLeast(1)).roundToInt()
                                    onSelectIdx(rawIdx.coerceIn(0, plottedCount - 1))
                                }
                            }
                            .pointerInput(points, plottedCount) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    if (plottedCount <= 0) return@detectHorizontalDragGestures
                                    val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val rawIdx = (ratio * (points.size - 1).coerceAtLeast(1)).roundToInt()
                                    onSelectIdx(rawIdx.coerceIn(0, plottedCount - 1))
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val topPad = 12.dp.toPx()
                            val bottomPad = 10.dp.toPx()
                            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                            val totalSlots = points.size
                            val stepX = if (totalSlots > 1) size.width / (totalSlots - 1).toFloat() else size.width

                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            // Horizontal gridlines matching Y ticks
                            val tickIntervals = (yTicks.size - 1).coerceAtLeast(1)
                            for (i in 0..tickIntervals) {
                                val y = topPad + chartHeight * (i / tickIntervals.toFloat())
                                drawLine(
                                    color = gridColor.copy(alpha = 0.8f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 0.8.dp.toPx(),
                                    pathEffect = if (i == tickIntervals) null else dashEffect
                                )
                            }

                            // Light vertical reference lines at X-axis ticks
                            xAxisTickIndices.forEach { tickIdx ->
                                val x = if (totalSlots == 1) size.width / 2f else tickIdx * stepX
                                drawLine(
                                    color = gridColor.copy(alpha = 0.45f),
                                    start = Offset(x, topPad),
                                    end = Offset(x, topPad + chartHeight),
                                    strokeWidth = 0.6.dp.toPx()
                                )
                            }

                            // Plot ONLY up to plottedCount (stops at today/last data, no flat 0 line for future)
                            val activePoints = points.take(plottedCount)
                            val coords = activePoints.mapIndexed { idx, pt ->
                                val x = if (totalSlots == 1) size.width / 2f else idx * stepX
                                val normY = (pt.amount / yMax).toFloat().coerceIn(0f, 1f)
                                val y = topPad + chartHeight * (1f - normY)
                                Offset(x, y)
                            }

                            if (coords.isNotEmpty()) {
                                val linePath = Path()
                                val areaPath = Path()
                                linePath.moveTo(coords.first().x, coords.first().y)
                                areaPath.moveTo(coords.first().x, topPad + chartHeight)
                                areaPath.lineTo(coords.first().x, coords.first().y)

                                for (i in 0 until coords.lastIndex) {
                                    val p0 = coords[i]
                                    val p1 = coords[i + 1]
                                    val cx = (p0.x + p1.x) / 2f
                                    linePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                                    areaPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                                }
                                areaPath.lineTo(coords.last().x, topPad + chartHeight)
                                areaPath.close()

                                drawPath(
                                    path = areaPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            lineColor.copy(alpha = 0.25f),
                                            lineColor.copy(alpha = 0.01f)
                                        ),
                                        startY = topPad,
                                        endY = topPad + chartHeight
                                    )
                                )
                                drawPath(
                                    path = linePath,
                                    color = lineColor,
                                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                )

                                // Single point case
                                if (coords.size == 1) {
                                    drawCircle(color = lineColor, radius = 4.dp.toPx(), center = coords.first())
                                }

                                // Highlight selected point
                                if (safeSelectedIdx != null && safeSelectedIdx in coords.indices) {
                                    val sel = coords[safeSelectedIdx]
                                    drawLine(
                                        color = lineColor.copy(alpha = 0.55f),
                                        start = Offset(sel.x, topPad),
                                        end = Offset(sel.x, topPad + chartHeight),
                                        strokeWidth = 1.2.dp.toPx(),
                                        pathEffect = dashEffect
                                    )
                                    drawCircle(
                                        color = lineColor.copy(alpha = 0.22f),
                                        radius = 9.dp.toPx(),
                                        center = sel
                                    )
                                    drawCircle(
                                        color = lineColor,
                                        radius = 4.5.dp.toPx(),
                                        center = sel
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        xAxisTickIndices.forEach { idx ->
                            Text(
                                text = points[idx].axisLabel,
                                fontSize = 10.sp,
                                color = if (safeSelectedIdx == idx) lineColor else labelColor,
                                fontWeight = if (safeSelectedIdx == idx) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun computeNiceAxisTicks(maxRaw: Double, intervals: Int): Pair<Double, List<Double>> {
    if (maxRaw <= 0.0) {
        val ticks = (0..intervals).map { it * 20.0 }
        return 100.0 to ticks
    }
    val roughStep = maxRaw / intervals
    val mag = 10.0.pow(kotlin.math.floor(kotlin.math.log10(roughStep)))
    val residual = roughStep / mag
    val niceMultiplier = when {
        residual <= 1.0 -> 1.0
        residual <= 2.0 -> 2.0
        residual <= 2.5 -> 2.5
        residual <= 5.0 -> 5.0
        else -> 10.0
    }
    val step = niceMultiplier * mag
    val ticks = (0..intervals).map { it * step }
    return (step * intervals) to ticks
}

private fun formatAxisTick(value: Double): String {
    return when {
        value == 0.0 -> "0"
        value >= 10000 -> "${String.format("%.1f", value / 10000).trimEnd('0').trimEnd('.')}w"
        value >= 1000 -> "${String.format("%.1f", value / 1000).trimEnd('0').trimEnd('.')}k"
        value == value.toLong().toDouble() -> value.toLong().toString()
        else -> String.format("%.1f", value)
    }
}

@Composable
private fun CategoryBreakdownCard(
    title: String,
    items: List<CategoryBreakdownItem>,
    selectedIdx: Int,
    onSelectIdx: (Int) -> Unit,
    onRowClick: (CategoryBreakdownItem) -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val labelMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val highlighted = items.getOrNull(selectedIdx)

    CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PieChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Donut Ring with distinct category colors, white gaps, restrained highlight expansion, dynamic callout lines & safe gaps
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp),
                contentAlignment = Alignment.Center
            ) {
                val sectorAngles = remember(items) {
                    var cursor = -90f
                    items.map { item ->
                        val sweep = (item.percentage * 360f).coerceAtLeast(1f)
                        val mid = cursor + sweep / 2f
                        val range = Triple(cursor, sweep, mid)
                        cursor += sweep
                        range
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(items) {
                            detectTapGestures { tap ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dist = hypot(tap.x - cx, tap.y - cy)
                                val baseRadius = (minOf(size.width, size.height) * 0.21f)
                                if (dist in (baseRadius * 0.45f)..(baseRadius * 1.55f)) {
                                    var angle = Math.toDegrees(atan2((tap.y - cy).toDouble(), (tap.x - cx).toDouble())).toFloat()
                                    if (angle < -90f) angle += 360f
                                    val hitIdx = sectorAngles.indexOfFirst { (start, sweep, _) ->
                                        angle >= start && angle <= start + sweep
                                    }
                                    if (hitIdx >= 0) onSelectIdx(hitIdx)
                                }
                            }
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val baseRadius = minOf(size.width, size.height) * 0.21f
                    val normalStroke = 16.dp.toPx()
                    val highlightStroke = 20.dp.toPx()
                    val highlightExpand = 3.5.dp.toPx()
                    val gapDegrees = if (items.size > 1) 2.2f else 0f

                    items.forEachIndexed { idx, item ->
                        val (start, rawSweep, _) = sectorAngles[idx]
                        val isSelected = idx == selectedIdx
                        val strokeW = if (isSelected) highlightStroke else normalStroke
                        val r = if (isSelected) baseRadius + highlightExpand else baseRadius
                        val adjSweep = (rawSweep - gapDegrees).coerceAtLeast(0.8f)

                        drawArc(
                            color = item.color,
                            startAngle = start + gapDegrees / 2f,
                            sweepAngle = adjSweep,
                            useCenter = false,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                    }

                    // Callout leader lines dynamically anchored at (sectorActualOuterEdge + 4dp)
                    val calloutCandidates = items.indices
                        .filter { items[it].percentage >= 0.02f || it < 3 }
                        .take(6)

                    data class CalloutLayout(
                        val idx: Int,
                        val isRight: Boolean,
                        val anchor: Offset,
                        var elbowY: Float,
                        val elbowX: Float,
                        val endX: Float,
                        val textLayout: androidx.compose.ui.text.TextLayoutResult
                    )

                    val maxSectorOuterEdge = baseRadius + highlightExpand + highlightStroke / 2f
                    val railRadius = maxSectorOuterEdge + 15.dp.toPx()
                    val textGap = 6.dp.toPx()
                    val horizTick = 12.dp.toPx()

                    val layouts = calloutCandidates.map { idx ->
                        val item = items[idx]
                        val isSelected = idx == selectedIdx
                        val sectorStroke = if (isSelected) highlightStroke else normalStroke
                        val sectorRadius = if (isSelected) baseRadius + highlightExpand else baseRadius
                        val sectorActualOuterEdge = sectorRadius + sectorStroke / 2f
                        val anchorRadius = sectorActualOuterEdge + 4.dp.toPx()

                        val midDeg = sectorAngles[idx].third
                        val rad = midDeg * (PI / 180.0)
                        val cosA = cos(rad).toFloat()
                        val sinA = sin(rad).toFloat()
                        val isRight = cosA >= 0f

                        val anchor = Offset(cx + cosA * anchorRadius, cy + sinA * anchorRadius)
                        val labelText = "${item.name} ${String.format("%.1f", item.percentage * 100)}%"
                        val measured = textMeasurer.measure(
                            text = labelText,
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) onSurface else labelMuted
                            )
                        )

                        val rawElbowX = cx + cosA * railRadius
                        val elbowY = (cy + sinA * railRadius)
                            .coerceIn(14.dp.toPx(), size.height - 14.dp.toPx())

                        val endX: Float
                        val elbowX: Float
                        if (isRight) {
                            val maxEndX = (size.width - measured.size.width - textGap).coerceAtLeast(cx + maxSectorOuterEdge + 12.dp.toPx())
                            endX = (rawElbowX + horizTick).coerceAtMost(maxEndX)
                            elbowX = rawElbowX.coerceAtMost(endX - 4.dp.toPx())
                        } else {
                            val minEndX = (measured.size.width + textGap).coerceAtMost(cx - maxSectorOuterEdge - 12.dp.toPx())
                            endX = (rawElbowX - horizTick).coerceAtLeast(minEndX)
                            elbowX = rawElbowX.coerceAtLeast(endX + 4.dp.toPx())
                        }
                        CalloutLayout(idx, isRight, anchor, elbowY, elbowX, endX, measured)
                    }

                    // De-overlap vertical positions on left & right halves (downward + upward pass)
                    val minSpacing = 19.dp.toPx()
                    val minY = 12.dp.toPx()
                    val maxY = size.height - 12.dp.toPx()
                    listOf(true, false).forEach { rightSide ->
                        val sideItems = layouts.filter { it.isRight == rightSide }.sortedBy { it.elbowY }
                        for (i in 1 until sideItems.size) {
                            if (sideItems[i].elbowY - sideItems[i - 1].elbowY < minSpacing) {
                                sideItems[i].elbowY = (sideItems[i - 1].elbowY + minSpacing).coerceAtMost(maxY)
                            }
                        }
                        for (i in sideItems.size - 2 downTo 0) {
                            if (sideItems[i + 1].elbowY - sideItems[i].elbowY < minSpacing) {
                                sideItems[i].elbowY = (sideItems[i + 1].elbowY - minSpacing).coerceAtLeast(minY)
                            }
                        }
                    }

                    layouts.forEach { c ->
                        val item = items[c.idx]
                        val linePath = Path().apply {
                            moveTo(c.anchor.x, c.anchor.y)
                            lineTo(c.elbowX, c.elbowY)
                            lineTo(c.endX, c.elbowY)
                        }
                        drawPath(
                            path = linePath,
                            color = item.color.copy(alpha = 0.85f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        // Small anchor dot strictly at the ring-side start, never on text
                        drawCircle(color = item.color, radius = 2.dp.toPx(), center = c.anchor)

                        val textX = if (c.isRight) {
                            (c.endX + textGap).coerceAtMost(size.width - c.textLayout.size.width)
                        } else {
                            (c.endX - textGap - c.textLayout.size.width).coerceAtLeast(0f)
                        }
                        val textY = (c.elbowY - c.textLayout.size.height / 2f)
                            .coerceIn(0f, size.height - c.textLayout.size.height)
                        drawText(textLayoutResult = c.textLayout, topLeft = Offset(textX, textY))
                    }
                }

                // Center selected category amount & name
                if (highlighted != null) {
                    Column(
                        modifier = Modifier.width(74.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AdaptiveAmountText(
                            text = formatGlobalCurrency(highlighted.amount, showSymbol = false),
                            fontSize = 15.sp,
                            minFontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = highlighted.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            // Ranked Category List: [Rank] [Icon] [Name + Count + Slim Exact Progress Bar] [Amount] [>]
            items.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onSelectIdx(idx)
                            onRowClick(item)
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${idx + 1}",
                        modifier = Modifier.width(20.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == selectedIdx) item.color else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    CategoryVectorIcon(
                        iconKey = item.iconKey,
                        colorHex = item.colorHex,
                        containerSize = 30.dp,
                        iconSize = 23.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${item.count}笔",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        // Exact proportion slim bar (no trailing dot!)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (item.percentage > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(item.percentage.coerceIn(0f, 1f))
                                        .clip(CircleShape)
                                        .background(item.color)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    AdaptiveAmountText(
                        text = formatGlobalCurrency(item.amount),
                        fontSize = 14.sp,
                        minFontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "查看明细",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private data class WeekWheelOption(
    val weekNumber: Int,
    val monday: LocalDate,
    val sunday: LocalDate
) {
    val label: String
        get() = "第${weekNumber.toString().padStart(2, '0')}周 ${monday.monthValue}/${monday.dayOfMonth}-${sunday.monthValue}/${sunday.dayOfMonth}"
}

private sealed interface PeriodWheelMode {
    data class Year(
        val initialYear: Int,
        val onConfirmYear: (Int) -> Unit
    ) : PeriodWheelMode

    data class YearMonthMode(
        val initialMonth: YearMonth,
        val onConfirmMonth: (YearMonth) -> Unit
    ) : PeriodWheelMode

    data class Week(
        val initialWeekMonday: LocalDate,
        val onConfirmWeekMonday: (LocalDate) -> Unit
    ) : PeriodWheelMode
}

private fun weeksInYearMonth(ym: YearMonth): List<WeekWheelOption> {
    val firstDay = ym.atDay(1)
    val lastDay = ym.atEndOfMonth()
    val result = mutableListOf<WeekWheelOption>()
    var cursorMon = firstDay.with(DayOfWeek.MONDAY)
    while (!cursorMon.isAfter(lastDay)) {
        val sun = cursorMon.plusDays(6)
        val weekNum = cursorMon.get(WeekFields.ISO.weekOfWeekBasedYear())
        result.add(WeekWheelOption(weekNum, cursorMon, sun))
        cursorMon = cursorMon.plusWeeks(1)
    }
    return result
}

/**
 * Centered floating iOS-style 5-row wheel picker unified across Calendar and Report (Year / Month / Week).
 */
@Composable
private fun PeriodWheelPickerDialog(
    mode: PeriodWheelMode,
    onDismiss: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val minYear = remember(mode, today) {
        when (mode) {
            is PeriodWheelMode.Year -> minOf(2020, today.year - 6, mode.initialYear)
            is PeriodWheelMode.YearMonthMode -> minOf(2020, today.year - 6, mode.initialMonth.year)
            is PeriodWheelMode.Week -> minOf(2020, today.year - 6, mode.initialWeekMonday.year)
        }
    }
    val maxYear = remember(mode, today) {
        when (mode) {
            is PeriodWheelMode.Year -> maxOf(2030, today.year + 4, mode.initialYear)
            is PeriodWheelMode.YearMonthMode -> maxOf(2030, today.year + 4, mode.initialMonth.year)
            is PeriodWheelMode.Week -> maxOf(2030, today.year + 4, mode.initialWeekMonday.year)
        }
    }
    val yearRange = remember(minYear, maxYear) { (minYear..maxYear).toList() }

    // Buffered wheel selection states (only committed to parent when clicking 确定)
    var selectedYearIdx by remember(mode) {
        val targetYear = when (mode) {
            is PeriodWheelMode.Year -> mode.initialYear
            is PeriodWheelMode.YearMonthMode -> mode.initialMonth.year
            is PeriodWheelMode.Week -> mode.initialWeekMonday.year
        }
        mutableIntStateOf(yearRange.indexOf(targetYear).coerceAtLeast(0))
    }
    var selectedMonthIdx by remember(mode) {
        val targetMonth = if (mode is PeriodWheelMode.YearMonthMode) mode.initialMonth.monthValue else 1
        mutableIntStateOf((targetMonth - 1).coerceIn(0, 11))
    }

    val crossYearMonths = remember(minYear, maxYear) {
        buildList {
            for (y in minYear..maxYear) {
                for (m in 1..12) {
                    add(YearMonth.of(y, m))
                }
            }
        }
    }
    val initialWeekYm = remember(mode) {
        if (mode is PeriodWheelMode.Week) YearMonth.from(mode.initialWeekMonday.plusDays(3)) else YearMonth.now()
    }
    var settledWeekYm by remember(mode) { mutableStateOf(initialWeekYm) }
    val initialWeekList = remember(initialWeekYm) { weeksInYearMonth(initialWeekYm) }
    val initialWeekRowIdx = remember(mode, initialWeekList) {
        if (mode is PeriodWheelMode.Week) {
            initialWeekList.indexOfFirst { it.monday == mode.initialWeekMonday }.coerceAtLeast(0)
        } else 0
    }
    var selectedWeekIdx by remember(mode) { mutableIntStateOf(initialWeekRowIdx) }
    var weekMonthUserChanged by remember(mode) { mutableStateOf(false) }

    CenteredWheelPickerDialog(
        title = when (mode) {
            is PeriodWheelMode.Year -> "选择年份"
            is PeriodWheelMode.YearMonthMode -> "选择月份"
            is PeriodWheelMode.Week -> "选择周"
        },
        onDismiss = onDismiss,
        onConfirm = {
            when (mode) {
                is PeriodWheelMode.Year -> {
                    val yr = yearRange.getOrElse(selectedYearIdx) { mode.initialYear }
                    mode.onConfirmYear(yr)
                }
                is PeriodWheelMode.YearMonthMode -> {
                    val yr = yearRange.getOrElse(selectedYearIdx) { mode.initialMonth.year }
                    val mo = (selectedMonthIdx + 1).coerceIn(1, 12)
                    mode.onConfirmMonth(YearMonth.of(yr, mo))
                }
                is PeriodWheelMode.Week -> {
                    val weekOpts = weeksInYearMonth(settledWeekYm)
                    val chosen = weekOpts.getOrNull(selectedWeekIdx.coerceIn(0, weekOpts.lastIndex))
                    if (chosen != null) {
                        mode.onConfirmWeekMonday(chosen.monday)
                    } else {
                        onDismiss()
                    }
                }
            }
        }
    ) {
        when (mode) {
            is PeriodWheelMode.Year -> {
                val yearLabels = remember(yearRange) { yearRange.map { "${it}年" } }
                StringWheelPicker(
                    items = yearLabels,
                    initialIndex = selectedYearIdx,
                    onIndexChanged = { selectedYearIdx = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }

            is PeriodWheelMode.YearMonthMode -> {
                val yearLabels = remember(yearRange) { yearRange.map { "${it}年" } }
                val monthLabels = remember { (1..12).map { "${it}月" } }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    StringWheelPicker(
                        items = yearLabels,
                        initialIndex = selectedYearIdx,
                        onIndexChanged = { selectedYearIdx = it },
                        modifier = Modifier.weight(1f)
                    )
                    StringWheelPicker(
                        items = monthLabels,
                        initialIndex = selectedMonthIdx,
                        onIndexChanged = { selectedMonthIdx = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            is PeriodWheelMode.Week -> {
                val monthLabels = remember(crossYearMonths) {
                    crossYearMonths.map { "${it.year}年${it.monthValue}月" }
                }
                val initYmIdx = remember(crossYearMonths, initialWeekYm) {
                    crossYearMonths.indexOf(initialWeekYm).coerceAtLeast(0)
                }
                val weekOptions = remember(settledWeekYm) { weeksInYearMonth(settledWeekYm) }
                val weekLabels = remember(weekOptions) { weekOptions.map { it.label } }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    StringWheelPicker(
                        items = monthLabels,
                        initialIndex = initYmIdx,
                        onIndexChanged = {},
                        onSettledIndexChanged = { settledIdx ->
                            val nextYm = crossYearMonths.getOrNull(settledIdx) ?: return@StringWheelPicker
                            if (nextYm != settledWeekYm) {
                                weekMonthUserChanged = true
                                settledWeekYm = nextYm
                                selectedWeekIdx = 0
                            }
                        },
                        fontSize = 14.5.sp,
                        modifier = Modifier.weight(0.36f)
                    )

                    StringWheelPicker(
                        items = weekLabels,
                        initialIndex = if (weekMonthUserChanged) 0 else initialWeekRowIdx,
                        resetKey = settledWeekYm,
                        onIndexChanged = { selectedWeekIdx = it },
                        fontSize = 14.5.sp,
                        modifier = Modifier.weight(0.64f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryTransactionsBottomSheet(
    categoryName: String,
    typeWord: String,
    totalAmount: Double,
    transactions: List<TransactionEntity>,
    categoriesById: Map<Long, CategoryEntity>,
    categoriesByName: Map<String, CategoryEntity>,
    onDismiss: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("$categoryName · ${typeWord}明细", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    AdaptiveAmountText(
                        text = "共 ${transactions.size} 笔 · 合计 ${formatGlobalCurrency(totalAmount)}",
                        fontSize = 12.sp,
                        minFontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transactions, key = { "drill_${it.id}" }) { tx ->
                    val resolved = resolveTransactionCategory(tx, categoriesById, categoriesByName)
                    TransactionRowCard(
                        tx = tx,
                        resolvedCategory = resolved,
                        onClick = { onEditTransaction(tx) },
                        onLongClick = { onDeleteTransaction(tx) }
                    )
                }
            }
        }
    }
}
