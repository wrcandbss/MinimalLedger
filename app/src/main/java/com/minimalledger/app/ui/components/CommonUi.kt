package com.minimalledger.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.minimalledger.app.data.db.CategoryEntity
import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.domain.FinanceCalculator
import com.minimalledger.app.ui.icons.IconLibrary
import com.minimalledger.app.ui.theme.LocalIsDarkTheme
import com.minimalledger.app.ui.theme.LocalShowDecimals
import java.text.DecimalFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlinx.coroutines.launch

private val compactMoneyFormat = DecimalFormat("#,##0.##")

fun formatCurrency(
    amount: Double,
    showSymbol: Boolean = true,
    showDecimals: Boolean = true
): String {
    return FinanceCalculator.formatMoney(
        amount = amount,
        showDecimals = showDecimals,
        showSymbol = showSymbol
    )
}

@Composable
fun formatGlobalCurrency(
    amount: Double,
    showSymbol: Boolean = true
): String {
    val showDecimals = LocalShowDecimals.current
    return FinanceCalculator.formatMoney(
        amount = amount,
        showDecimals = showDecimals,
        showSymbol = showSymbol
    )
}

@Composable
fun formatSignedGlobalCurrency(
    amount: Double,
    isExpense: Boolean
): String {
    val sign = if (isExpense) "-" else "+"
    return "$sign${formatGlobalCurrency(abs(amount), showSymbol = false)}"
}

fun formatCompactCurrency(amount: Double): String {
    return compactMoneyFormat.format(amount)
}

object AppLayoutTokens {
    val HeaderHeight = 56.dp
    val HeaderHorizontalPadding = 16.dp
    val HeaderActionHeight = 34.dp
    val ContentHorizontalPadding = 16.dp
    val ContentTopPadding = 12.dp
}

/**
 * Unified top header shared by all main bottom-navigation tabs so safe-area insets,
 * header height, title position, and right-side capsule action alignment stay identical.
 * When content scrolls underneath, a subtle hairline boundary fades in without shifting layout.
 */
@Composable
fun AppTabHeader(
    title: String,
    isScrolled: Boolean = false,
    trailingAction: @Composable (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "headerDividerAlpha"
    )
    val elevation by animateDpAsState(
        targetValue = if (isScrolled) 2.dp else 0.dp,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "headerElevation"
    )
    val dividerColor = if (isDark) MaterialTheme.colorScheme.outlineVariant else Color(0xFFEAECEF)

    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        shadowElevation = elevation
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(AppLayoutTokens.HeaderHeight)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AppLayoutTokens.HeaderHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false
                )
                Box(
                    modifier = Modifier.height(AppLayoutTokens.HeaderActionHeight),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    trailingAction?.invoke()
                }
            }
            if (dividerAlpha > 0.01f) {
                HorizontalDivider(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .alpha(dividerAlpha),
                    thickness = 0.6.dp,
                    color = dividerColor
                )
            }
        }
    }
}

/**
 * Shared top-right action capsule button (used by Home Search & Goals Settings).
 */
@Composable
fun HeaderActionCapsule(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(AppLayoutTokens.HeaderActionHeight)
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Shared circular '<' back button for secondary pages (Search, Settings).
 */
@Composable
fun SecondaryCircleBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "返回",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Smooth sliding segmented pill selector with animated thumb offset (180-200ms ease-out).
 */
@Composable
fun SlidingSegmentedPill(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    horizontalPadding: Dp = 14.dp
) {
    if (options.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val trackPadding = 3.dp

    Surface(
        modifier = modifier.height(height),
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(trackPadding)
        ) {
            val segmentWidth = maxWidth / options.size
            val thumbOffset by animateDpAsState(
                targetValue = segmentWidth * safeIndex,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "pillThumbOffset"
            )

            // Sliding white/elevated capsule thumb
            Surface(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(segmentWidth)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {}

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { idx, label ->
                    val isSelected = idx == safeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                        label = "pillTextColor"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = horizontalPadding.coerceAtMost(8.dp))
                        )
                    }
                }
            }
        }
    }
}

/**
 * Unified pure-white (light) / clean dark-gray (dark) card with hairline border and zero tonal tint.
 */
@Composable
fun CleanCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content
    )
}

/**
 * Single-line, non-wrapping monetary text with tabular numerals ('tnum') that automatically
 * scales down font size when space is tight so numbers never wrap or overflow.
 */
