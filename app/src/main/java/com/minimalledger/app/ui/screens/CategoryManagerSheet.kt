package com.minimalledger.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.minimalledger.app.data.db.CategoryEntity
import com.minimalledger.app.data.db.TransactionType
import com.minimalledger.app.ui.components.CategoryVectorIcon
import com.minimalledger.app.ui.components.IconPickerDialog
import com.minimalledger.app.ui.components.SlidingSegmentedPill
import com.minimalledger.app.ui.icons.IconLibrary
import com.minimalledger.app.ui.theme.LocalIsDarkTheme

/**
 * Unified bottom-sheet category manager used from Settings ("自定义分类与图标库").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerBottomSheet(
    categories: List<CategoryEntity>,
    initialType: String = TransactionType.EXPENSE,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onReorderCategories: (List<CategoryEntity>) -> Unit,
    onClearPresets: () -> Unit,
    onRestorePresets: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        CategoryManagerContent(
            categories = categories,
            initialType = initialType,
            onBack = onDismiss,
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
            onReorderCategories = onReorderCategories,
            onClearPresets = onClearPresets,
            onRestorePresets = onRestorePresets,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp)
        )
    }
}

/**
 * Shared category management content used inside both [CategoryManagerBottomSheet] (Settings)
 * and inline inside [com.minimalledger.app.ui.components.QuickEntryPanel].
 */
