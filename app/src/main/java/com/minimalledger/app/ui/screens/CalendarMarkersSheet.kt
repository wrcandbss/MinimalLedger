package com.minimalledger.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.minimalledger.app.data.prefs.CalendarDateMarker
import com.minimalledger.app.ui.components.CleanCard
import java.util.UUID

private val MarkerBadgeColors = listOf(
    0xFFD97706L, // 琥珀金
    0xFFE11D48L, // 绯红
    0xFF059669L, // 翠绿
    0xFF0284C7L, // 天蓝
    0xFF4F46E5L, // 靛蓝
    0xFF7C3AEDL, // 紫罗兰
    0xFF0D9488L, // 青碧
    0xFF475569L  // 石墨灰
)

private fun formatMonthlyDayLabel(dayOfMonth: Int): String {
    return if (dayOfMonth == CalendarDateMarker.LAST_DAY_OF_MONTH) {
        "每月最后一天"
    } else {
        "每月 ${dayOfMonth.coerceIn(1, 31)} 号"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarMarkersBottomSheet(
    markers: List<CalendarDateMarker>,
    onSaveMarkers: (List<CalendarDateMarker>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val paydayMarker = remember(markers) {
        markers.firstOrNull { it.isPaydayPreset || it.id == CalendarDateMarker.PAYDAY_PRESET_ID }
            ?: CalendarDateMarker.defaultMarkers().first()
    }
    val customMarkers = remember(markers) {
        markers.filterNot { it.isPaydayPreset || it.id == CalendarDateMarker.PAYDAY_PRESET_ID }
    }

    var pickingPaydayDay by remember { mutableStateOf(false) }
    var editingCustomMarker by remember { mutableStateOf<CalendarDateMarker?>(null) }
    var creatingCustomMarker by remember { mutableStateOf(false) }

    fun updatePayday(transform: (CalendarDateMarker) -> CalendarDateMarker) {
        val updatedPayday = transform(paydayMarker)
        val hasPresetInList = markers.any { it.isPaydayPreset || it.id == CalendarDateMarker.PAYDAY_PRESET_ID }
        val next = if (hasPresetInList) {
            markers.map {
                if (it.isPaydayPreset || it.id == CalendarDateMarker.PAYDAY_PRESET_ID) updatedPayday else it
            }
        } else {
            listOf(updatedPayday) + markers
        }
        onSaveMarkers(next)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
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
                    Text(
                        text = "日历标记设置",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "在统计日历右上角显示每月固定角标",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Built-in preset: Payday ("薪")
            Text(
                text = "常用预设",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
            CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MarkerCirclePreview(
                        label = paydayMarker.label,
                        colorHex = paydayMarker.colorHex
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "发薪日",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { pickingPaydayDay = true },
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatMonthlyDayLabel(paydayMarker.dayOfMonth),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "选择日期",
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    Switch(
                        checked = paydayMarker.enabled,
                        onCheckedChange = { checked ->
                            updatePayday { it.copy(enabled = checked) }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Custom monthly markers header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "自定义标记",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { creatingCustomMarker = true },
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "添加标记",
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "添加",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (customMarkers.isEmpty()) {
                CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    Text(
                        text = "可添加如 房租「租」、还款「还」等每月固定标记",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                    )
                }
            } else {
                CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        itemsIndexed(customMarkers, key = { _, m -> m.id }) { idx, marker ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingCustomMarker = marker }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MarkerCirclePreview(
                                    label = marker.label,
                                    colorHex = marker.colorHex
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "角标「${marker.label}」",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = formatMonthlyDayLabel(marker.dayOfMonth),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = marker.enabled,
                                    onCheckedChange = { checked ->
                                        onSaveMarkers(
                                            markers.map { if (it.id == marker.id) it.copy(enabled = checked) else it }
                                        )
                                    }
                                )
                                IconButton(
                                    onClick = {
                                        onSaveMarkers(markers.filterNot { it.id == marker.id })
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            if (idx < customMarkers.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (pickingPaydayDay) {
        DayOfMonthPickerDialog(
            initialDay = paydayMarker.dayOfMonth,
            onDismiss = { pickingPaydayDay = false },
            onSelectDay = { day ->
                updatePayday { it.copy(dayOfMonth = day, enabled = true) }
                pickingPaydayDay = false
            }
        )
    }

    if (creatingCustomMarker || editingCustomMarker != null) {
        MarkerEditDialog(
            initial = editingCustomMarker,
            onDismiss = {
                creatingCustomMarker = false
                editingCustomMarker = null
            },
            onSave = { saved ->
                val updatedList = if (editingCustomMarker != null) {
                    markers.map { if (it.id == saved.id) saved else it }
                } else {
                    markers + saved
                }
                onSaveMarkers(updatedList)
                creatingCustomMarker = false
                editingCustomMarker = null
            }
        )
    }
}

@Composable
private fun MarkerCirclePreview(
    label: String,
    colorHex: Long
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color(colorHex)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.take(1),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarkerEditDialog(
    initial: CalendarDateMarker?,
    onDismiss: () -> Unit,
    onSave: (CalendarDateMarker) -> Unit
) {
    var labelInput by remember { mutableStateOf(initial?.label ?: "") }
    var selectedDay by remember { mutableIntStateOf(initial?.dayOfMonth ?: 1) }
    var selectedColor by remember { mutableLongStateOf(initial?.colorHex ?: MarkerBadgeColors[0]) }
    var pickingDay by remember { mutableStateOf(false) }

    val cleanLabel = labelInput.trim().take(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新增日历标记" else "编辑日历标记") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MarkerCirclePreview(
                        label = cleanLabel.ifEmpty { "标" },
                        colorHex = selectedColor
                    )
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        label = { Text("单字角标（如 租 / 还）") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .clickable { pickingDay = true }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("每月日期", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = formatMonthlyDayLabel(selectedDay),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "角标颜色",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MarkerBadgeColors.forEach { hex ->
                        val isSelected = hex == selectedColor
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "已选",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = cleanLabel.isNotEmpty(),
                onClick = {
                    onSave(
                        CalendarDateMarker(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            label = cleanLabel,
                            dayOfMonth = selectedDay,
                            colorHex = selectedColor,
                            enabled = initial?.enabled ?: true,
                            isPaydayPreset = false
                        )
                    )
                }
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )

    if (pickingDay) {
        DayOfMonthPickerDialog(
            initialDay = selectedDay,
            onDismiss = { pickingDay = false },
            onSelectDay = { day ->
                selectedDay = day
                pickingDay = false
            }
        )
    }
}

@Composable
private fun DayOfMonthPickerDialog(
    initialDay: Int,
    onDismiss: () -> Unit,
    onSelectDay: (Int) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "选择每月标记日期",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                // 1..31 in 7-column grid (5 rows)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (row in 0 until 5) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (col in 0 until 7) {
                                val day = row * 7 + col + 1
                                if (day <= 31) {
                                    val selected = day == initialDay
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            )
                                            .clickable { onSelectDay(day) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = day.toString(),
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val isLastDay = initialDay == CalendarDateMarker.LAST_DAY_OF_MONTH
                OutlinedButton(
                    onClick = { onSelectDay(CalendarDateMarker.LAST_DAY_OF_MONTH) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(
                        width = if (isLastDay) 1.5.dp else 1.dp,
                        color = if (isLastDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Text(
                        text = "每月最后一天",
                        fontWeight = if (isLastDay) FontWeight.Bold else FontWeight.Medium,
                        color = if (isLastDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("取消")
                }
            }
        }
    }
}