@Composable
fun AdaptiveAmountText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = 16.sp,
    minFontSize: TextUnit = 6.sp,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    style: TextStyle = LocalTextStyle.current
) {
    var currentFontSize by remember(text, fontSize) { mutableStateOf(fontSize) }
    var readyToDraw by remember(text, fontSize) { mutableStateOf(false) }

    Text(
        text = text,
        modifier = modifier.drawWithContent {
            if (readyToDraw) drawContent()
        },
        color = color,
        fontSize = currentFontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        style = style.merge(TextStyle(fontFeatureSettings = "tnum")),
        maxLines = 1,
        softWrap = false,
        onTextLayout = { result ->
            if (result.didOverflowWidth && currentFontSize > minFontSize) {
                val nextSize = (currentFontSize.value * 0.88f).coerceAtLeast(minFontSize.value).sp
                if (nextSize != currentFontSize) {
                    currentFontSize = nextSize
                } else {
                    readyToDraw = true
                }
            } else {
                readyToDraw = true
            }
        }
    )
}

@Composable
fun AdaptiveAmountText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = 16.sp,
    minFontSize: TextUnit = 6.sp,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    style: TextStyle = LocalTextStyle.current
) {
    var currentFontSize by remember(text, fontSize) { mutableStateOf(fontSize) }
    var readyToDraw by remember(text, fontSize) { mutableStateOf(false) }

    Text(
        text = text,
        modifier = modifier.drawWithContent {
            if (readyToDraw) drawContent()
        },
        color = color,
        fontSize = currentFontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        style = style.merge(TextStyle(fontFeatureSettings = "tnum")),
        maxLines = 1,
        softWrap = false,
        onTextLayout = { result ->
            if (result.didOverflowWidth && currentFontSize > minFontSize) {
                val nextSize = (currentFontSize.value * 0.88f).coerceAtLeast(minFontSize.value).sp
                if (nextSize != currentFontSize) {
                    currentFontSize = nextSize
                } else {
                    readyToDraw = true
                }
            } else {
                readyToDraw = true
            }
        }
    )
}

/**
 * Formats an amount into an AnnotatedString where the '¥' currency symbol is
 * slightly smaller (~72%) and 85% opaque, keeping the numeric figure as the hero.
 */
@Composable
fun buildHeroStyledAmount(
    amount: Double,
    hidden: Boolean,
    symbolColor: Color,
    numberColor: Color,
    symbolSize: TextUnit
): AnnotatedString {
    if (hidden) {
        return buildAnnotatedString {
            withStyle(SpanStyle(color = numberColor)) {
                append("****")
            }
        }
    }
    val formattedNumber = formatGlobalCurrency(amount, showSymbol = false)
    val isNegative = formattedNumber.startsWith("-")
    val cleanNumber = if (isNegative) formattedNumber.drop(1) else formattedNumber
    return buildAnnotatedString {
        if (isNegative) {
            withStyle(SpanStyle(color = numberColor)) {
                append("-")
            }
        }
        withStyle(SpanStyle(color = symbolColor, fontSize = symbolSize, fontWeight = FontWeight.Medium)) {
            append("¥")
        }
        withStyle(SpanStyle(color = numberColor)) {
            append(cleanNumber)
        }
    }
}

fun formatDateTime(millis: Long): String {
    val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
    return dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
}

fun formatTimeOnly(millis: Long): String {
    val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
    return dt.format(DateTimeFormatter.ofPattern("HH:mm"))
}

fun formatDate(epochDay: Long): String {
    return LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
}

data class ResolvedCategoryDisplay(
    val name: String,
    val iconKey: String,
    val colorHex: Long
)

fun resolveTransactionCategory(
    tx: TransactionEntity,
    categoriesById: Map<Long, CategoryEntity>,
    categoriesByName: Map<String, CategoryEntity>
): ResolvedCategoryDisplay {
    val live = tx.categoryId?.let { categoriesById[it] } ?: categoriesByName[tx.categoryNameSnapshot]
    return if (live != null) {
        ResolvedCategoryDisplay(
            name = live.name,
            iconKey = live.iconKey,
            colorHex = live.colorHex
        )
    } else {
        ResolvedCategoryDisplay(
            name = tx.categoryNameSnapshot,
            iconKey = tx.categoryIconSnapshot,
            colorHex = tx.categoryColorSnapshot
        )
    }
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    colorHex: Long,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    val tint = Color(colorHex)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = IconLibrary.iconFor(iconKey),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Borderless flat vector category icon with no circular background, used across
 * Home list, Quick Entry, and Category Manager for consistent minimalist visuals.
 */
@Composable
fun CategoryVectorIcon(
    iconKey: String,
    colorHex: Long,
    containerSize: Dp = 32.dp,
    iconSize: Dp = 25.dp
) {
    Box(
        modifier = Modifier.size(containerSize),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = IconLibrary.iconFor(iconKey),
            contentDescription = null,
            tint = Color(colorHex),
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Shared centered floating iOS-style 5-row wheel picker dialog frame (`88%` width, `22.dp` corners).
 */
@Composable
fun CenteredWheelPickerDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    wheelRowHeight: Dp = 40.dp,
    wheelAreaHeight: Dp = 200.dp,
    content: @Composable () -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.88f),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "取消",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )

                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    Text(
                        text = "确定",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onConfirm)
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(wheelAreaHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(wheelRowHeight)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                else Color(0xFFF2F4F7)
                            )
                    )

                    content()

                    val surfaceColor = MaterialTheme.colorScheme.surface
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(surfaceColor, surfaceColor.copy(alpha = 0f))
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(surfaceColor.copy(alpha = 0f), surfaceColor)
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * Shared snap-fling string wheel column used across centered period and date pickers.
 */