@Composable
fun CategoryManagerContent(
    categories: List<CategoryEntity>,
    initialType: String = TransactionType.EXPENSE,
    onBack: () -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onReorderCategories: (List<CategoryEntity>) -> Unit,
    onClearPresets: (() -> Unit)? = null,
    onRestorePresets: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    var filterType by remember {
        mutableStateOf(
            if (initialType == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        )
    }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var catPendingDelete by remember { mutableStateOf<CategoryEntity?>(null) }
    var revealedCategoryId by remember { mutableStateOf<Long?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val orderedList = remember { mutableStateListOf<CategoryEntity>() }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var draggingOffsetY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val defaultRowHeightPx = with(density) { 52.dp.toPx() }
    val rowHeights = remember { mutableMapOf<Long, Float>() }
    val hasPresets = remember(categories) { categories.any { it.isPreset } }
    val hasOverflowActions = onClearPresets != null || onRestorePresets != null

    LaunchedEffect(categories, filterType, draggingIndex) {
        if (draggingIndex == null) {
            orderedList.clear()
            orderedList.addAll(
                categories.filter { it.type == filterType || it.type == TransactionType.BOTH }
            )
        }
    }

    fun persistOrderSnapshot() {
        val visibleIds = orderedList.map { it.id }.toSet()
        var cursor = 0
        val rebuilt = categories.map { item ->
            if (item.id in visibleIds && cursor < orderedList.size) {
                orderedList[cursor++]
            } else {
                item
            }
        }
        onReorderCategories(rebuilt)
    }

    Column(modifier = modifier) {
        // Top nav: <- Back | 分类管理 | + 新建 (+ ⋯ overflow menu)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = "分类管理",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )

            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable {
                            revealedCategoryId = null
                            editingCategory = null
                            showCreateDialog = true
                        },
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "新建",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "新建",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (hasOverflowActions) {
                    Box {
                        IconButton(
                            onClick = {
                                revealedCategoryId = null
                                showMoreMenu = true
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "更多选项",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            if (onClearPresets != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "清空所有预设",
                                            color = if (hasPresets) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteSweep,
                                            contentDescription = null,
                                            tint = if (hasPresets) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            }
                                        )
                                    },
                                    enabled = hasPresets,
                                    onClick = {
                                        showMoreMenu = false
                                        showClearConfirm = true
                                    }
                                )
                            }
                            if (onRestorePresets != null) {
                                DropdownMenuItem(
                                    text = { Text("恢复默认预设") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Restore,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onRestorePresets()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        SlidingSegmentedPill(
            options = listOf("支出分类", "收入分类"),
            selectedIndex = if (filterType == TransactionType.EXPENSE) 0 else 1,
            onSelect = { idx ->
                revealedCategoryId = null
                filterType = if (idx == 0) TransactionType.EXPENSE else TransactionType.INCOME
            },
            modifier = Modifier.fillMaxWidth(),
            height = 36.dp
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (orderedList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂无分类，点击右上角「新建」添加",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val buttonWidthDp = 54.dp
            val actionGapDp = 6.dp
            val buttonsOnlyWidthDp = buttonWidthDp * 2 + actionGapDp
            val totalRevealDp = actionGapDp + buttonsOnlyWidthDp
            val maxRevealPx = with(density) { totalRevealDp.toPx() }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                userScrollEnabled = draggingIndex == null,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
            ) {
                itemsIndexed(orderedList, key = { _, cat -> "cat_row_${cat.id}" }) { index, cat ->
                    val isDragging = draggingIndex == index
                    var dragHorizontalOffset by remember(cat.id) { mutableStateOf<Float?>(null) }
                    val targetSwipePx = when {
                        isDragging -> 0f
                        dragHorizontalOffset != null -> dragHorizontalOffset!!
                        revealedCategoryId == cat.id -> -maxRevealPx
                        else -> 0f
                    }
                    val animatedSwipePx by animateFloatAsState(
                        targetValue = targetSwipePx,
                        animationSpec = tween(
                            durationMillis = if (dragHorizontalOffset != null) 0 else 180,
                            easing = FastOutSlowInEasing
                        ),
                        label = "catSwipeOffset"
                    )
                    val cardShape = RoundedCornerShape(14.dp)
                    val revealedDp = if (isDragging) 0.dp else with(density) { (-animatedSwipePx).coerceAtLeast(0f).toDp() }
                    val actionAlpha = (-animatedSwipePx / maxRevealPx).coerceIn(0f, 1f)

                    fun swapIfNeeded(dragAmount: Float) {
                        val curIdx = draggingIndex ?: return
                        draggingOffsetY += dragAmount
                        val curH = rowHeights[cat.id] ?: defaultRowHeightPx
                        if (draggingOffsetY > curH * 0.5f && curIdx < orderedList.lastIndex) {
                            val moved = orderedList.removeAt(curIdx)
                            orderedList.add(curIdx + 1, moved)
                            draggingIndex = curIdx + 1
                            draggingOffsetY -= curH
                        } else if (draggingOffsetY < -curH * 0.5f && curIdx > 0) {
                            val moved = orderedList.removeAt(curIdx)
                            orderedList.add(curIdx - 1, moved)
                            draggingIndex = curIdx - 1
                            draggingOffsetY += curH
                        }
                    }

                    // Transparent outer drag wrapper: [Category Card] <-6dp-> [编辑] <-6dp-> [删除]
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) draggingOffsetY else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                            }
                            .onSizeChanged { sz ->
                                rowHeights[cat.id] = sz.height.toFloat()
                            }
                    ) {
                        // Separated 14.dp rounded Edit & Delete cards with transparent 6.dp gaps
                        if (animatedSwipePx < -1f && !isDragging) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width((revealedDp - actionGapDp).coerceAtLeast(0.dp))
                                    .fillMaxHeight()
                                    .clipToBounds()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(buttonsOnlyWidthDp)
                                        .fillMaxHeight()
                                        .alpha(actionAlpha),
                                    horizontalArrangement = Arrangement.spacedBy(actionGapDp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(buttonWidthDp)
                                            .fillMaxHeight()
                                            .clip(cardShape)
                                            .background(
                                                if (isDark) Color(0xFF283244) else Color(0xFFE8EEF6)
                                            )
                                            .clickable {
                                                revealedCategoryId = null
                                                editingCategory = cat
                                                showCreateDialog = true
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "编辑",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .width(buttonWidthDp)
                                            .fillMaxHeight()
                                            .clip(cardShape)
                                            .background(
                                                if (isDark) Color(0xFF3E2226) else Color(0xFFFEE2E2)
                                            )
                                            .clickable {
                                                revealedCategoryId = null
                                                catPendingDelete = cat
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "删除",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        // Clean foreground single-row card: [ ≡ ] + [ Icon ] + [ Name ]
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(end = revealedDp)
                                .then(
                                    if (isDragging) {
                                        Modifier.shadow(
                                            elevation = 6.dp,
                                            shape = cardShape,
                                            ambientColor = Color.Black.copy(alpha = 0.14f),
                                            spotColor = Color.Black.copy(alpha = 0.16f)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(cardShape)
                                .pointerInput(cat.id, draggingIndex) {
                                    if (draggingIndex != null) return@pointerInput
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            dragHorizontalOffset = if (revealedCategoryId == cat.id) -maxRevealPx else 0f
                                        },
                                        onDragEnd = {
                                            val finalOffset = dragHorizontalOffset ?: 0f
                                            revealedCategoryId = if (finalOffset < -maxRevealPx * 0.4f) cat.id else null
                                            dragHorizontalOffset = null
                                        },
                                        onDragCancel = {
                                            dragHorizontalOffset = null
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            val cur = dragHorizontalOffset ?: 0f
                                            dragHorizontalOffset = (cur + dragAmount).coerceIn(-maxRevealPx, 0f)
                                        }
                                    )
                                }
                                .pointerInput(cat.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            revealedCategoryId = null
                                            dragHorizontalOffset = null
                                            draggingIndex = orderedList.indexOfFirst { it.id == cat.id }
                                            draggingOffsetY = 0f
                                        },
                                        onDragEnd = {
                                            draggingIndex = null
                                            draggingOffsetY = 0f
                                            persistOrderSnapshot()
                                        },
                                        onDragCancel = {
                                            draggingIndex = null
                                            draggingOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            swapIfNeeded(dragAmount.y)
                                        }
                                    )
                                }
                                .clickable {
                                    if (revealedCategoryId == cat.id) {
                                        revealedCategoryId = null
                                    } else {
                                        revealedCategoryId = null
                                        editingCategory = cat
                                        showCreateDialog = true
                                    }
                                },
                            shape = cardShape,
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f)
                            },
                            border = if (isDragging) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            } else {
                                null
                            },
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = "拖拽排序",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .pointerInput(cat.id) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    revealedCategoryId = null
                                                    dragHorizontalOffset = null
                                                    draggingIndex = orderedList.indexOfFirst { it.id == cat.id }
                                                    draggingOffsetY = 0f
                                                },
                                                onDragEnd = {
                                                    draggingIndex = null
                                                    draggingOffsetY = 0f
                                                    persistOrderSnapshot()
                                                },
                                                onDragCancel = {
                                                    draggingIndex = null
                                                    draggingOffsetY = 0f
                                                },
                                                onVerticalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    swapIfNeeded(dragAmount)
                                                }
                                            )
                                        }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                CategoryVectorIcon(
                                    iconKey = cat.iconKey,
                                    colorHex = cat.colorHex,
                                    containerSize = 28.dp,
                                    iconSize = 24.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm && onClearPresets != null) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空所有预设分类？") },
            text = { Text("将移除系统内置的所有预设分类（保留你自行创建的自定义分类，且历史账单记录不受影响）。") },
            confirmButton = {
                TextButton(onClick = {
                    onClearPresets()
                    showClearConfirm = false
                }) {
                    Text("确认清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (showCreateDialog) {
        CategoryEditDialog(
            initial = editingCategory,
            defaultType = filterType,
            onDismiss = { showCreateDialog = false },
            onSave = { saved ->
                onSaveCategory(saved)
                showCreateDialog = false
            }
        )
    }

    if (catPendingDelete != null) {
        val target = catPendingDelete!!
        AlertDialog(
            onDismissRequest = { catPendingDelete = null },
            title = { Text("删除分类「${target.name}」？") },
            text = { Text("删除后，历史账单记录仍会保留该分类信息。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(target)
                        catPendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("确认删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { catPendingDelete = null }) { Text("取消") }
            }
        )
    }
}

@Composable
fun CategoryEditDialog(
    initial: CategoryEntity?,
    defaultType: String,
    onDismiss: () -> Unit,
    onSave: (CategoryEntity) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var hasManualNameEdit by remember(initial?.id) {
        mutableStateOf(initial != null && initial.name.isNotBlank())
    }
    var type by remember(initial?.id) { mutableStateOf(initial?.type ?: defaultType) }
    var selectedIcon by remember(initial?.id) { mutableStateOf(initial?.iconKey ?: "restaurant") }
    var selectedColor by remember(initial?.id) { mutableStateOf(initial?.colorHex ?: IconLibrary.presetColors.first()) }
    var showIconPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新建自定义分类" else "编辑分类") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showIconPicker = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryVectorIcon(
                        iconKey = selectedIcon,
                        colorHex = selectedColor,
                        containerSize = 40.dp,
                        iconSize = 32.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("点击更换图标", style = MaterialTheme.typography.titleMedium)
                }

                // Direct live color palette inside CategoryEditDialog
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconLibrary.presetColors.forEach { hex ->
                        val c = Color(hex)
                        val isSelected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { input ->
                        name = input
                        hasManualNameEdit = input.isNotEmpty()
                    },
                    label = { Text("分类名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        TransactionType.EXPENSE to "支出",
                        TransactionType.INCOME to "收入",
                        TransactionType.BOTH to "通用"
                    ).forEachIndexed { idx, (value, label) ->
                        SegmentedButton(
                            selected = type == value,
                            onClick = { type = value },
                            icon = {},
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                        ) {
                            Text(label)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    onSave(
                        CategoryEntity(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            type = type,
                            iconKey = selectedIcon,
                            colorHex = selectedColor,
                            sortOrder = initial?.sortOrder ?: 100,
                            isPreset = false
                        )
                    )
                }
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )

    if (showIconPicker) {
        IconPickerDialog(
            selectedIconKey = selectedIcon,
            selectedColorHex = selectedColor,
            onDismiss = { showIconPicker = false },
            onColorChange = { newColor -> selectedColor = newColor },
            onSelect = { newIcon, newColor ->
                selectedIcon = newIcon
                selectedColor = newColor
                if (!hasManualNameEdit || name.isBlank()) {
                    val presetLabel = IconLibrary.labelFor(newIcon)
                    if (presetLabel.isNotBlank()) {
                        name = presetLabel
                    }
                }
                showIconPicker = false
            }
        )
    }
}
