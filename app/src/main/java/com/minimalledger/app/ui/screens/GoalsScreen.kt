package com.minimalledger.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.minimalledger.app.data.db.SavingsGoalEntity
import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.data.db.TransactionType
import com.minimalledger.app.domain.FinanceCalculator
import com.minimalledger.app.ui.components.AdaptiveAmountText
import com.minimalledger.app.ui.components.AppLayoutTokens
import com.minimalledger.app.ui.components.CategoryIconBadge
import com.minimalledger.app.ui.components.CleanCard
import com.minimalledger.app.ui.components.IconPickerDialog
import com.minimalledger.app.ui.components.LedgerDatePickerDialog
import com.minimalledger.app.ui.components.formatDate
import com.minimalledger.app.ui.components.formatDateTime
import com.minimalledger.app.ui.components.formatGlobalCurrency
import com.minimalledger.app.ui.components.formatSignedGlobalCurrency
import com.minimalledger.app.ui.icons.IconLibrary
import com.minimalledger.app.ui.theme.LocalIsDarkTheme
import com.minimalledger.app.ui.theme.LocalSemanticColors
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

@Composable
fun GoalsScreen(
    goals: List<SavingsGoalEntity>,
    transactions: List<TransactionEntity>,
    totalIncome: Double,
    totalExpense: Double,
    onStoreImage: suspend (Uri) -> String?,
    onSaveGoal: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {}
) {
    val realTotalBalance = totalIncome - totalExpense
    val semantic = LocalSemanticColors.current
    val todayEpochDay = remember { LocalDate.now().toEpochDay() }

    var showEditDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    val linkedTxsByGoal = remember(transactions) {
        transactions
            .filter { it.type == TransactionType.INCOME && it.linkedGoalId != null }
            .groupBy { it.linkedGoalId!! }
    }

    val waterlinesByGoal = remember(goals, linkedTxsByGoal, realTotalBalance) {
        FinanceCalculator.allocateGoalsWaterline(
            goalNominalPairs = goals.map { g -> g.id to (linkedTxsByGoal[g.id]?.sumOf { it.amount } ?: 0.0) },
            targetAmounts = goals.associate { it.id to it.targetAmount },
            realTotalBalance = realTotalBalance
        )
    }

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
        // Pure-white Available Balance Card
        item {
            CleanCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Savings,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "可用余额",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            AdaptiveAmountText(
                                text = formatGlobalCurrency(realTotalBalance),
                                fontSize = 28.sp,
                                minFontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (realTotalBalance >= 0) MaterialTheme.colorScheme.onSurface else semantic.expenseRed
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                editingGoal = null
                                showEditDialog = true
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("新建心愿")
                        }
                    }
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Savings, contentDescription = null, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("还没有攒钱心愿", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "创建一个心愿目标后，记「收入」时即可勾选关联至此目标，并与你的全局真实总结余实时联动。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                val linkedTxs = linkedTxsByGoal[goal.id].orEmpty()
                val waterline = waterlinesByGoal[goal.id] ?: FinanceCalculator.calculateGoalWaterline(
                    nominalSaved = linkedTxs.sumOf { it.amount },
                    realTotalBalance = realTotalBalance,
                    targetAmount = goal.targetAmount
                )
                GoalCard(
                    goal = goal,
                    waterline = waterline,
                    linkedTxs = linkedTxs,
                    todayEpochDay = todayEpochDay,
                    onClick = {
                        editingGoal = goal
                        showEditDialog = true
                    },
                    onDelete = { onDeleteGoal(goal) }
                )
            }
        }
    }

    if (showEditDialog) {
        GoalEditDialog(
            initial = editingGoal,
            onStoreImage = onStoreImage,
            onDismiss = { showEditDialog = false },
            onSave = { goal ->
                onSaveGoal(goal)
                showEditDialog = false
            }
        )
    }
}

