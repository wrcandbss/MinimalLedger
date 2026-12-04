package com.minimalledger.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.minimalledger.app.data.db.AssetSubItemEntity
import com.minimalledger.app.data.db.FixedAssetEntity
import com.minimalledger.app.data.db.FixedAssetWithSubItems
import com.minimalledger.app.data.prefs.AssetSortMode
import com.minimalledger.app.domain.FinanceCalculator
import com.minimalledger.app.ui.components.AdaptiveAmountText
import com.minimalledger.app.ui.components.AppLayoutTokens
import com.minimalledger.app.ui.components.CleanCard
import com.minimalledger.app.ui.components.LedgerDatePickerDialog
import com.minimalledger.app.ui.components.formatDate
import com.minimalledger.app.ui.components.formatGlobalCurrency
import com.minimalledger.app.ui.theme.LocalSemanticColors
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

@Composable
fun AssetsScreen(
    assets: List<FixedAssetWithSubItems>,
    defaultReminderDays: Int,
    isExpanded: Boolean,
    sortMode: AssetSortMode,
    onToggleExpanded: (Boolean) -> Unit,
    onChangeSortMode: (AssetSortMode) -> Unit,
    onSaveCustomOrder: (List<FixedAssetEntity>) -> Unit,
    onStoreImage: suspend (Uri) -> String?,
    onSaveAsset: (FixedAssetEntity, List<AssetSubItemEntity>) -> Unit,
    onDeleteAsset: (FixedAssetEntity) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {}
) {
    val todayEpochDay = remember { LocalDate.now().toEpochDay() }
    var showEditDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<FixedAssetWithSubItems?>(null) }
    var showSortSheet by remember { mutableStateOf(false) }
    var isReordering by remember { mutableStateOf(false) }

    val reorderList = remember { mutableStateListOf<FixedAssetWithSubItems>() }

    val sortedAssets = remember(assets, sortMode, todayEpochDay) {
        fun dailyCostOf(item: FixedAssetWithSubItems): Double =
            FinanceCalculator.calculateAssetMetrics(
                purchasePrice = item.asset.purchasePrice,
                purchaseDateEpochDay = item.asset.purchaseDateEpochDay,
                todayEpochDay = todayEpochDay,
                isRetired = item.asset.isRetired,
                retiredEpochDay = item.asset.retiredEpochDay
            ).dailyCost

        when (sortMode) {
            AssetSortMode.CUSTOM -> assets.sortedWith(
                compareBy<FixedAssetWithSubItems> { it.asset.sortOrder }
                    .thenBy { it.asset.isRetired }
                    .thenByDescending { it.asset.purchaseDateEpochDay }
            )
            AssetSortMode.DAILY_DESC -> assets.sortedByDescending { dailyCostOf(it) }
            AssetSortMode.DAILY_ASC -> assets.sortedBy { dailyCostOf(it) }
            AssetSortMode.PRICE_DESC -> assets.sortedByDescending { it.asset.purchasePrice }
            AssetSortMode.PRICE_ASC -> assets.sortedBy { it.asset.purchasePrice }
            AssetSortMode.DATE_DESC -> assets.sortedByDescending { it.asset.purchaseDateEpochDay }
            AssetSortMode.DATE_ASC -> assets.sortedBy { it.asset.purchaseDateEpochDay }
        }
    }

    val totalValue = remember(assets) { assets.sumOf { it.asset.purchasePrice } }
    val activeAssets = remember(assets) { assets.filter { !it.asset.isRetired } }
    val activeDailyTotal = remember(activeAssets, todayEpochDay) {
        activeAssets.sumOf { item ->
            FinanceCalculator.calculateAssetMetrics(
                purchasePrice = item.asset.purchasePrice,
                purchaseDateEpochDay = item.asset.purchaseDateEpochDay,
                todayEpochDay = todayEpochDay
            ).dailyCost
        }
    }

    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var draggingOffsetY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val defaultItemHeightPx = with(density) { 120.dp.toPx() }
    val itemHeights = remember { mutableMapOf<Long, Float>() }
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
        // 1. Concise Top Summary Card
        item {
            CleanCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "资产总投入",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            AdaptiveAmountText(
                                text = formatGlobalCurrency(totalValue),
                                fontSize = 28.sp,
                                minFontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                editingItem = null
                                showEditDialog = true
                            },
                            enabled = !isReordering,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("添置资产", maxLines = 1, softWrap = false)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    AdaptiveAmountText(
                        text = "共 ${activeAssets.size} 件在役 · 日均 ${formatGlobalCurrency(activeDailyTotal)}/天",
                        fontSize = 13.sp,
                        minFontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Action Bar: Left "资产清单", Right "⇅ Sort" + "∧ 收起 / ∨ 展开(N)" OR "完成"
        if (assets.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isReordering) "拖动右侧手柄调整顺序" else "资产清单",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (isReordering) {
                        Button(
                            onClick = {
                                onSaveCustomOrder(reorderList.map { it.asset })
                                onChangeSortMode(AssetSortMode.CUSTOM)
                                isReordering = false
                                draggingIndex = null
                                draggingOffsetY = 0f
                            },
                            shape = RoundedCornerShape(99.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("完成", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isExpanded) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { showSortSheet = true }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = "排序",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = sortMode.shortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { onToggleExpanded(!isExpanded) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = if (isExpanded) "收起" else "展开",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (assets.isEmpty()) {
            item {
                CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Devices, contentDescription = null, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("还没有记录固定资产", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "记录手机、电脑、相机、家电等大件物品，自动计算日均回本成本，并支持质保及碎屏险/延保提醒。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (isReordering) {
            // Reorder Edit Mode with Drag Handle
            itemsIndexed(reorderList, key = { _, item -> "reorder_${item.asset.id}" }) { index, item ->
                val isDragging = draggingIndex == index
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) draggingOffsetY else 0f
                            scaleX = if (isDragging) 1.02f else 1f
                            scaleY = if (isDragging) 1.02f else 1f
                        }
                        .onSizeChanged { sz ->
                            itemHeights[item.asset.id] = sz.height.toFloat()
                        }
                ) {
                    AssetCard(
                        item = item,
                        todayEpochDay = todayEpochDay,
                        isReordering = true,
                        dragModifier = Modifier.pointerInput(item.asset.id) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    draggingIndex = reorderList.indexOfFirst { it.asset.id == item.asset.id }
                                    draggingOffsetY = 0f
                                },
                                onDragEnd = {
                                    draggingIndex = null
                                    draggingOffsetY = 0f
                                },
                                onDragCancel = {
                                    draggingIndex = null
                                    draggingOffsetY = 0f
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val curIdx = draggingIndex ?: return@detectVerticalDragGestures
                                    draggingOffsetY += dragAmount
                                    val curH = itemHeights[item.asset.id] ?: defaultItemHeightPx

                                    if (draggingOffsetY > curH * 0.5f && curIdx < reorderList.lastIndex) {
                                        val nextItem = reorderList.removeAt(curIdx)
                                        reorderList.add(curIdx + 1, nextItem)
                                        draggingIndex = curIdx + 1
                                        draggingOffsetY -= curH
                                    } else if (draggingOffsetY < -curH * 0.5f && curIdx > 0) {
                                        val prevItem = reorderList.removeAt(curIdx)
                                        reorderList.add(curIdx - 1, prevItem)
                                        draggingIndex = curIdx - 1
                                        draggingOffsetY += curH
                                    }
                                }
                            )
                        },
                        onClick = {},
                        onDelete = {}
                    )
                }
            }
        } else {
            // Smooth Animated Expand/Collapse of Asset Cards
            item(key = "assets_collapsible_container") {
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        sortedAssets.forEach { item ->
                            AssetCard(
                                item = item,
                                todayEpochDay = todayEpochDay,
                                isReordering = false,
                                dragModifier = Modifier,
                                onClick = {
                                    editingItem = item
                                    showEditDialog = true
                                },
                                onDelete = { onDeleteAsset(item.asset) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        AssetSortBottomSheet(
            currentMode = sortMode,
            onDismiss = { showSortSheet = false },
            onSelectMode = { mode ->
                onChangeSortMode(mode)
                if (!isExpanded) onToggleExpanded(true)
                showSortSheet = false
            },
            onStartCustomReorder = {
                reorderList.clear()
                reorderList.addAll(
                    assets.sortedWith(
                        compareBy<FixedAssetWithSubItems> { it.asset.sortOrder }
                            .thenBy { it.asset.isRetired }
                            .thenByDescending { it.asset.purchaseDateEpochDay }
                    )
                )
                if (!isExpanded) onToggleExpanded(true)
                isReordering = true
                showSortSheet = false
            }
        )
    }

    if (showEditDialog) {
        AssetEditDialog(
            initial = editingItem,
            defaultReminderDays = defaultReminderDays,
            onStoreImage = onStoreImage,
            onDismiss = { showEditDialog = false },
            onSave = { asset, subItems ->
                onSaveAsset(asset, subItems)
                showEditDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssetSortBottomSheet(
    currentMode: AssetSortMode,
    onDismiss: () -> Unit,
    onSelectMode: (AssetSortMode) -> Unit,
    onStartCustomReorder: () -> Unit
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
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "排序方式",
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

            Spacer(modifier = Modifier.height(10.dp))

            AssetSortMode.entries.forEach { mode ->
                val isSelected = currentMode == mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (mode == AssetSortMode.CUSTOM) {
                    OutlinedButton(
                        onClick = onStartCustomReorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Icon(Icons.Rounded.DragHandle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("调整自定义顺序")
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AssetCard(
    item: FixedAssetWithSubItems,
    todayEpochDay: Long,
    isReordering: Boolean,
    dragModifier: Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val asset = item.asset
    val metrics = remember(asset, todayEpochDay) {
        FinanceCalculator.calculateAssetMetrics(
            purchasePrice = asset.purchasePrice,
            purchaseDateEpochDay = asset.purchaseDateEpochDay,
            todayEpochDay = todayEpochDay,
            isRetired = asset.isRetired,
            retiredEpochDay = asset.retiredEpochDay
        )
    }
    var confirmDelete by remember { mutableStateOf(false) }

    val cardModifier = if (isReordering) {
        Modifier.fillMaxWidth()
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = { confirmDelete = true }
            )
    }

    CleanCard(modifier = cardModifier, cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!asset.imagePath.isNullOrBlank() && File(asset.imagePath).exists()) {
                    AsyncImage(
                        model = File(asset.imagePath),
                        contentDescription = asset.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Devices, contentDescription = null, modifier = Modifier.size(28.dp))
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(asset.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (asset.isRetired) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text("已退役", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp)
                            }
                        }
                    }
                    AdaptiveAmountText(
                        text = "购入 ${formatGlobalCurrency(asset.purchasePrice)} · ${formatDate(asset.purchaseDateEpochDay)}",
                        fontSize = 13.sp,
                        minFontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "已用 ${metrics.daysUsed} 天",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                        AdaptiveAmountText(
                            text = "日均 ${formatGlobalCurrency(metrics.dailyCost)}/天",
                            fontSize = 13.sp,
                            minFontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (isReordering) {
                    Box(
                        modifier = dragModifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "拖拽排序",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (!isReordering && (asset.warrantyEndEpochDay != null || item.subItems.isNotEmpty())) {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    asset.warrantyEndEpochDay?.let { endDay ->
                        WarrantyBadgeRow(
                            label = "主商品质保",
                            expiryEpochDay = endDay,
                            todayEpochDay = todayEpochDay,
                            reminderDays = asset.reminderDaysBefore
                        )
                    }
                    item.subItems.forEach { sub ->
                        WarrantyBadgeRow(
                            label = sub.name + if (sub.cost > 0) " (${formatGlobalCurrency(sub.cost)})" else "",
                            expiryEpochDay = sub.expiryEpochDay,
                            todayEpochDay = todayEpochDay,
                            reminderDays = sub.reminderDaysBefore
                        )
                    }
                }
            }

            if (!isReordering && asset.note.isNotBlank()) {
                Text(
                    text = asset.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
private fun WarrantyBadgeRow(
    label: String,
    expiryEpochDay: Long,
    todayEpochDay: Long,
    reminderDays: Int
) {
    val semantic = LocalSemanticColors.current
    val remaining = FinanceCalculator.daysRemaining(expiryEpochDay, todayEpochDay)
    val (statusText, statusColor) = when {
        remaining < 0 -> "已过保 ${-remaining} 天" to MaterialTheme.colorScheme.onSurfaceVariant
        remaining == 0L -> "今天到期" to semantic.expenseRed
        remaining <= maxOf(7L, reminderDays.toLong()) -> "剩 $remaining 天" to semantic.warningAmber
        else -> "剩 $remaining 天" to semantic.incomeGreen
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(15.dp), tint = statusColor)
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${formatDate(expiryEpochDay)} · $statusText",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = statusColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun AssetEditDialog(
    initial: FixedAssetWithSubItems?,
    defaultReminderDays: Int,
    onStoreImage: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (FixedAssetEntity, List<AssetSubItemEntity>) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial?.asset?.name ?: "") }
    var priceText by remember { mutableStateOf(initial?.asset?.purchasePrice?.toString() ?: "") }
    var purchaseDate by remember { mutableStateOf(initial?.asset?.purchaseDateEpochDay ?: LocalDate.now().toEpochDay()) }
    var hasWarranty by remember { mutableStateOf(initial?.asset?.warrantyEndEpochDay != null) }
    var warrantyEnd by remember { mutableStateOf(initial?.asset?.warrantyEndEpochDay ?: LocalDate.now().plusYears(1).toEpochDay()) }
    var reminderDays by remember { mutableIntStateOf(initial?.asset?.reminderDaysBefore ?: defaultReminderDays) }
    var imagePath by remember { mutableStateOf(initial?.asset?.imagePath) }
    var note by remember { mutableStateOf(initial?.asset?.note ?: "") }
    var isRetired by remember { mutableStateOf(initial?.asset?.isRetired ?: false) }

    val subItems = remember {
        mutableStateListOf<AssetSubItemEntity>().apply {
            if (initial != null) addAll(initial.subItems)
        }
    }

    var pickingPurchaseDate by remember { mutableStateOf(false) }
    var pickingWarrantyDate by remember { mutableStateOf(false) }
    var showAddSubDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val stored = onStoreImage(uri)
                if (stored != null) imagePath = stored
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新增固定资产" else "编辑资产档案") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!imagePath.isNullOrBlank() && File(imagePath!!).exists()) {
                        AsyncImage(
                            model = File(imagePath!!),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(32.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(if (imagePath == null) "上传实物图片（本地私有存储）" else "点击更换实物图片", style = MaterialTheme.typography.bodyMedium)
                        Text("图片将保存至应用私有目录", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("资产名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("购入价格 (¥)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pickingPurchaseDate = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("购入日期", style = MaterialTheme.typography.bodyMedium)
                    Text(formatDate(purchaseDate), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("设置主商品质保截止日", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = hasWarranty, onCheckedChange = { hasWarranty = it })
                }

                if (hasWarranty) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickingWarrantyDate = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("主保修截止", style = MaterialTheme.typography.bodyMedium)
                        Text(formatDate(warrantyEnd), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("过保提醒:", style = MaterialTheme.typography.labelMedium)
                    listOf(0 to "关闭", 7 to "提前7天", 15 to "提前15天", 30 to "提前30天").forEach { (d, lbl) ->
                        FilterChip(
                            selected = reminderDays == d,
                            onClick = { reminderDays = d },
                            label = { Text(lbl) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("附属权益/子项目 (${subItems.size})", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = { showAddSubDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "添加附属权益", modifier = Modifier.size(18.dp))
                    }
                }

                subItems.forEachIndexed { idx, sub ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.name, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "到期 ${formatDate(sub.expiryEpochDay)} · 提前${sub.reminderDaysBefore}天提醒",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { subItems.removeAt(idx) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "移除", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (initial != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("标记为已退役（停止累加天数）", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isRetired, onCheckedChange = { isRetired = it })
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（如：购买渠道、序列号）") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val price = priceText.toDoubleOrNull() ?: 0.0
            TextButton(
                enabled = name.trim().isNotEmpty() && price >= 0.0,
                onClick = {
                    val today = LocalDate.now().toEpochDay()
                    onSave(
                        FixedAssetEntity(
                            id = initial?.asset?.id ?: 0L,
                            name = name.trim(),
                            purchasePrice = price,
                            purchaseDateEpochDay = purchaseDate,
                            warrantyEndEpochDay = if (hasWarranty) warrantyEnd else null,
                            reminderDaysBefore = reminderDays,
                            imagePath = imagePath,
                            note = note.trim(),
                            isRetired = isRetired,
                            retiredEpochDay = if (isRetired) (initial?.asset?.retiredEpochDay ?: today) else null,
                            lastNotifiedEpochDay = null,
                            sortOrder = initial?.asset?.sortOrder ?: 0
                        ),
                        subItems.toList()
                    )
                }
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )

    if (pickingPurchaseDate) {
        LedgerDatePickerDialog(
            initialEpochDay = purchaseDate,
            maxEpochDay = LocalDate.now().toEpochDay(),
            onDismiss = { pickingPurchaseDate = false },
            onConfirm = {
                purchaseDate = it
                pickingPurchaseDate = false
            }
        )
    }

    if (pickingWarrantyDate) {
        LedgerDatePickerDialog(
            initialEpochDay = warrantyEnd,
            onDismiss = { pickingWarrantyDate = false },
            onConfirm = {
                warrantyEnd = it
                pickingWarrantyDate = false
            }
        )
    }

    if (showAddSubDialog) {
        AddSubItemDialog(
            defaultReminderDays = reminderDays,
            onDismiss = { showAddSubDialog = false },
            onAdd = { sub ->
                subItems.add(sub)
                showAddSubDialog = false
            }
        )
    }
}

@Composable
private fun AddSubItemDialog(
    defaultReminderDays: Int,
    onDismiss: () -> Unit,
    onAdd: (AssetSubItemEntity) -> Unit
) {
    var subName by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf(LocalDate.now().plusYears(1).toEpochDay()) }
    var reminderDays by remember { mutableIntStateOf(defaultReminderDays.coerceAtLeast(7)) }
    var pickingDate by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加附属权益/子项目") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subName,
                    onValueChange = { subName = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("附加费用 ¥（可选）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pickingDate = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("到期日期", style = MaterialTheme.typography.bodyMedium)
                    Text(formatDate(expiryDate), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "不提醒", 7 to "提前7天", 30 to "提前30天").forEach { (d, lbl) ->
                        FilterChip(
                            selected = reminderDays == d,
                            onClick = { reminderDays = d },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = subName.trim().isNotEmpty(),
                onClick = {
                    onAdd(
                        AssetSubItemEntity(
                            assetId = 0L,
                            name = subName.trim(),
                            expiryEpochDay = expiryDate,
                            cost = costText.toDoubleOrNull() ?: 0.0,
                            reminderDaysBefore = reminderDays
                        )
                    )
                }
            ) { Text("添加") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )

    if (pickingDate) {
        LedgerDatePickerDialog(
            initialEpochDay = expiryDate,
            onDismiss = { pickingDate = false },
            onConfirm = {
                expiryDate = it
                pickingDate = false
            }
        )
    }
}
