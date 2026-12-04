package com.minimalledger.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.minimalledger.app.data.db.CategoryEntity
import com.minimalledger.app.data.db.RecurringBillEntity
import com.minimalledger.app.data.db.RecurringFrequency
import com.minimalledger.app.data.db.TransactionType
import com.minimalledger.app.ui.components.AdaptiveAmountText
import com.minimalledger.app.ui.components.CategoryVectorIcon
import com.minimalledger.app.ui.components.LedgerDatePickerDialog
import com.minimalledger.app.ui.components.formatDate
import com.minimalledger.app.ui.components.formatGlobalCurrency
import com.minimalledger.app.ui.components.formatSignedGlobalCurrency
import java.time.LocalDate

@Composable
fun RecurringBillsDialog(
    bills: List<RecurringBillEntity>,
    categories: List<CategoryEntity>,
    onSaveBill: (RecurringBillEntity) -> Unit,
    onDeleteBill: (RecurringBillEntity) -> Unit,
    onConfirmPending: (Long) -> Unit,
    onSkipPending: (RecurringBillEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<RecurringBillEntity?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EventRepeat, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("周期性账单", style = MaterialTheme.typography.titleLarge)
                    }
                    Row {
                        Button(
                            onClick = {
                                editingBill = null
                                showEditDialog = true
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("添加")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (bills.isEmpty()) {
                        item {
                            Text(
                                text = "暂无周期账单。可设置房租、会员订阅、工资等，支持到期自动入账或发送通知确认。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(bills, key = { it.id }) { bill ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (bill.pendingConfirm) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                modifier = Modifier.clickable {
                                    editingBill = bill
                                    showEditDialog = true
                                }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryVectorIcon(
                                            iconKey = bill.categoryIcon,
                                            colorHex = bill.categoryColor,
                                            containerSize = 32.dp,
                                            iconSize = 25.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(bill.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "${frequencyDescription(bill)} · ${if (bill.autoPost) "自动入账" else "通知确认"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "下次执行：${formatDate(bill.nextTriggerEpochDay)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            AdaptiveAmountText(
                                                text = formatSignedGlobalCurrency(
                                                    amount = bill.amount,
                                                    isExpense = bill.type == TransactionType.EXPENSE
                                                ),
                                                fontSize = 15.sp,
                                                minFontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Switch(
                                                    checked = bill.isActive,
                                                    onCheckedChange = { active ->
                                                        onSaveBill(bill.copy(isActive = active))
                                                    }
                                                )
                                                IconButton(onClick = { onDeleteBill(bill) }) {
                                                    Icon(
                                                        Icons.Rounded.Delete,
                                                        contentDescription = "删除",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (bill.pendingConfirm) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(onClick = { onSkipPending(bill) }) {
                                                Text("跳过本期")
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Button(onClick = { onConfirmPending(bill.id) }) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("确认入账")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        RecurringBillEditDialog(
            initial = editingBill,
            categories = categories,
            onDismiss = { showEditDialog = false },
            onSave = { bill ->
                onSaveBill(bill)
                showEditDialog = false
            }
        )
    }
}

private fun frequencyDescription(bill: RecurringBillEntity): String {
    return when (bill.frequency) {
        RecurringFrequency.DAILY -> "每天"
        RecurringFrequency.WEEKLY -> {
            val weekNames = listOf("一", "二", "三", "四", "五", "六", "日")
            val dayLabel = weekNames.getOrElse(bill.dayOfWeek - 1) { "一" }
            "每周$dayLabel"
        }
        RecurringFrequency.MONTHLY -> "每月 ${bill.dayOfMonth} 号"
        RecurringFrequency.YEARLY -> "每年 ${bill.monthOfYear}月${bill.dayOfMonth}日"
        else -> "每月"
    }
}

@Composable
private fun RecurringBillEditDialog(
    initial: RecurringBillEntity?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (RecurringBillEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: TransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var frequency by remember { mutableStateOf(initial?.frequency ?: RecurringFrequency.MONTHLY) }
    var autoPost by remember { mutableStateOf(initial?.autoPost ?: true) }
    var nextDateEpochDay by remember { mutableStateOf(initial?.nextTriggerEpochDay ?: LocalDate.now().toEpochDay()) }
    var dayOfWeek by remember { mutableIntStateOf(initial?.dayOfWeek ?: LocalDate.now().dayOfWeek.value) }
    var dayOfMonth by remember { mutableIntStateOf(initial?.dayOfMonth ?: LocalDate.now().dayOfMonth) }
    var monthOfYear by remember { mutableIntStateOf(initial?.monthOfYear ?: LocalDate.now().monthValue) }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val matchingCategories = remember(categories, type) {
        categories.filter { it.type == type || it.type == TransactionType.BOTH }
    }
    var selectedCategory by remember(initial, matchingCategories) {
        mutableStateOf(
            categories.find { it.id == initial?.categoryId } ?: matchingCategories.firstOrNull()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新建周期账单" else "编辑周期账单") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = type == TransactionType.EXPENSE,
                        onClick = { type = TransactionType.EXPENSE },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("支出") }
                    SegmentedButton(
                        selected = type == TransactionType.INCOME,
                        onClick = { type = TransactionType.INCOME },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("收入") }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("账单名称（如：房租、会员、工资）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("金额 (¥)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Category chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    matchingCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory?.id == cat.id,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.name) }
                        )
                    }
                }

                // Frequency selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        RecurringFrequency.MONTHLY to "每月",
                        RecurringFrequency.WEEKLY to "每周",
                        RecurringFrequency.YEARLY to "每年",
                        RecurringFrequency.DAILY to "每天"
                    ).forEach { (freq, label) ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(label) }
                        )
                    }
                }

                // Trigger start/next date picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("开始/下次执行日期", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = formatDate(nextDateEpochDay),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("到期自动入账", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (autoPost) "到期后自动记入流水" else "到期发通知，手动确认入账",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = autoPost, onCheckedChange = { autoPost = it })
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amount = amountText.toDoubleOrNull() ?: 0.0
            TextButton(
                enabled = title.trim().isNotEmpty() && amount > 0.0,
                onClick = {
                    val d = LocalDate.ofEpochDay(nextDateEpochDay)
                    dayOfWeek = d.dayOfWeek.value
                    dayOfMonth = d.dayOfMonth
                    monthOfYear = d.monthValue
                    val cat = selectedCategory
                    onSave(
                        RecurringBillEntity(
                            id = initial?.id ?: 0L,
                            title = title.trim(),
                            type = type,
                            amount = amount,
                            categoryId = cat?.id,
                            categoryName = cat?.name ?: "周期账单",
                            categoryIcon = cat?.iconKey ?: "event_repeat",
                            categoryColor = cat?.colorHex ?: 0xFF6366F1,
                            frequency = frequency,
                            dayOfWeek = dayOfWeek,
                            dayOfMonth = dayOfMonth,
                            monthOfYear = monthOfYear,
                            autoPost = autoPost,
                            nextTriggerEpochDay = nextDateEpochDay,
                            pendingConfirm = initial?.pendingConfirm ?: false,
                            isActive = initial?.isActive ?: true,
                            note = note.trim()
                        )
                    )
                }
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )

    if (showDatePicker) {
        LedgerDatePickerDialog(
            initialEpochDay = nextDateEpochDay,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                nextDateEpochDay = it
                showDatePicker = false
            }
        )
    }
}
