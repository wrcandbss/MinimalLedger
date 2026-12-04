package com.minimalledger.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalledger.app.data.db.CategoryEntity
import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.data.db.TransactionType
import com.minimalledger.app.ui.components.AdaptiveAmountText
import com.minimalledger.app.ui.components.CleanCard
import com.minimalledger.app.ui.components.LedgerDatePickerDialog
import com.minimalledger.app.ui.components.SecondaryCircleBackButton
import com.minimalledger.app.ui.components.formatDate
import com.minimalledger.app.ui.components.formatGlobalCurrency
import com.minimalledger.app.ui.components.resolveTransactionCategory
import kotlinx.coroutines.delay
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private data class SearchFilterState(
    val type: String? = null,
    val timePreset: String? = null,
    val startEpochDay: Long? = null,
    val endEpochDay: Long? = null,
    val categoryName: String? = null,
    val minAmountText: String = "",
    val maxAmountText: String = ""
) {
    val isActive: Boolean
        get() = type != null ||
            startEpochDay != null ||
            endEpochDay != null ||
            !categoryName.isNullOrBlank() ||
            minAmountText.isNotBlank() ||
            maxAmountText.isNotBlank()
}

@Composable
fun SearchScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    onBack: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var keyword by remember { mutableStateOf("") }
    var filterState by remember { mutableStateOf(SearchFilterState()) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var txPendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val categoriesById = remember(categories) { categories.associateBy { it.id } }
    val categoriesByName = remember(categories) { categories.associateBy { it.name } }

    // Auto-focus search input and pop up soft keyboard on screen entry
    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val minAmt = filterState.minAmountText.toDoubleOrNull()
    val maxAmt = filterState.maxAmountText.toDoubleOrNull()
    val hasActiveQuery = keyword.trim().isNotEmpty() || filterState.isActive

    val results = remember(transactions, categoriesById, categoriesByName, keyword, filterState, hasActiveQuery) {
        if (!hasActiveQuery) {
            emptyList()
        } else {
            val q = keyword.trim()
            transactions.filter { tx ->
                val resolved = resolveTransactionCategory(tx, categoriesById, categoriesByName)
                val txDate = Instant.ofEpochMilli(tx.timestampMillis).atZone(zone).toLocalDate().toEpochDay()
                val matchType = filterState.type == null || tx.type == filterState.type
                val matchCat = filterState.categoryName.isNullOrBlank() ||
                    resolved.name == filterState.categoryName
                val matchMin = minAmt == null || tx.amount >= minAmt
                val matchMax = maxAmt == null || tx.amount <= maxAmt
                val matchStart = filterState.startEpochDay == null || txDate >= filterState.startEpochDay!!
                val matchEnd = filterState.endEpochDay == null || txDate <= filterState.endEpochDay!!

                val matchKeyword = if (q.isEmpty()) {
                    true
                } else {
                    val plainAmount = BigDecimal.valueOf(tx.amount).stripTrailingZeros().toPlainString()
                    val twoDecAmount = String.format("%.2f", tx.amount)
                    tx.note.contains(q, ignoreCase = true) ||
                        resolved.name.contains(q, ignoreCase = true) ||
                        plainAmount.contains(q) ||
                        twoDecAmount.contains(q)
                }

                matchType && matchCat && matchMin && matchMax && matchStart && matchEnd && matchKeyword
            }
        }
    }

    val matchedExpense = results.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val matchedIncome = results.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 3-part Top Bar: [Back Circle] [Capsule Input] [Funnel Circle]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SecondaryCircleBackButton(
                onClick = {
                    keyboardController?.hide()
                    onBack()
                }
            )

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
                shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (keyword.isEmpty()) {
                            Text(
                                text = "搜索金额、分类、备注",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = keyword,
                            onValueChange = { keyword = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }
                    if (keyword.isNotEmpty()) {
                        IconButton(
                            onClick = { keyword = "" },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "清除",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Box {
                Surface(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable {
                            keyboardController?.hide()
                            showFilterSheet = true
                        },
                    shape = CircleShape,
                    color = if (filterState.isActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (filterState.isActive) 1.dp else 0.5.dp,
                        color = if (filterState.isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.FilterAlt,
                            contentDescription = "筛选",
                            tint = if (filterState.isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (filterState.isActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }

        // Content area: blank clean state until keyword or filter is active
        if (hasActiveQuery) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    AdaptiveAmountText(
                        text = "匹配 ${results.size} 条 · 支 ${formatGlobalCurrency(matchedExpense)} · 收 ${formatGlobalCurrency(matchedIncome)}",
                        fontSize = 12.sp,
                        minFontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                if (results.isEmpty()) {
                    item {
                        CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                            Text(
                                text = "没有找到符合条件的账单",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(results, key = { "search_${it.id}" }) { tx ->
                        val resolved = resolveTransactionCategory(tx, categoriesById, categoriesByName)
                        TransactionRowCard(
                            tx = tx,
                            resolvedCategory = resolved,
                            onClick = { onEditTransaction(tx) },
                            onLongClick = { txPendingDelete = tx }
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        SearchFilterBottomSheet(
            initialState = filterState,
            categories = categories,
            transactions = transactions,
            onDismiss = { showFilterSheet = false },
            onApply = { applied ->
                filterState = applied
                showFilterSheet = false
            }
        )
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SearchFilterBottomSheet(
    initialState: SearchFilterState,
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity>,
    onDismiss: () -> Unit,
    onApply: (SearchFilterState) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initialState) { mutableStateOf(initialState) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    var showCategorySelector by remember { mutableStateOf(false) }

    val availableCategoryNames = remember(categories, transactions, draft.type) {
        val fromTable = categories
            .filter { draft.type == null || it.type == draft.type || it.type == TransactionType.BOTH }
            .map { it.name }
        val fromHistory = transactions
            .filter { draft.type == null || it.type == draft.type }
            .map { it.categoryNameSnapshot }
        (fromTable + fromHistory).distinct()
    }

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
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "筛选",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("收支类型", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchFilterCapsule(
                    label = "支出",
                    selected = draft.type == TransactionType.EXPENSE,
                    onClick = {
                        draft = draft.copy(
                            type = if (draft.type == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                SearchFilterCapsule(
                    label = "收入",
                    selected = draft.type == TransactionType.INCOME,
                    onClick = {
                        draft = draft.copy(
                            type = if (draft.type == TransactionType.INCOME) null else TransactionType.INCOME
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("时间", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val today = LocalDate.now()
                val presets = listOf(
                    "THIS_YEAR" to "今年",
                    "LAST_YEAR" to "去年",
                    "THIS_MONTH" to "本月",
                    "LAST_MONTH" to "上月"
                )
                presets.forEach { (key, label) ->
                    val isSelected = draft.timePreset == key
                    SearchFilterCapsule(
                        label = label,
                        selected = isSelected,
                        onClick = {
                            if (isSelected) {
                                draft = draft.copy(timePreset = null, startEpochDay = null, endEpochDay = null)
                            } else {
                                val (s, e) = when (key) {
                                    "THIS_YEAR" -> LocalDate.of(today.year, 1, 1) to LocalDate.of(today.year, 12, 31)
                                    "LAST_YEAR" -> LocalDate.of(today.year - 1, 1, 1) to LocalDate.of(today.year - 1, 12, 31)
                                    "THIS_MONTH" -> {
                                        val ym = YearMonth.from(today)
                                        ym.atDay(1) to ym.atEndOfMonth()
                                    }
                                    else -> {
                                        val ym = YearMonth.from(today).minusMonths(1)
                                        ym.atDay(1) to ym.atEndOfMonth()
                                    }
                                }
                                draft = draft.copy(
                                    timePreset = key,
                                    startEpochDay = s.toEpochDay(),
                                    endEpochDay = e.toEpochDay()
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SearchFilterCapsule(
                    label = draft.startEpochDay?.let { formatDate(it) } ?: "开始日期",
                    selected = draft.startEpochDay != null && draft.timePreset == null,
                    onClick = { pickingStart = true },
                    modifier = Modifier.weight(1f)
                )
                Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
                SearchFilterCapsule(
                    label = draft.endEpochDay?.let { formatDate(it) } ?: "结束日期",
                    selected = draft.endEpochDay != null && draft.timePreset == null,
                    onClick = { pickingEnd = true },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .clickable { showCategorySelector = !showCategorySelector }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("分类", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = draft.categoryName ?: "去选择分类",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (draft.categoryName != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (draft.categoryName != null) FontWeight.SemiBold else FontWeight.Normal
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (showCategorySelector) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 150.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = draft.categoryName == null,
                            onClick = { draft = draft.copy(categoryName = null) },
                            label = { Text("全部分类") }
                        )
                        availableCategoryNames.forEach { catName ->
                            FilterChip(
                                selected = draft.categoryName == catName,
                                onClick = {
                                    draft = draft.copy(
                                        categoryName = if (draft.categoryName == catName) null else catName
                                    )
                                },
                                label = { Text(catName) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("金额", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft.minAmountText,
                    onValueChange = { draft = draft.copy(minAmountText = it) },
                    placeholder = { Text("最低金额", maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = draft.maxAmountText,
                    onValueChange = { draft = draft.copy(maxAmountText = it) },
                    placeholder = { Text("最高金额", maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { draft = SearchFilterState() },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text("重置", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { onApply(draft) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text("确认", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (pickingStart) {
        LedgerDatePickerDialog(
            initialEpochDay = draft.startEpochDay ?: LocalDate.now().minusMonths(1).toEpochDay(),
            onDismiss = { pickingStart = false },
            onConfirm = { day ->
                draft = draft.copy(timePreset = null, startEpochDay = day)
                pickingStart = false
            }
        )
    }

    if (pickingEnd) {
        LedgerDatePickerDialog(
            initialEpochDay = draft.endEpochDay ?: LocalDate.now().toEpochDay(),
            onDismiss = { pickingEnd = false },
            onConfirm = { day ->
                draft = draft.copy(timePreset = null, endEpochDay = day)
                pickingEnd = false
            }
        )
    }
}

@Composable
private fun SearchFilterCapsule(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(99.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
