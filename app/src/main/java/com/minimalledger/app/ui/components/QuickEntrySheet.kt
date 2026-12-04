package com.minimalledger.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import com.minimalledger.app.data.db.CategoryEntity
import com.minimalledger.app.data.db.SavingsGoalEntity
import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.data.db.TransactionType
import com.minimalledger.app.domain.FinanceCalculator
import com.minimalledger.app.ui.icons.IconLibrary
import com.minimalledger.app.ui.screens.CategoryEditDialog
import com.minimalledger.app.ui.screens.CategoryManagerContent
import com.minimalledger.app.ui.theme.LocalSemanticColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class QuickEntryBottomMode {
    KEYPAD,
    DATE,
    TIME
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickEntryPanel(
    categories: List<CategoryEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    initialTransaction: TransactionEntity? = null,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit = {},
    onReorderCategories: (List<CategoryEntity>) -> Unit = {},
    onClearPresets: (() -> Unit)? = null,
    onRestorePresets: (() -> Unit)? = null,
    onSave: (TransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val zone = ZoneId.systemDefault()

    var txType by remember {
        mutableStateOf(initialTransaction?.type ?: TransactionType.EXPENSE)
    }
    var expression by remember {
        mutableStateOf(
            if (initialTransaction != null) formatCompactCurrency(initialTransaction.amount).replace(",", "")
            else ""
        )
    }
    var note by remember { mutableStateOf(initialTransaction?.note ?: "") }
    var linkedGoalId by remember { mutableStateOf(initialTransaction?.linkedGoalId) }

    val initialDateTime = remember(initialTransaction) {
        if (initialTransaction != null) {
            Instant.ofEpochMilli(initialTransaction.timestampMillis).atZone(zone).toLocalDateTime()
        } else {
            LocalDateTime.now()
        }
    }
    var selectedDate by remember { mutableStateOf(initialDateTime.toLocalDate()) }
    var selectedTime by remember { mutableStateOf(initialDateTime.toLocalTime()) }

    var bottomMode by remember { mutableStateOf(QuickEntryBottomMode.KEYPAD) }
    var showInlineCategoryManager by remember { mutableStateOf(false) }
    var showGoalPicker by remember { mutableStateOf(false) }
    var longPressedCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val filteredCategories = remember(categories, txType) {
        categories.filter { it.type == txType || it.type == TransactionType.BOTH }
    }

    var selectedCategoryId by remember(initialTransaction) {
        mutableStateOf(
            initialTransaction?.categoryId
                ?: filteredCategories.firstOrNull()?.id
        )
    }

    val selectedCategory = remember(selectedCategoryId, filteredCategories, categories) {
        filteredCategories.find { it.id == selectedCategoryId }
            ?: filteredCategories.firstOrNull()
    }

    LaunchedEffect(txType, filteredCategories) {
        if (selectedCategory == null || (selectedCategory.type != txType && selectedCategory.type != TransactionType.BOTH)) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id
        }
        if (txType == TransactionType.EXPENSE) {
            linkedGoalId = null
        }
    }

    val evaluatedAmount = remember(expression) {
        FinanceCalculator.evaluateAmountExpression(expression)
    }
    val hasOperator = remember(expression) {
        expression.drop(1).any { it == '+' || it == '-' }
    }
    val selectedGoal = remember(savingsGoals, linkedGoalId) {
        savingsGoals.find { it.id == linkedGoalId }
    }
    val activeModeColor = if (txType == TransactionType.EXPENSE) semantic.expenseRed else semantic.incomeGreen
    val density = LocalDensity.current
    var mainViewHeightPx by remember { mutableIntStateOf(0) }
    val lockedManagerHeight = if (mainViewHeightPx > 0) {
        with(density) { mainViewHeightPx.toDp() }
    } else {
        520.dp
    }

    AnimatedContent(
        targetState = showInlineCategoryManager,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        transitionSpec = {
            fadeIn(tween(180, easing = FastOutSlowInEasing))
                .togetherWith(fadeOut(tween(130, easing = FastOutSlowInEasing)))
        },
        label = "quickEntrySheetContainer"
    ) { isManagingCategories ->
        if (isManagingCategories) {
            CategoryManagerContent(
                categories = categories,
                initialType = txType,
                onBack = { showInlineCategoryManager = false },
                onSaveCategory = onSaveCategory,
                onDeleteCategory = onDeleteCategory,
                onReorderCategories = onReorderCategories,
                onClearPresets = onClearPresets,
                onRestorePresets = onRestorePresets,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(lockedManagerHeight)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { sz ->
                        if (sz.height > 0) mainViewHeightPx = sz.height
                    }
            ) {
                // 1. Top row: Expense/Income toggle + relaxed Date & Time capsules (no '×' close icon)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SlidingSegmentedPill(
                        options = listOf("支出", "收入"),
                        selectedIndex = if (txType == TransactionType.EXPENSE) 0 else 1,
                        onSelect = { idx ->
                            txType = if (idx == 0) TransactionType.EXPENSE else TransactionType.INCOME
                        },
                        modifier = Modifier.width(128.dp),
                        height = 36.dp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isDateActive = bottomMode == QuickEntryBottomMode.DATE
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable {
                                    bottomMode = if (isDateActive) QuickEntryBottomMode.KEYPAD else QuickEntryBottomMode.DATE
                                },
                            shape = RoundedCornerShape(99.dp),
                            color = if (isDateActive) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            border = if (isDateActive) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = if (isDateActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = selectedDate.format(DateTimeFormatter.ofPattern("MM-dd")),
                                    style = MaterialTheme.typography.labelMedium.merge(TextStyle(fontFeatureSettings = "tnum")),
                                    fontWeight = if (isDateActive) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isDateActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        val isTimeActive = bottomMode == QuickEntryBottomMode.TIME
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable {
                                    bottomMode = if (isTimeActive) QuickEntryBottomMode.KEYPAD else QuickEntryBottomMode.TIME
                                },
                            shape = RoundedCornerShape(99.dp),
                            color = if (isTimeActive) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            border = if (isTimeActive) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = if (isTimeActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = selectedTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                                    style = MaterialTheme.typography.labelMedium.merge(TextStyle(fontFeatureSettings = "tnum")),
                                    fontWeight = if (isTimeActive) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isTimeActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 2. Fixed-height Amount display card (clicking switches back to numeric keypad)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { bottomMode = QuickEntryBottomMode.KEYPAD },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            AdaptiveAmountText(
                                text = if (expression.isEmpty()) formatGlobalCurrency(0.0) else "¥$expression",
                                fontSize = 28.sp,
                                minFontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = activeModeColor
                            )
                            if (hasOperator && evaluatedAmount != null) {
                                AdaptiveAmountText(
                                    text = "= ${formatGlobalCurrency(evaluatedAmount)}",
                                    fontSize = 12.sp,
                                    minFontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (selectedCategory != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = IconLibrary.iconFor(selectedCategory.iconKey),
                                    contentDescription = selectedCategory.name,
                                    tint = activeModeColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = selectedCategory.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 3. Dynamic-height flat minimalist Category Grid (1 row if <=5 items, max 2 rows + scroll)
                val rowCount = ((filteredCategories.size + 1) + 4) / 5
                val gridHeight by animateDpAsState(
                    targetValue = if (rowCount <= 1) 64.dp else 130.dp,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    label = "categoryGridHeight"
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(gridHeight),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredCategories, key = { it.id }) { cat ->
                        val isSelected = selectedCategory?.id == cat.id
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 1f,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "catIconScale"
                        )
                        val iconTint = if (isSelected) {
                            activeModeColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        }
                        val labelColor = if (isSelected) {
                            activeModeColor
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        }

                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { selectedCategoryId = cat.id },
                                    onLongClick = { longPressedCategory = cat }
                                )
                                .padding(vertical = 5.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(30.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = IconLibrary.iconFor(cat.iconKey),
                                    contentDescription = cat.name,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(25.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Manage Categories button at the end of the grid (semantic Tune icon, no circle background)
                    item(key = "cat_manage_entry") {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    bottomMode = QuickEntryBottomMode.KEYPAD
                                    showInlineCategoryManager = true
                                }
                                .padding(vertical = 5.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(30.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "管理分类",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "管理",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 4. Note + (Income-only) Savings Goal Capsule Row
                val noteInteractionSource = remember { MutableInteractionSource() }
                LaunchedEffect(noteInteractionSource) {
                    noteInteractionSource.interactions.collect { interaction ->
                        if (interaction is PressInteraction.Press) {
                            bottomMode = QuickEntryBottomMode.KEYPAD
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (note.isEmpty()) {
                                    Text(
                                        text = "备注...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                BasicTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    singleLine = true,
                                    interactionSource = noteInteractionSource,
                                    textStyle = TextStyle(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused) {
                                                bottomMode = QuickEntryBottomMode.KEYPAD
                                            }
                                        }
                                )
                            }
                        }
                    }

                    if (txType == TransactionType.INCOME && savingsGoals.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { showGoalPicker = true },
                            shape = RoundedCornerShape(99.dp),
                            color = if (selectedGoal != null) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            border = if (selectedGoal != null) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            } else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Savings,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (selectedGoal != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = selectedGoal?.name ?: "关联攒钱",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selectedGoal != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 5. Fixed 210dp bottom interactive area: Arithmetic Keypad OR Inline Date / Time Panels
                AnimatedContent(
                    targetState = bottomMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    transitionSpec = {
                        fadeIn(tween(150, easing = FastOutSlowInEasing))
                            .togetherWith(fadeOut(tween(110, easing = FastOutSlowInEasing)))
                    },
                    label = "quickEntryBottomPanel"
                ) { mode ->
                    when (mode) {
                        QuickEntryBottomMode.KEYPAD -> {
                            ArithmeticKeypad(
                                hasOperator = hasOperator,
                                canSubmit = (evaluatedAmount ?: 0.0) > 0.0,
                                onAppend = { token ->
                                    expression = appendKeypadToken(expression, token)
                                },
                                onBackspace = {
                                    if (expression.isNotEmpty()) {
                                        expression = expression.dropLast(1)
                                    }
                                },
                                onClear = { expression = "" },
                                onEvaluateOrSubmit = {
                                    if (hasOperator) {
                                        val res = FinanceCalculator.evaluateAmountExpression(expression)
                                        if (res != null) {
                                            expression = formatCompactCurrency(res).replace(",", "")
                                        }
                                    } else {
                                        val finalAmount = FinanceCalculator.evaluateAmountExpression(expression)
                                        if (finalAmount != null && finalAmount > 0.0) {
                                            val dtMillis = LocalDateTime.of(selectedDate, selectedTime)
                                                .atZone(zone)
                                                .toInstant()
                                                .toEpochMilli()
                                            val cat = selectedCategory
                                            onSave(
                                                TransactionEntity(
                                                    id = initialTransaction?.id ?: 0L,
                                                    type = txType,
                                                    amount = finalAmount,
                                                    categoryId = cat?.id,
                                                    categoryNameSnapshot = cat?.name ?: "未分类",
                                                    categoryIconSnapshot = cat?.iconKey ?: "more_horiz",
                                                    categoryColorSnapshot = cat?.colorHex ?: 0xFF64748B,
                                                    timestampMillis = dtMillis,
                                                    note = note.trim(),
                                                    linkedGoalId = if (txType == TransactionType.INCOME) linkedGoalId else null,
                                                    recurringBillId = initialTransaction?.recurringBillId
                                                )
                                            )
                                        }
                                    }
                                }
                            )
                        }

                        QuickEntryBottomMode.DATE -> {
                            InlineDatePickerPanel(
                                selectedDate = selectedDate,
                                onSelectDate = { picked ->
                                    selectedDate = picked
                                    bottomMode = QuickEntryBottomMode.KEYPAD
                                }
                            )
                        }

                        QuickEntryBottomMode.TIME -> {
                            InlineTimePickerPanel(
                                initialTime = selectedTime,
                                onCancel = { bottomMode = QuickEntryBottomMode.KEYPAD },
                                onConfirm = { h, m ->
                                    selectedTime = LocalTime.of(h, m)
                                    bottomMode = QuickEntryBottomMode.KEYPAD
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGoalPicker) {
        AlertDialog(
            onDismissRequest = { showGoalPicker = false },
            title = { Text("关联攒钱心愿") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    linkedGoalId = null
                                    showGoalPicker = false
                                },
                            color = if (linkedGoalId == null) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "不关联心愿",
                                modifier = Modifier.padding(14.dp),
                                fontWeight = if (linkedGoalId == null) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                    items(savingsGoals, key = { it.id }) { goal ->
                        val isSelected = linkedGoalId == goal.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    linkedGoalId = goal.id
                                    showGoalPicker = false
                                },
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(
                                    iconKey = goal.iconKey,
                                    colorHex = goal.colorHex,
                                    size = 32.dp,
                                    iconSize = 16.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = goal.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGoalPicker = false }) { Text("关闭") }
            }
        )
    }

    if (longPressedCategory != null) {
        CategoryEditDialog(
            initial = longPressedCategory,
            defaultType = txType,
            onDismiss = { longPressedCategory = null },
            onSave = { updated ->
                onSaveCategory(updated)
                selectedCategoryId = updated.id
                longPressedCategory = null
            }
        )
    }
}

@Composable
private fun InlineDatePickerPanel(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    var displayMonth by remember(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }

    val firstOfMonth = displayMonth.atDay(1)
    val leadingEmptyDays = firstOfMonth.dayOfWeek.value - 1
    val gridStartDate = firstOfMonth.minusDays(leadingEmptyDays.toLong())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 2.dp)
    ) {
        // Clean centered < YYYY年MM月 > month switcher (no Today/Yesterday/DayBeforeYesterday pills)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            IconButton(
                onClick = { displayMonth = displayMonth.minusMonths(1) },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "上月",
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "${displayMonth.year}年${displayMonth.monthValue.toString().padStart(2, '0')}月",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(12.dp))
            IconButton(
                onClick = { displayMonth = displayMonth.plusMonths(1) },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "下月",
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Weekday strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { w ->
                Text(
                    text = w,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Compact 6x7 calendar grid sized cleanly for 210dp bottom area
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (week in 0 until 6) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (dow in 0 until 7) {
                        val cellDate = gridStartDate.plusDays((week * 7 + dow).toLong())
                        val isCurrentMonth = YearMonth.from(cellDate) == displayMonth
                        val isSelected = cellDate == selectedDate
                        val isToday = cellDate == today

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday && isCurrentMonth -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { onSelectDate(cellDate) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cellDate.dayOfMonth.toString(),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected || (isToday && isCurrentMonth)) FontWeight.Bold else FontWeight.Normal,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        !isCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
                                        isToday -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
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
}

@Composable
private fun InlineTimePickerPanel(
    initialTime: LocalTime,
    onCancel: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var selectedHour by remember(initialTime) { mutableIntStateOf(initialTime.hour) }
    var selectedMinute by remember(initialTime) { mutableIntStateOf(initialTime.minute) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Compact 3-row dual wheel picker (no duplicate large time header)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        RoundedCornerShape(12.dp)
                    )
            )

            Row(
                modifier = Modifier.fillMaxWidth(0.76f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                WheelNumberPicker(
                    count = 24,
                    initialValue = selectedHour,
                    suffix = "时",
                    onValueChange = { selectedHour = it },
                    modifier = Modifier.weight(1f),
                    containerHeight = 152.dp,
                    itemHeight = 42.dp
                )
                Text(
                    text = ":",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                WheelNumberPicker(
                    count = 60,
                    initialValue = selectedMinute,
                    suffix = "分",
                    onValueChange = { selectedMinute = it },
                    modifier = Modifier.weight(1f),
                    containerHeight = 152.dp,
                    itemHeight = 42.dp
                )
            }

            val surfaceColor = MaterialTheme.colorScheme.surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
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
                    .height(34.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(surfaceColor.copy(alpha = 0f), surfaceColor)
                        )
                    )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(99.dp)
            ) {
                Text("取消")
            }
            Button(
                onClick = { onConfirm(selectedHour, selectedMinute) },
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(99.dp)
            ) {
                Text("完成")
            }
        }
    }
}

private fun appendKeypadToken(current: String, token: String): String {
    if (token == "+" || token == "-") {
        if (current.isEmpty()) return ""
        val last = current.last()
        if (last == '+' || last == '-' || last == '.') {
            return current.dropLast(1) + token
        }
        return current + token
    }
    if (token == ".") {
        val lastSegment = current.split('+', '-').lastOrNull() ?: ""
        if (lastSegment.contains('.')) return current
        return if (lastSegment.isEmpty()) "${current}0." else "$current."
    }
    val lastSegment = current.split('+', '-').lastOrNull() ?: ""
    val dotIdx = lastSegment.indexOf('.')
    if (dotIdx >= 0 && lastSegment.length - dotIdx > 2) {
        return current
    }
    return current + token
}

@Composable
private fun ArithmeticKeypad(
    hasOperator: Boolean,
    canSubmit: Boolean,
    onAppend: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEvaluateOrSubmit: () -> Unit
) {
    val rows = listOf(
        listOf("7", "8", "9", "+"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "⌫"),
        listOf("C", "0", ".", if (hasOperator) "=" else "完成")
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { key ->
                    val isAction = key == "=" || key == "完成"
                    val isOperator = key == "+" || key == "-"
                    val bgColor = when {
                        isAction -> MaterialTheme.colorScheme.primary
                        isOperator -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    }
                    val contentColor = when {
                        isAction -> MaterialTheme.colorScheme.onPrimary
                        isOperator -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Button(
                        onClick = {
                            when (key) {
                                "⌫" -> onBackspace()
                                "C" -> onClear()
                                "=", "完成" -> onEvaluateOrSubmit()
                                else -> onAppend(key)
                            }
                        },
                        enabled = if (key == "完成") canSubmit else true,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = bgColor,
                            contentColor = contentColor
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        if (key == "⌫") {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "退格", modifier = Modifier.size(20.dp))
                        } else if (key == "完成") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("完成", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        } else {
                            Text(
                                text = key,
                                fontSize = if (isOperator || key == "=") 20.sp else 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