private enum class GoalFreezeState {
    NORMAL,
    PARTIAL_FROZEN,
    FULL_FROZEN
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GoalCard(
    goal: SavingsGoalEntity,
    waterline: FinanceCalculator.GoalWaterlineResult,
    linkedTxs: List<TransactionEntity>,
    todayEpochDay: Long,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val isDark = LocalIsDarkTheme.current
    var expandedTxs by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val freezeState = when {
        waterline.nominalSaved > 0.0 && waterline.effectiveSaved <= 0.0 -> GoalFreezeState.FULL_FROZEN
        waterline.nominalSaved > 0.0 && waterline.effectiveSaved < waterline.nominalSaved -> GoalFreezeState.PARTIAL_FROZEN
        else -> GoalFreezeState.NORMAL
    }

    val emeraldGreen = Color(0xFF10B981)
    val iceBlueFill = if (isDark) Color(0xFF60A5FA) else Color(0xFF93C5FD)
    val iceBannerBg = if (isDark) Color(0xFF0C4A6E).copy(alpha = 0.45f) else Color(0xFFE0F2FE)
    val iceBannerFg = if (isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
    val frozenMutedText = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    CleanCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = { confirmDelete = true }
            ),
        cornerRadius = 20.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(54.dp)) {
                    if (!goal.coverImagePath.isNullOrBlank() && File(goal.coverImagePath).exists()) {
                        AsyncImage(
                            model = File(goal.coverImagePath),
                            contentDescription = goal.name,
                            contentScale = ContentScale.Crop,
                            colorFilter = if (freezeState == GoalFreezeState.FULL_FROZEN) {
                                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.15f) })
                            } else null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        CategoryIconBadge(
                            iconKey = goal.iconKey,
                            colorHex = if (freezeState == GoalFreezeState.FULL_FROZEN) 0xFF94A3B8 else goal.colorHex,
                            size = 54.dp,
                            iconSize = 26.dp
                        )
                    }

                    if (freezeState == GoalFreezeState.FULL_FROZEN) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(iceBannerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = "已冻结",
                                tint = iceBannerFg,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val subtitle = buildString {
                        append("目标 ")
                        append(formatGlobalCurrency(goal.targetAmount))
                        goal.targetDateEpochDay?.let {
                            val days = FinanceCalculator.daysRemaining(it, todayEpochDay)
                            append(" · ")
                            append(if (days >= 0) "剩${days}天" else "已过期")
                        }
                    }
                    AdaptiveAmountText(
                        text = subtitle,
                        fontSize = 13.sp,
                        minFontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Top progress labels strictly per 3 states
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (freezeState) {
                    GoalFreezeState.NORMAL -> {
                        AdaptiveAmountText(
                            text = "已攒 ${formatGlobalCurrency(waterline.effectiveSaved)} (${String.format("%.1f", waterline.effectiveProgress * 100)}%)",
                            fontSize = 13.sp,
                            minFontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = emeraldGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    GoalFreezeState.PARTIAL_FROZEN -> {
                        AdaptiveAmountText(
                            text = "当前可用 ${formatGlobalCurrency(waterline.effectiveSaved)} (${String.format("%.1f", waterline.effectiveProgress * 100)}%)",
                            fontSize = 13.sp,
                            minFontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = emeraldGreen,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AdaptiveAmountText(
                            text = "累计存入 ${formatGlobalCurrency(waterline.nominalSaved)}",
                            fontSize = 12.sp,
                            minFontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    GoalFreezeState.FULL_FROZEN -> {
                        AdaptiveAmountText(
                            text = "当前可用 ${formatGlobalCurrency(0.0)} (0.0%)",
                            fontSize = 13.sp,
                            minFontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = frozenMutedText,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AdaptiveAmountText(
                            text = "累计存入 ${formatGlobalCurrency(waterline.nominalSaved)}",
                            fontSize = 12.sp,
                            minFontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Seamless single-segment / dual-segment / ice-frozen progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                val effFrac = waterline.effectiveProgress.coerceIn(0f, 1f)
                val nomFrac = waterline.nominalProgress.coerceIn(0f, 1f)
                val frozenFrac = (nomFrac - effFrac).coerceAtLeast(0f)

                Row(modifier = Modifier.fillMaxSize()) {
                    if (effFrac > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(effFrac)
                                .background(emeraldGreen)
                        )
                    }
                    if (frozenFrac > 0f && freezeState != GoalFreezeState.NORMAL) {
                        val remainingWeight = (1f - effFrac).coerceAtLeast(0.0001f)
                        val relFrozen = (frozenFrac / remainingWeight).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(relFrozen)
                                .background(iceBlueFill)
                        )
                    }
                }
            }

            // Banner per state
            val bannerData: Triple<String, Color, Color>? = when (freezeState) {
                GoalFreezeState.FULL_FROZEN -> {
                    val msg = if (waterline.realTotalBalance <= 0.0) {
                        "余额已透支，心愿进度已冻结 ❄️"
                    } else {
                        "余额不足，心愿进度已冻结 ❄️"
                    }
                    Triple(msg, iceBannerBg, iceBannerFg)
                }
                GoalFreezeState.PARTIAL_FROZEN -> {
                    val frozenAmt = (waterline.nominalSaved - waterline.effectiveSaved).coerceAtLeast(0.0)
                    Triple(
                        "余额不足，有 ${formatGlobalCurrency(frozenAmt)} 进度暂时冻结 ❄️",
                        iceBannerBg,
                        iceBannerFg
                    )
                }
                GoalFreezeState.NORMAL -> when {
                    waterline.effectiveProgress >= 1.0f -> Triple(
                        "恭喜达成目标！快去兑现你的心愿吧 🎉",
                        semantic.incomeGreen.copy(alpha = 0.14f),
                        semantic.incomeGreen
                    )
                    waterline.effectiveProgress >= 0.70f -> Triple(
                        "胜利就在眼前，再攒一把就拿下！🔥",
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.primary
                    )
                    waterline.effectiveProgress >= 0.30f -> Triple(
                        "稳步推进中，离目标越来越近啦 ✨",
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.primary
                    )
                    waterline.effectiveProgress > 0f -> Triple(
                        "迈出攒钱第一步，好习惯从现在开始 🌱",
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f),
                        MaterialTheme.colorScheme.primary
                    )
                    else -> null
                }
            }

            if (bannerData != null || goal.note.isNotBlank() || linkedTxs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (bannerData != null) {
                val (bannerText, bannerBg, bannerFg) = bannerData
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bannerBg
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        AdaptiveAmountText(
                            text = bannerText,
                            fontSize = 12.sp,
                            minFontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            color = bannerFg
                        )
                    }
                }
                if (goal.note.isNotBlank() || linkedTxs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            if (goal.note.isNotBlank()) {
                Text(goal.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (linkedTxs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            if (linkedTxs.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedTxs = !expandedTxs },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "已关联 ${linkedTxs.size} 笔收入",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        if (expandedTxs) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                if (expandedTxs) {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        linkedTxs.forEach { tx ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${tx.categoryNameSnapshot} · ${formatDateTime(tx.timestampMillis)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                AdaptiveAmountText(
                                    text = formatSignedGlobalCurrency(tx.amount, isExpense = false),
                                    fontSize = 12.sp,
                                    minFontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semantic.incomeGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除记录") },
            text = { Text("确定要删除该条记录吗？删除后不可恢复") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        confirmDelete = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun GoalEditDialog(
    initial: SavingsGoalEntity?,
    onStoreImage: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (SavingsGoalEntity) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var targetText by remember { mutableStateOf(initial?.targetAmount?.toString() ?: "") }
    var hasTargetDate by remember { mutableStateOf(initial?.targetDateEpochDay != null) }
    var targetDate by remember { mutableStateOf(initial?.targetDateEpochDay ?: LocalDate.now().plusMonths(6).toEpochDay()) }
    var coverImagePath by remember { mutableStateOf(initial?.coverImagePath) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "savings") }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: IconLibrary.presetColors[5]) }
    var note by remember { mutableStateOf(initial?.note ?: "") }

    var pickingDate by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val stored = onStoreImage(uri)
                if (stored != null) coverImagePath = stored
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新建攒钱心愿" else "编辑攒钱心愿") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Single pure circular avatar container (no outer square box!)
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .clickable { showIconPicker = true },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!coverImagePath.isNullOrBlank() && File(coverImagePath!!).exists()) {
                            AsyncImage(
                                model = File(coverImagePath!!),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            CategoryIconBadge(
                                iconKey = iconKey,
                                colorHex = colorHex,
                                size = 56.dp,
                                iconSize = 26.dp
                            )
                        }
                    }

                    // Two equal-weight independent action capsule buttons
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .clickable {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "上传封面图",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .clickable {
                                    coverImagePath = null
                                    showIconPicker = true
                                },
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "挑选矢量图",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("心愿名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("目标金额 (¥)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("设定目标达成日期", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = hasTargetDate, onCheckedChange = { hasTargetDate = it })
                }

                if (hasTargetDate) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickingDate = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("目标日期", style = MaterialTheme.typography.bodyMedium)
                        Text(formatDate(targetDate), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("心愿宣言/备注（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val targetAmount = targetText.toDoubleOrNull() ?: 0.0
            TextButton(
                enabled = name.trim().isNotEmpty() && targetAmount > 0.0,
                onClick = {
                    onSave(
                        SavingsGoalEntity(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            targetAmount = targetAmount,
                            targetDateEpochDay = if (hasTargetDate) targetDate else null,
                            coverImagePath = coverImagePath,
                            iconKey = iconKey,
                            colorHex = colorHex,
                            createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis(),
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

    if (pickingDate) {
        LedgerDatePickerDialog(
            initialEpochDay = targetDate,
            minEpochDay = LocalDate.now().toEpochDay(),
            onDismiss = { pickingDate = false },
            onConfirm = {
                targetDate = it
                pickingDate = false
            }
        )
    }

    if (showIconPicker) {
        IconPickerDialog(
            selectedIconKey = iconKey,
            selectedColorHex = colorHex,
            onDismiss = { showIconPicker = false },
            onColorChange = { newColor -> colorHex = newColor },
            onSelect = { newIcon, newColor ->
                iconKey = newIcon
                colorHex = newColor
                showIconPicker = false
            }
        )
    }
}
