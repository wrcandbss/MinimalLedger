package com.minimalledger.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalledger.app.data.db.CategoryEntity
import com.minimalledger.app.data.db.RecurringBillEntity
import com.minimalledger.app.data.db.SavingsGoalEntity
import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.data.db.TransactionType
import com.minimalledger.app.data.prefs.ThemeStyle
import com.minimalledger.app.ui.components.AdaptiveAmountText
import com.minimalledger.app.ui.components.AppLayoutTokens
import com.minimalledger.app.ui.components.CategoryVectorIcon
import com.minimalledger.app.ui.components.CleanCard
import com.minimalledger.app.ui.components.ResolvedCategoryDisplay
import com.minimalledger.app.ui.components.buildHeroStyledAmount
import com.minimalledger.app.ui.components.formatGlobalCurrency
import com.minimalledger.app.ui.components.formatSignedGlobalCurrency
import com.minimalledger.app.ui.components.formatTimeOnly
import com.minimalledger.app.ui.components.resolveTransactionCategory
import com.minimalledger.app.ui.icons.IconLibrary
import com.minimalledger.app.ui.theme.AppThemePalettes
import com.minimalledger.app.ui.theme.LocalIsDarkTheme
import com.minimalledger.app.ui.theme.LocalSemanticColors
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    themeStyle: ThemeStyle,
    hideAmounts: Boolean,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    recurringBills: List<RecurringBillEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    onToggleHideAmounts: () -> Unit,
    onOpenQuickEntry: (TransactionEntity?) -> Unit,
    onConfirmPendingBill: (Long) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val heroSkin = remember(themeStyle, isDark) { AppThemePalettes.heroSkin(themeStyle, isDark) }

    val zone = ZoneId.systemDefault()
    val currentMonth = YearMonth.now()
    val today = LocalDate.now()

    val goalMap = remember(savingsGoals) { savingsGoals.associateBy { it.id } }
    val categoriesById = remember(categories) { categories.associateBy { it.id } }
    val categoriesByName = remember(categories) { categories.associateBy { it.name } }

    val (todayExpense, monthIncome, monthExpense) = remember(transactions, currentMonth, today) {
        var tExp = 0.0
        var mInc = 0.0
        var mExp = 0.0
        for (tx in transactions) {
            val date = Instant.ofEpochMilli(tx.timestampMillis).atZone(zone).toLocalDate()
            if (date == today && tx.type == TransactionType.EXPENSE) {
                tExp += tx.amount
            }
            if (YearMonth.from(date) == currentMonth) {
                if (tx.type == TransactionType.INCOME) mInc += tx.amount else mExp += tx.amount
            }
        }
        Triple(tExp, mInc, mExp)
    }

    val pendingBills = remember(recurringBills) {
        recurringBills.filter { it.isActive && it.pendingConfirm }
    }

    val dailyGroups = remember(transactions) {
        transactions
            .groupBy { tx -> Instant.ofEpochMilli(tx.timestampMillis).atZone(zone).toLocalDate() }
            .entries
            .toList()
    }

    var txPendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }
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
        // Multi-layered Frosted Hero Card: 135° Gradient + Radial Glow + Subtle Watermark + Inner Highlight + Tinted Shadow
        item {
            val cardShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 14.dp,
                        shape = cardShape,
                        ambientColor = heroSkin.shadowColor.copy(alpha = 0.36f),
                        spotColor = heroSkin.shadowColor.copy(alpha = 0.42f)
                    )
                    .clip(cardShape)
                    .border(1.dp, heroSkin.innerBorderColor, cardShape)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    // Layer 1: 135° diagonal gradient
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = heroSkin.gradient,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        )
                    )

                    // Layer 2: Soft top-right radial glow
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(heroSkin.radialHighlight, Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.14f),
                            radius = size.width * 0.78f
                        )
                    )

                    // Layer 3: Subtle minimalist diagonal wave line-art watermark (4.3% alpha)
                    val waveStroke = Stroke(width = 1.1.dp.toPx())
                    val wave1 = Path().apply {
                        moveTo(-size.width * 0.08f, size.height * 0.82f)
                        cubicTo(
                            size.width * 0.25f, size.height * 0.52f,
                            size.width * 0.58f, size.height * 0.96f,
                            size.width * 1.06f, size.height * 0.28f
                        )
                    }
                    val wave2 = Path().apply {
                        moveTo(-size.width * 0.04f, size.height * 1.02f)
                        cubicTo(
                            size.width * 0.32f, size.height * 0.68f,
                            size.width * 0.66f, size.height * 1.08f,
                            size.width * 1.08f, size.height * 0.48f
                        )
                    }
                    drawPath(path = wave1, color = heroSkin.watermarkColor, style = waveStroke)
                    drawPath(path = wave2, color = heroSkin.watermarkColor, style = waveStroke)
                    drawCircle(
                        color = heroSkin.watermarkColor,
                        radius = size.height * 0.46f,
                        center = Offset(size.width * 0.92f, size.height * 0.12f),
                        style = waveStroke
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "今日支出",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = heroSkin.secondaryText
                        )
                        Icon(
                            imageVector = if (hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (hideAmounts) "显示金额" else "隐藏金额",
                            tint = heroSkin.secondaryText,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onToggleHideAmounts
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    AdaptiveAmountText(
                        text = buildHeroStyledAmount(
                            amount = todayExpense,
                            hidden = hideAmounts,
                            symbolColor = heroSkin.symbolText,
                            numberColor = heroSkin.primaryText,
                            symbolSize = 22.sp
                        ),
                        fontSize = 34.sp,
                        minFontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = heroSkin.primaryText
                    )

                    // Generous natural whitespace instead of a divider line
                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "本月支出",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = heroSkin.secondaryText
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = heroSkin.secondaryText.copy(alpha = 0.85f),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            AdaptiveAmountText(
                                text = buildHeroStyledAmount(
                                    amount = monthExpense,
                                    hidden = hideAmounts,
                                    symbolColor = heroSkin.symbolText,
                                    numberColor = heroSkin.primaryText,
                                    symbolSize = 13.sp
                                ),
                                fontSize = 18.sp,
                                minFontSize = 11.sp,
                                color = heroSkin.primaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "本月收入",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = heroSkin.secondaryText
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = heroSkin.secondaryText.copy(alpha = 0.85f),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            AdaptiveAmountText(
                                text = buildHeroStyledAmount(
                                    amount = monthIncome,
                                    hidden = hideAmounts,
                                    symbolColor = heroSkin.symbolText,
                                    numberColor = heroSkin.primaryText,
                                    symbolSize = 13.sp
                                ),
                                fontSize = 18.sp,
                                minFontSize = 11.sp,
                                color = heroSkin.primaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (pendingBills.isNotEmpty()) {
            items(pendingBills, key = { "pending_${it.id}" }) { bill ->
                CleanCard(cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("周期账单待确认：${bill.title}", style = MaterialTheme.typography.titleMedium)
                            AdaptiveAmountText(
                                text = "${bill.categoryName} · ${formatGlobalCurrency(bill.amount)}",
                                fontSize = 12.sp,
                                minFontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onConfirmPendingBill(bill.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("入账")
                        }
                    }
                }
            }
        }

        if (dailyGroups.isEmpty()) {
            item {
                CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("还没有任何账单记录", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "点击右下角「+」按钮，即可弹出极速算式键盘开始记账。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(dailyGroups, key = { "day_${it.key}" }) { (date, dayTxs) ->
                val dayExpense = dayTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                val dayIncome = dayTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
                val dateLabel = when (date) {
                    today -> "${date.format(DateTimeFormatter.ofPattern("MM月dd日"))} 今天"
                    today.minusDays(1) -> "${date.format(DateTimeFormatter.ofPattern("MM月dd日"))} 昨天"
                    else -> if (date.year == today.year) {
                        date.format(DateTimeFormatter.ofPattern("MM月dd日 E"))
                    } else {
                        date.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日"))
                    }
                }

                CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (dayExpense > 0) {
                                    AdaptiveAmountText(
                                        text = "支 ${formatGlobalCurrency(dayExpense, false)}",
                                        fontSize = 12.sp,
                                        minFontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (dayIncome > 0) {
                                    AdaptiveAmountText(
                                        text = "收 ${formatGlobalCurrency(dayIncome, false)}",
                                        fontSize = 12.sp,
                                        minFontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        dayTxs.forEachIndexed { idx, tx ->
                            val resolved = resolveTransactionCategory(tx, categoriesById, categoriesByName)
                            TransactionRowContent(
                                tx = tx,
                                resolvedCategory = resolved,
                                linkedGoalName = tx.linkedGoalId?.let { goalMap[it]?.name },
                                onClick = { onOpenQuickEntry(tx) },
                                onLongClick = { txPendingDelete = tx }
                            )
                            if (idx < dayTxs.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 62.dp, end = 16.dp),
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionRowContent(
    tx: TransactionEntity,
    resolvedCategory: ResolvedCategoryDisplay = ResolvedCategoryDisplay(
        name = tx.categoryNameSnapshot,
        iconKey = tx.categoryIconSnapshot,
        colorHex = tx.categoryColorSnapshot
    ),
    linkedGoalName: String? = null,
    useSoftBadgeIcon: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val semantic = LocalSemanticColors.current
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (useSoftBadgeIcon) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.36f else 0.52f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IconLibrary.iconFor(resolvedCategory.iconKey),
                    contentDescription = resolvedCategory.name,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
        } else {
            CategoryVectorIcon(
                iconKey = resolvedCategory.iconKey,
                colorHex = resolvedCategory.colorHex,
                containerSize = 34.dp,
                iconSize = 26.dp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = resolvedCategory.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!linkedGoalName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Savings,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = linkedGoalName,
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            val subtitle = buildString {
                append(formatTimeOnly(tx.timestampMillis))
                if (tx.note.isNotBlank()) {
                    append(" · ")
                    append(tx.note)
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        AdaptiveAmountText(
            text = formatSignedGlobalCurrency(
                amount = tx.amount,
                isExpense = tx.type == TransactionType.EXPENSE
            ),
            fontSize = 16.sp,
            minFontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (tx.type == TransactionType.EXPENSE) semantic.expenseRed else semantic.incomeGreen
        )
    }
}

@Composable
fun TransactionRowCard(
    tx: TransactionEntity,
    resolvedCategory: ResolvedCategoryDisplay = ResolvedCategoryDisplay(
        name = tx.categoryNameSnapshot,
        iconKey = tx.categoryIconSnapshot,
        colorHex = tx.categoryColorSnapshot
    ),
    linkedGoalName: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
        TransactionRowContent(
            tx = tx,
            resolvedCategory = resolvedCategory,
            linkedGoalName = linkedGoalName,
            onClick = onClick,
            onLongClick = onLongClick
        )
    }
}