@Composable
fun StringWheelPicker(
    items: List<String>,
    initialIndex: Int,
    onIndexChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    resetKey: Any? = Unit,
    onSettledIndexChanged: ((Int) -> Unit)? = null,
    fontSize: TextUnit = 16.sp,
    itemHeight: Dp = 40.dp,
    containerHeight: Dp = 200.dp
) {
    if (items.isEmpty()) return
    val safeInitial = initialIndex.coerceIn(0, items.lastIndex)
    val verticalPadding = ((containerHeight - itemHeight) / 2).coerceAtLeast(0.dp)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeInitial)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()
    val currentOnIndexChanged by rememberUpdatedState(onIndexChanged)
    val currentOnSettledIndexChanged by rememberUpdatedState(onSettledIndexChanged)

    LaunchedEffect(resetKey) {
        val target = initialIndex.coerceIn(0, items.lastIndex)
        if (listState.firstVisibleItemIndex != target || listState.firstVisibleItemScrollOffset != 0) {
            listState.scrollToItem(target)
        }
    }

    val centerIndex by remember(items) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            val best = layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - viewportCenter)
            }?.index ?: safeInitial
            best.coerceIn(0, items.lastIndex)
        }
    }

    LaunchedEffect(centerIndex) {
        currentOnIndexChanged(centerIndex)
    }

    if (onSettledIndexChanged != null) {
        LaunchedEffect(listState.isScrollInProgress, centerIndex) {
            if (!listState.isScrollInProgress) {
                currentOnSettledIndexChanged?.invoke(centerIndex)
            }
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        modifier = modifier.height(containerHeight),
        contentPadding = PaddingValues(vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(items.size) { index ->
            val distance = abs(index - centerIndex)
            val isSelected = distance == 0
            val itemAlpha = when (distance) {
                0 -> 1f
                1 -> 0.58f
                else -> 0.28f
            }
            val itemFontSize = when (distance) {
                0 -> fontSize
                1 -> (fontSize.value - 1.5f).coerceAtLeast(11f).sp
                else -> (fontSize.value - 2.5f).coerceAtLeast(10f).sp
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        scope.launch {
                            listState.animateScrollToItem(index)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = items[index],
                    fontSize = itemFontSize,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alpha(itemAlpha)
                )
            }
        }
    }
}

/**
 * Centered floating 3-column (年 | 月 | 日) iOS-style wheel date picker dialog with dynamic
 * month-day/leap-year adaptation and optional min/max bounds.
 */
@Composable
fun LedgerDatePickerDialog(
    initialEpochDay: Long,
    minEpochDay: Long? = null,
    maxEpochDay: Long? = null,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val today = remember { LocalDate.now() }
    val minDate = remember(minEpochDay) { minEpochDay?.let { LocalDate.ofEpochDay(it) } }
    val maxDate = remember(maxEpochDay) { maxEpochDay?.let { LocalDate.ofEpochDay(it) } }

    fun clampDate(date: LocalDate): LocalDate {
        var result = date
        if (minDate != null && result.isBefore(minDate)) result = minDate
        if (maxDate != null && result.isAfter(maxDate)) result = maxDate
        return result
    }

    val initialClamped = remember(initialEpochDay, minDate, maxDate) {
        clampDate(LocalDate.ofEpochDay(initialEpochDay))
    }

    val years = remember(minDate, maxDate, initialClamped, today) {
        val start = minDate?.year ?: minOf(today.year - 50, initialClamped.year, maxDate?.year ?: today.year)
        val end = maxDate?.year ?: maxOf(today.year + 30, initialClamped.year, start)
        (start..end.coerceAtLeast(start)).toList()
    }

    var selectedYear by remember(initialClamped) { mutableIntStateOf(initialClamped.year) }
    var selectedMonth by remember(initialClamped) { mutableIntStateOf(initialClamped.monthValue) }
    var selectedDay by remember(initialClamped) { mutableIntStateOf(initialClamped.dayOfMonth) }

    val effectiveYear = selectedYear.coerceIn(years.first(), years.last())

    val months = remember(effectiveYear, minDate, maxDate) {
        val minM = if (minDate != null && effectiveYear == minDate.year) minDate.monthValue else 1
        val maxM = if (maxDate != null && effectiveYear == maxDate.year) maxDate.monthValue else 12
        (minM..maxM.coerceAtLeast(minM)).toList()
    }
    val effectiveMonth = selectedMonth.coerceIn(months.first(), months.last())

    val days = remember(effectiveYear, effectiveMonth, minDate, maxDate) {
        val monthLength = YearMonth.of(effectiveYear, effectiveMonth).lengthOfMonth()
        val minD = if (minDate != null && effectiveYear == minDate.year && effectiveMonth == minDate.monthValue) {
            minDate.dayOfMonth
        } else {
            1
        }
        val maxD = if (maxDate != null && effectiveYear == maxDate.year && effectiveMonth == maxDate.monthValue) {
            minOf(monthLength, maxDate.dayOfMonth)
        } else {
            monthLength
        }
        (minD..maxD.coerceAtLeast(minD)).toList()
    }
    val effectiveDay = selectedDay.coerceIn(days.first(), days.last())

    LaunchedEffect(effectiveYear) { selectedYear = effectiveYear }
    LaunchedEffect(effectiveMonth) { selectedMonth = effectiveMonth }
    LaunchedEffect(effectiveDay) { selectedDay = effectiveDay }

    val yearLabels = remember(years) { years.map { "${it}年" } }
    val monthLabels = remember(months) { months.map { "${it}月" } }
    val dayLabels = remember(days) { days.map { "${it}日" } }

    CenteredWheelPickerDialog(
        title = "选择日期",
        onDismiss = onDismiss,
        onConfirm = {
            onConfirm(LocalDate.of(effectiveYear, effectiveMonth, effectiveDay).toEpochDay())
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            StringWheelPicker(
                items = yearLabels,
                initialIndex = years.indexOf(effectiveYear).coerceAtLeast(0),
                onIndexChanged = { idx ->
                    years.getOrNull(idx)?.let { selectedYear = it }
                },
                fontSize = 15.5.sp,
                modifier = Modifier.weight(1.1f)
            )
            StringWheelPicker(
                items = monthLabels,
                initialIndex = months.indexOf(effectiveMonth).coerceAtLeast(0),
                resetKey = months,
                onIndexChanged = { idx ->
                    months.getOrNull(idx)?.let { selectedMonth = it }
                },
                fontSize = 15.5.sp,
                modifier = Modifier.weight(0.95f)
            )
            StringWheelPicker(
                items = dayLabels,
                initialIndex = days.indexOf(effectiveDay).coerceAtLeast(0),
                resetKey = days,
                onIndexChanged = { idx ->
                    days.getOrNull(idx)?.let { selectedDay = it }
                },
                fontSize = 15.5.sp,
                modifier = Modifier.weight(0.95f)
            )
        }
    }
}

/**
 * Custom compact rounded two-column WheelPicker time dialog (replaces system TimePickerDialog).
 */
@Composable
fun LedgerTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var selectedMinute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "选择时间",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${selectedHour.toString().padStart(2, '0')}:${selectedMinute.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.titleLarge.merge(TextStyle(fontFeatureSettings = "tnum")),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Two-column vertical WheelPicker with center highlight band & top/bottom fade
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Center highlight pill behind selected row
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                RoundedCornerShape(14.dp)
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(0.8f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        WheelNumberPicker(
                            count = 24,
                            initialValue = selectedHour,
                            suffix = "时",
                            onValueChange = { selectedHour = it },
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = ":",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        WheelNumberPicker(
                            count = 60,
                            initialValue = selectedMinute,
                            suffix = "分",
                            onValueChange = { selectedMinute = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Top & Bottom soft fade overlays
                    val surfaceColor = MaterialTheme.colorScheme.surface
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(surfaceColor, surfaceColor.copy(alpha = 0f))
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(surfaceColor.copy(alpha = 0f), surfaceColor)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text("取消")
                    }
                    Button(
                        onClick = { onConfirm(selectedHour, selectedMinute) },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text("确定")
                    }
                }
            }
        }
    }
}

@Composable
fun WheelNumberPicker(
    count: Int,
    initialValue: Int,
    suffix: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerHeight: Dp = 180.dp,
    itemHeight: Dp = 44.dp
) {
    val verticalPadding = ((containerHeight - itemHeight) / 2).coerceAtLeast(0.dp)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialValue.coerceIn(0, count - 1))
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - viewportCenter)
            }?.index ?: initialValue
        }
    }

    LaunchedEffect(centerIndex) {
        if (centerIndex in 0 until count) {
            onValueChange(centerIndex)
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        modifier = modifier.height(containerHeight),
        contentPadding = PaddingValues(vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(count) { index ->
            val isSelected = index == centerIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index.toString().padStart(2, '0')}$suffix",
                    fontSize = if (isSelected) 20.sp else 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.alpha(if (isSelected) 1f else 0.55f)
                )
            }
        }
    }
}
