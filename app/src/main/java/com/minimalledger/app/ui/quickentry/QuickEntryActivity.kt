package com.minimalledger.app.ui.quickentry

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.minimalledger.app.MinimalLedgerApp
import com.minimalledger.app.data.prefs.UserSettings
import com.minimalledger.app.domain.FinanceCalculator
import com.minimalledger.app.ui.components.QuickEntryPanel
import com.minimalledger.app.ui.theme.MinimalLedgerTheme
import kotlinx.coroutines.launch

class QuickEntryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as MinimalLedgerApp
        val repo = app.repository

        setContent {
            val settings by app.settingsStore.settingsFlow.collectAsState(initial = UserSettings())
            val categories by repo.categoriesFlow.collectAsState(initial = emptyList())
            val goals by repo.savingsGoalsFlow.collectAsState(initial = emptyList())
            val scope = rememberCoroutineScope()

            MinimalLedgerTheme(
                themeMode = settings.themeMode,
                themeStyle = settings.themeStyle,
                showDecimals = settings.showDecimals,
                isTranslucentWindow = true
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { finish() },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {},
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp
                    ) {
                        QuickEntryPanel(
                            categories = categories,
                            savingsGoals = goals,
                            onSaveCategory = { cat -> scope.launch { repo.saveCategory(cat) } },
                            onDeleteCategory = { cat -> scope.launch { repo.deleteCategory(cat) } },
                            onReorderCategories = { ordered -> scope.launch { repo.saveCategoryOrder(ordered) } },
                            onClearPresets = { scope.launch { repo.clearAllPresetCategories() } },
                            onRestorePresets = { scope.launch { repo.restoreDefaultPresets() } },
                            onSave = { tx ->
                                scope.launch {
                                    repo.saveTransaction(tx)
                                    Toast.makeText(
                                        this@QuickEntryActivity,
                                        "已记一笔 ${FinanceCalculator.formatMoney(tx.amount, settings.showDecimals)}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    finish()
                                }
                            },
                            onDismiss = { finish() }
                        )
                    }
                }
            }
        }
    }
}
