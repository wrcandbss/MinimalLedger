package com.minimalledger.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.data.prefs.UserSettings
import com.minimalledger.app.ui.components.AppLayoutTokens
import com.minimalledger.app.ui.components.AppTabHeader
import com.minimalledger.app.ui.components.HeaderActionCapsule
import com.minimalledger.app.ui.components.QuickEntryPanel
import com.minimalledger.app.ui.components.SlidingSegmentedPill
import com.minimalledger.app.ui.screens.AssetsScreen
import com.minimalledger.app.ui.screens.CalendarMarkersBottomSheet
import com.minimalledger.app.ui.screens.CategoryManagerBottomSheet
import com.minimalledger.app.ui.screens.GoalsScreen
import com.minimalledger.app.ui.screens.HomeScreen
import com.minimalledger.app.ui.screens.RecurringBillsDialog
import com.minimalledger.app.ui.screens.SearchScreen
import com.minimalledger.app.ui.screens.SettingsScreen
import com.minimalledger.app.ui.screens.StatsScreen
import com.minimalledger.app.ui.theme.LocalIsDarkTheme
import com.minimalledger.app.ui.theme.MinimalLedgerTheme
import com.minimalledger.app.widget.QuickBookWidgetProvider
import kotlinx.coroutines.launch

private data class NavTab(
    val title: String,
    val outlinedIcon: ImageVector,
    val filledIcon: ImageVector
)

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_QUICK_ENTRY = "extra_open_quick_entry"
    }

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private var openQuickEntrySignal by mutableIntStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_QUICK_ENTRY, false)) {
            openQuickEntrySignal++
            intent.removeExtra(EXTRA_OPEN_QUICK_ENTRY)
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent?.getBooleanExtra(EXTRA_OPEN_QUICK_ENTRY, false) == true) {
            openQuickEntrySignal++
            intent.removeExtra(EXTRA_OPEN_QUICK_ENTRY)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val app = application as MinimalLedgerApp
        val repo = app.repository
        val settingsStore = app.settingsStore
        val backupManager = app.backupManager

        setContent {
            val settings by settingsStore.settingsFlow.collectAsState(initial = UserSettings())
            val categories by repo.categoriesFlow.collectAsState(initial = emptyList())
            val transactions by repo.transactionsFlow.collectAsState(initial = emptyList())
            val totalIncome by repo.totalIncomeFlow.collectAsState(initial = 0.0)
            val totalExpense by repo.totalExpenseFlow.collectAsState(initial = 0.0)
            val recurringBills by repo.recurringBillsFlow.collectAsState(initial = emptyList())
            val assets by repo.assetsFlow.collectAsState(initial = emptyList())
            val goals by repo.savingsGoalsFlow.collectAsState(initial = emptyList())

            val scope = rememberCoroutineScope()
            var selectedTab by remember { mutableIntStateOf(0) }
            var statsSubTab by remember { mutableIntStateOf(0) }
            var isSearchOpen by remember { mutableStateOf(false) }
            var isSettingsOpen by remember { mutableStateOf(false) }
            var showQuickEntry by remember { mutableStateOf(false) }
            var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
            var showCategoryManager by remember { mutableStateOf(false) }
            var showRecurringManager by remember { mutableStateOf(false) }
            var showCalendarMarkers by remember { mutableStateOf(false) }
            val tabScrolledMap = remember { mutableStateMapOf<Int, Boolean>() }

            LaunchedEffect(openQuickEntrySignal) {
                if (openQuickEntrySignal > 0) {
                    isSearchOpen = false
                    isSettingsOpen = false
                    selectedTab = 0
                    editingTransaction = null
                    showQuickEntry = true
                }
            }

            BackHandler(enabled = isSearchOpen) {
                isSearchOpen = false
            }

            BackHandler(enabled = isSettingsOpen && !isSearchOpen) {
                isSettingsOpen = false
            }

            val navTabs = remember {
                listOf(
                    NavTab("记账", Icons.Outlined.AccountBalanceWallet, Icons.Rounded.AccountBalanceWallet),
                    NavTab("统计", Icons.Outlined.Assessment, Icons.Rounded.Assessment),
                    NavTab("资产", Icons.Outlined.Devices, Icons.Rounded.Devices),
                    NavTab("攒钱", Icons.Outlined.Savings, Icons.Rounded.Savings)
                )
            }

            MinimalLedgerTheme(
                themeMode = settings.themeMode,
                themeStyle = settings.themeStyle,
                showDecimals = settings.showDecimals
            ) {
                if (isSearchOpen) {
                    SearchScreen(
                        transactions = transactions,
                        categories = categories,
                        onBack = { isSearchOpen = false },
                        onEditTransaction = { tx ->
                            editingTransaction = tx
                            showQuickEntry = true
                        },
                        onDeleteTransaction = { tx ->
                            scope.launch { repo.deleteTransaction(tx) }
                        }
                    )
                } else if (isSettingsOpen) {
                    SettingsScreen(
                        settings = settings,
                        backupManager = backupManager,
                        onBack = { isSettingsOpen = false },
                        onChangeThemeMode = { mode ->
                            scope.launch { settingsStore.setThemeMode(mode) }
                        },
                        onChangeThemeStyle = { style ->
                            scope.launch { settingsStore.setThemeStyle(style) }
                        },
                        onToggleShowDecimals = { show ->
                            scope.launch {
                                settingsStore.setShowDecimals(show)
                                QuickBookWidgetProvider.triggerRefresh(this@MainActivity)
                            }
                        },
                        onOpenCategoryManager = { showCategoryManager = true },
                        onOpenRecurringManager = { showRecurringManager = true },
                        onOpenCalendarMarkers = { showCalendarMarkers = true }
                    )
                } else {
                    val safeTab = selectedTab.coerceIn(0, 3)
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        topBar = {
                            AppTabHeader(
                                title = when (safeTab) {
                                    0 -> "简账"
                                    1 -> "统计"
                                    2 -> "资产"
                                    else -> "攒钱"
                                },
                                isScrolled = tabScrolledMap[safeTab] == true,
                                trailingAction = when (safeTab) {
                                    0 -> {
                                        {
                                            HeaderActionCapsule(
                                                icon = Icons.Rounded.Search,
                                                label = "搜索",
                                                onClick = { isSearchOpen = true }
                                            )
                                        }
                                    }
                                    1 -> {
                                        {
                                            SlidingSegmentedPill(
                                                options = listOf("日历", "报表"),
                                                selectedIndex = statsSubTab,
                                                onSelect = { statsSubTab = it },
                                                modifier = Modifier.width(116.dp),
                                                height = AppLayoutTokens.HeaderActionHeight
                                            )
                                        }
                                    }
                                    3 -> {
                                        {
                                            HeaderActionCapsule(
                                                icon = Icons.Rounded.Settings,
                                                label = "设置",
                                                onClick = { isSettingsOpen = true }
                                            )
                                        }
                                    }
                                    else -> null
                                }
                            )
                        },
                        bottomBar = {
                            AnimatedBottomNavBar(
                                tabs = navTabs,
                                selectedTab = safeTab,
                                onSelectTab = { selectedTab = it },
                                onQuickAdd = {
                                    editingTransaction = null
                                    showQuickEntry = true
                                }
                            )
                        }
                    ) { innerPadding ->
                        AnimatedContent(
                            targetState = safeTab,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            transitionSpec = {
                                fadeIn(tween(150, easing = FastOutSlowInEasing))
                                    .togetherWith(fadeOut(tween(100, easing = FastOutSlowInEasing)))
                            },
                            label = "mainTabTransition"
                        ) { targetTab ->
                            when (targetTab) {
                                0 -> HomeScreen(
                                    themeStyle = settings.themeStyle,
                                    hideAmounts = settings.homeHideAmounts,
                                    transactions = transactions,
                                    categories = categories,
                                    recurringBills = recurringBills,
                                    savingsGoals = goals,
                                    onToggleHideAmounts = {
                                        scope.launch { settingsStore.setHomeHideAmounts(!settings.homeHideAmounts) }
                                    },
                                    onOpenQuickEntry = { tx ->
                                        editingTransaction = tx
                                        showQuickEntry = true
                                    },
                                    onConfirmPendingBill = { billId ->
                                        scope.launch {
                                            repo.confirmRecurringBill(billId)
                                            Toast.makeText(this@MainActivity, "周期账单已确认入账", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onDeleteTransaction = { tx ->
                                        scope.launch { repo.deleteTransaction(tx) }
                                    },
                                    onScrolledChange = { scrolled -> tabScrolledMap[0] = scrolled }
                                )
                                1 -> StatsScreen(
                                    selectedTab = statsSubTab,
                                    transactions = transactions,
                                    categories = categories,
                                    calendarMarkers = settings.calendarMarkers,
                                    onOpenCalendarMarkers = { showCalendarMarkers = true },
                                    onEditTransaction = { tx ->
                                        editingTransaction = tx
                                        showQuickEntry = true
                                    },
                                    onDeleteTransaction = { tx ->
                                        scope.launch { repo.deleteTransaction(tx) }
                                    },
                                    onScrolledChange = { scrolled -> tabScrolledMap[1] = scrolled }
                                )
                                2 -> AssetsScreen(
                                    assets = assets,
                                    defaultReminderDays = settings.defaultWarrantyReminderDays,
                                    isExpanded = settings.assetsExpanded,
                                    sortMode = settings.assetSortMode,
                                    onToggleExpanded = { expanded ->
                                        scope.launch { settingsStore.setAssetsExpanded(expanded) }
                                    },
                                    onChangeSortMode = { mode ->
                                        scope.launch { settingsStore.setAssetSortMode(mode) }
                                    },
                                    onSaveCustomOrder = { ordered ->
                                        scope.launch { repo.saveAssetCustomOrder(ordered) }
                                    },
                                    onStoreImage = { uri -> repo.copyImageToPrivateStorage(uri, "asset_images") },
                                    onSaveAsset = { asset, subs ->
                                        scope.launch { repo.saveFixedAssetWithSubItems(asset, subs) }
                                    },
                                    onDeleteAsset = { asset ->
                                        scope.launch { repo.deleteFixedAsset(asset) }
                                    },
                                    onScrolledChange = { scrolled -> tabScrolledMap[2] = scrolled }
                                )
                                else -> GoalsScreen(
                                    goals = goals,
                                    transactions = transactions,
                                    totalIncome = totalIncome,
                                    totalExpense = totalExpense,
                                    onStoreImage = { uri -> repo.copyImageToPrivateStorage(uri, "goal_images") },
                                    onSaveGoal = { goal ->
                                        scope.launch { repo.saveSavingsGoal(goal) }
                                    },
                                    onDeleteGoal = { goal ->
                                        scope.launch { repo.deleteSavingsGoal(goal) }
                                    },
                                    onScrolledChange = { scrolled -> tabScrolledMap[3] = scrolled }
                                )
                            }
                        }
                    }
                }

                if (showQuickEntry) {
                    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ModalBottomSheet(
                        onDismissRequest = { showQuickEntry = false },
                        sheetState = sheetState,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        QuickEntryPanel(
                            categories = categories,
                            savingsGoals = goals,
                            initialTransaction = editingTransaction,
                            onSaveCategory = { cat -> scope.launch { repo.saveCategory(cat) } },
                            onDeleteCategory = { cat -> scope.launch { repo.deleteCategory(cat) } },
                            onReorderCategories = { ordered -> scope.launch { repo.saveCategoryOrder(ordered) } },
                            onClearPresets = { scope.launch { repo.clearAllPresetCategories() } },
                            onRestorePresets = { scope.launch { repo.restoreDefaultPresets() } },
                            onSave = { tx ->
                                scope.launch {
                                    repo.saveTransaction(tx)
                                    showQuickEntry = false
                                }
                            },
                            onDismiss = { showQuickEntry = false }
                        )
                    }
                }

                if (showCategoryManager) {
                    CategoryManagerBottomSheet(
                        categories = categories,
                        onSaveCategory = { cat -> scope.launch { repo.saveCategory(cat) } },
                        onDeleteCategory = { cat -> scope.launch { repo.deleteCategory(cat) } },
                        onReorderCategories = { ordered -> scope.launch { repo.saveCategoryOrder(ordered) } },
                        onClearPresets = { scope.launch { repo.clearAllPresetCategories() } },
                        onRestorePresets = { scope.launch { repo.restoreDefaultPresets() } },
                        onDismiss = { showCategoryManager = false }
                    )
                }

                if (showRecurringManager) {
                    RecurringBillsDialog(
                        bills = recurringBills,
                        categories = categories,
                        onSaveBill = { bill -> scope.launch { repo.saveRecurringBill(bill) } },
                        onDeleteBill = { bill -> scope.launch { repo.deleteRecurringBill(bill) } },
                        onConfirmPending = { billId ->
                            scope.launch { repo.confirmRecurringBill(billId) }
                        },
                        onSkipPending = { bill ->
                            scope.launch { repo.skipRecurringBillOccurrence(bill) }
                        },
                        onDismiss = { showRecurringManager = false }
                    )
                }

                if (showCalendarMarkers) {
                    CalendarMarkersBottomSheet(
                        markers = settings.calendarMarkers,
                        onSaveMarkers = { markers ->
                            scope.launch { settingsStore.saveCalendarMarkers(markers) }
                        },
                        onDismiss = { showCalendarMarkers = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedBottomNavBar(
    tabs: List<NavTab>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onQuickAdd: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val dividerColor = if (isDark) MaterialTheme.colorScheme.outlineVariant else Color(0xFFEAECEF)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp
    ) {
        Column {
            HorizontalDivider(
                thickness = 0.8.dp,
                color = dividerColor
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(58.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.take(2).forEachIndexed { idx, tab ->
                    BottomNavTabItem(
                        tab = tab,
                        isSelected = selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .offset(y = (-2).dp)
                            .size(44.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = CircleShape,
                                ambientColor = primaryColor.copy(alpha = 0.28f),
                                spotColor = primaryColor.copy(alpha = 0.36f)
                            )
                            .clip(CircleShape)
                            .background(primaryColor)
                            .clickable(onClick = onQuickAdd),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "记一笔",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                tabs.drop(2).forEachIndexed { offset, tab ->
                    val idx = offset + 2
                    BottomNavTabItem(
                        tab = tab,
                        isSelected = selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavTabItem(
    tab: NavTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "navContentColor"
    )
    val iconBounce = remember { Animatable(1f) }
    LaunchedEffect(isSelected) {
        if (isSelected) {
            iconBounce.animateTo(
                targetValue = 1.12f,
                animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing)
            )
            iconBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.65f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        } else {
            iconBounce.snapTo(1f)
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Crossfade(
            targetState = isSelected,
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            label = "navIconCrossfade"
        ) { selected ->
            Icon(
                imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                contentDescription = tab.title,
                tint = contentColor,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = iconBounce.value
                        scaleY = iconBounce.value
                    }
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.title,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
            softWrap = false
        )
    }
}
