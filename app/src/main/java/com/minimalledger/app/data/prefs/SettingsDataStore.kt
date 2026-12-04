package com.minimalledger.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "minimal_ledger_settings")

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色模式"),
    DARK("深色模式")
}

enum class ThemeStyle(val id: Int, val label: String) {
    INK_MINIMAL(0, "极简黑"),
    SAGE_MINT(1, "鼠尾草"),
    WARM_APRICOT(2, "晨曦米"),
    INDIGO_CALM(3, "静谧蓝"),
    SAKURA_MIST(4, "樱花粉"),
    AMBER_TEAL(5, "琥珀松")
}

enum class AssetSortMode(val label: String, val shortLabel: String) {
    CUSTOM("自定义排序", "自定义"),
    DAILY_DESC("日均成本（从高到低）", "日均"),
    DAILY_ASC("日均成本（从低到高）", "日均"),
    PRICE_DESC("购入金额（从高到低）", "金额"),
    PRICE_ASC("购入金额（从低到高）", "金额"),
    DATE_DESC("购入时间（最新优先）", "时间"),
    DATE_ASC("购入时间（最早优先）", "时间")
}

@Serializable
data class CalendarDateMarker(
    val id: String,
    val label: String,
    val dayOfMonth: Int,
    val colorHex: Long,
    val enabled: Boolean = true,
    val isPaydayPreset: Boolean = false
) {
    companion object {
        const val PAYDAY_PRESET_ID = "preset_payday"
        const val LAST_DAY_OF_MONTH = -1
        const val DEFAULT_PAYDAY_COLOR = 0xFFD97706L

        fun defaultMarkers(): List<CalendarDateMarker> = listOf(
            CalendarDateMarker(
                id = PAYDAY_PRESET_ID,
                label = "薪",
                dayOfMonth = 15,
                colorHex = DEFAULT_PAYDAY_COLOR,
                enabled = false,
                isPaydayPreset = true
            )
        )
    }

    fun matchesDate(date: LocalDate): Boolean {
        if (!enabled || label.isBlank()) return false
        return if (dayOfMonth == LAST_DAY_OF_MONTH) {
            date.dayOfMonth == date.lengthOfMonth()
        } else {
            date.dayOfMonth == dayOfMonth.coerceIn(1, 31)
        }
    }
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeStyle: ThemeStyle = ThemeStyle.INK_MINIMAL,
    val defaultWarrantyReminderDays: Int = 7,
    val showDecimals: Boolean = true,
    val assetsExpanded: Boolean = true,
    val assetSortMode: AssetSortMode = AssetSortMode.CUSTOM,
    val homeHideAmounts: Boolean = false,
    val calendarMarkers: List<CalendarDateMarker> = CalendarDateMarker.defaultMarkers()
)

class SettingsDataStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_STYLE = intPreferencesKey("theme_style")
        val DEFAULT_WARRANTY_DAYS = intPreferencesKey("default_warranty_days")
        val SHOW_DECIMALS = booleanPreferencesKey("show_decimals")
        val ASSETS_EXPANDED = booleanPreferencesKey("assets_expanded")
        val ASSET_SORT_MODE = stringPreferencesKey("asset_sort_mode")
        val HOME_HIDE_AMOUNTS = booleanPreferencesKey("home_hide_amounts")
        val CALENDAR_MARKERS_JSON = stringPreferencesKey("calendar_markers_json")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val mode = ThemeMode.entries.find { it.name == modeName } ?: ThemeMode.SYSTEM
        val styleId = prefs[Keys.THEME_STYLE] ?: 0
        val style = ThemeStyle.entries.find { it.id == styleId } ?: ThemeStyle.INK_MINIMAL
        val days = prefs[Keys.DEFAULT_WARRANTY_DAYS] ?: 7
        val showDecimals = prefs[Keys.SHOW_DECIMALS] ?: true
        val assetsExpanded = prefs[Keys.ASSETS_EXPANDED] ?: true
        val sortName = prefs[Keys.ASSET_SORT_MODE] ?: AssetSortMode.CUSTOM.name
        val assetSortMode = AssetSortMode.entries.find { it.name == sortName } ?: AssetSortMode.CUSTOM
        val homeHideAmounts = prefs[Keys.HOME_HIDE_AMOUNTS] ?: false
        val markersRaw = prefs[Keys.CALENDAR_MARKERS_JSON]
        val calendarMarkers = if (markersRaw.isNullOrBlank()) {
            CalendarDateMarker.defaultMarkers()
        } else {
            runCatching { json.decodeFromString<List<CalendarDateMarker>>(markersRaw) }
                .getOrElse { CalendarDateMarker.defaultMarkers() }
                .let { decoded ->
                    if (decoded.any { it.isPaydayPreset || it.id == CalendarDateMarker.PAYDAY_PRESET_ID }) {
                        decoded
                    } else {
                        CalendarDateMarker.defaultMarkers() + decoded
                    }
                }
        }
        UserSettings(
            themeMode = mode,
            themeStyle = style,
            defaultWarrantyReminderDays = days,
            showDecimals = showDecimals,
            assetsExpanded = assetsExpanded,
            assetSortMode = assetSortMode,
            homeHideAmounts = homeHideAmounts,
            calendarMarkers = calendarMarkers
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setThemeStyle(style: ThemeStyle) {
        context.dataStore.edit { it[Keys.THEME_STYLE] = style.id }
    }

    suspend fun setDefaultWarrantyDays(days: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_WARRANTY_DAYS] = days }
    }

    suspend fun setShowDecimals(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DECIMALS] = show }
    }

    suspend fun setAssetsExpanded(expanded: Boolean) {
        context.dataStore.edit { it[Keys.ASSETS_EXPANDED] = expanded }
    }

    suspend fun setAssetSortMode(mode: AssetSortMode) {
        context.dataStore.edit { it[Keys.ASSET_SORT_MODE] = mode.name }
    }

    suspend fun setHomeHideAmounts(hide: Boolean) {
        context.dataStore.edit { it[Keys.HOME_HIDE_AMOUNTS] = hide }
    }

    suspend fun saveCalendarMarkers(markers: List<CalendarDateMarker>) {
        context.dataStore.edit { it[Keys.CALENDAR_MARKERS_JSON] = json.encodeToString(markers) }
    }
}
