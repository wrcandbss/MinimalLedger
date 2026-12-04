package com.minimalledger.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.minimalledger.app.data.prefs.ThemeMode
import com.minimalledger.app.data.prefs.ThemeStyle

data class SemanticColors(
    val expenseRed: Color,
    val incomeGreen: Color,
    val warningAmber: Color,
    val chartPalette: List<Color>
)

data class HeroCardSkin(
    val gradient: List<Color>,
    val radialHighlight: Color,
    val shadowColor: Color,
    val innerBorderColor: Color,
    val watermarkColor: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val symbolText: Color
)

val LocalShowDecimals = staticCompositionLocalOf { true }
val LocalIsDarkTheme = staticCompositionLocalOf { false }

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        expenseRed = Color(0xFFDC2626),
        incomeGreen = Color(0xFF16A34A),
        warningAmber = Color(0xFFD97706),
        chartPalette = emptyList()
    )
}

object AppThemePalettes {

    fun previewAccent(style: ThemeStyle): Color = when (style) {
        ThemeStyle.INK_MINIMAL -> Color(0xFF1F2229)
        ThemeStyle.SAGE_MINT -> Color(0xFF35594B)
        ThemeStyle.WARM_APRICOT -> Color(0xFFE2723B)
        ThemeStyle.INDIGO_CALM -> Color(0xFF3B66AD)
        ThemeStyle.SAKURA_MIST -> Color(0xFFD9728C)
        ThemeStyle.AMBER_TEAL -> Color(0xFF0F887D)
    }

    fun previewContainer(style: ThemeStyle): Color = when (style) {
        ThemeStyle.INK_MINIMAL -> Color(0xFFE5E7EB)
        ThemeStyle.SAGE_MINT -> Color(0xFFD8F3DC)
        ThemeStyle.WARM_APRICOT -> Color(0xFFFFEDD5)
        ThemeStyle.INDIGO_CALM -> Color(0xFFE0E7FF)
        ThemeStyle.SAKURA_MIST -> Color(0xFFFCE7F3)
        ThemeStyle.AMBER_TEAL -> Color(0xFFCCFBF1)
    }

    fun heroSkin(style: ThemeStyle, darkTheme: Boolean): HeroCardSkin {
        val pureWhite = Color(0xFFFFFFFF)
        val softWhiteLabel = Color(0xCCFFFFFF) // 80% white
        val symbolWhite = Color(0xD9FFFFFF)    // 85% white
        val innerBorder = Color(0x38FFFFFF)    // rgba(255,255,255,0.22)
        val watermark = Color(0x0BFFFFFF)      // ~4.3% white

        return when (style) {
            // 极简黑：深邃炭黑到微光深灰渐变 + 右上角微妙冷白高光
            ThemeStyle.INK_MINIMAL -> HeroCardSkin(
                gradient = if (darkTheme) listOf(Color(0xFF1D2027), Color(0xFF2D313B)) else listOf(Color(0xFF1F2229), Color(0xFF353944)),
                radialHighlight = Color(0x36F1F5F9),
                shadowColor = Color(0xFF1F2229),
                innerBorderColor = innerBorder,
                watermarkColor = watermark,
                primaryText = pureWhite,
                secondaryText = softWhiteLabel,
                symbolText = symbolWhite
            )
            // 鼠尾草：低饱和度清冷森系墨绿到灰绿渐变
            ThemeStyle.SAGE_MINT -> HeroCardSkin(
                gradient = if (darkTheme) listOf(Color(0xFF2A473C), Color(0xFF426355)) else listOf(Color(0xFF35594B), Color(0xFF5A7D6E)),
                radialHighlight = Color(0x34D8F3DC),
                shadowColor = Color(0xFF35594B),
                innerBorderColor = innerBorder,
                watermarkColor = watermark,
                primaryText = pureWhite,
                secondaryText = softWhiteLabel,
                symbolText = symbolWhite
            )
            // 晨曦米：温暖通透的日落柔杏/焦糖暖橙渐变
            ThemeStyle.WARM_APRICOT -> HeroCardSkin(
                gradient = if (darkTheme) listOf(Color(0xFFD47B42), Color(0xFFB85627)) else listOf(Color(0xFFF39C58), Color(0xFFE0713A)),
                radialHighlight = Color(0x45FFF4D9),
                shadowColor = Color(0xFFE0713A),
                innerBorderColor = innerBorder,
                watermarkColor = watermark,
                primaryText = pureWhite,
                secondaryText = softWhiteLabel,
                symbolText = symbolWhite
            )
            // 静谧蓝：深海雾霾蓝到克莱因浅蓝过渡
            ThemeStyle.INDIGO_CALM -> HeroCardSkin(
                gradient = if (darkTheme) listOf(Color(0xFF233D66), Color(0xFF3A64A3)) else listOf(Color(0xFF2B4C7E), Color(0xFF4D81CD)),
                radialHighlight = Color(0x38BAE6FD),
                shadowColor = Color(0xFF2B4C7E),
                innerBorderColor = innerBorder,
                watermarkColor = watermark,
                primaryText = pureWhite,
                secondaryText = softWhiteLabel,
                symbolText = symbolWhite
            )
            // 樱花粉：柔雾豆沙粉到暖桃粉渐变
            ThemeStyle.SAKURA_MIST -> HeroCardSkin(
                gradient = if (darkTheme) listOf(Color(0xFFB85B73), Color(0xFFC97874)) else listOf(Color(0xFFE07D95), Color(0xFFF09E93)),
                radialHighlight = Color(0x42FFF1F2),
                shadowColor = Color(0xFFE07D95),
                innerBorderColor = innerBorder,
                watermarkColor = watermark,
                primaryText = pureWhite,
                secondaryText = softWhiteLabel,
                symbolText = symbolWhite
            )
            // 琥珀松：通透翡翠青到薄荷松绿渐变
            ThemeStyle.AMBER_TEAL -> HeroCardSkin(
                gradient = if (darkTheme) listOf(Color(0xFF0A665E), Color(0xFF1E8E7E)) else listOf(Color(0xFF0D867B), Color(0xFF2CB39F)),
                radialHighlight = Color(0x3ACCFFF5),
                shadowColor = Color(0xFF0D867B),
                innerBorderColor = innerBorder,
                watermarkColor = watermark,
                primaryText = pureWhite,
                secondaryText = softWhiteLabel,
                symbolText = symbolWhite
            )
        }
    }

    fun heroBrush(style: ThemeStyle, darkTheme: Boolean, width: Float = 1000f, height: Float = 500f): Brush {
        return Brush.linearGradient(
            colors = heroSkin(style, darkTheme).gradient,
            start = Offset(0f, 0f),
            end = Offset(width, height)
        )
    }

    /**
     * Unified Neutral Light Gray Canvas (#F5F6F8) + Pure White Cards (#FFFFFF) in Light Mode;
     * Clean Dark Gray Canvas (#121214) + Dark Elevated Cards (#1C1C1E) in Dark Mode.
     * The selected ThemeStyle only supplies localized accent/highlight colors (primary, primaryContainer).
     */
    fun colorScheme(style: ThemeStyle, darkTheme: Boolean): ColorScheme {
        val accentLight = previewAccent(style)
        val containerLight = previewContainer(style)

        val accentDark = when (style) {
            ThemeStyle.INK_MINIMAL -> Color(0xFFF4F4F5)
            ThemeStyle.SAGE_MINT -> Color(0xFF74C69D)
            ThemeStyle.WARM_APRICOT -> Color(0xFFFDBA74)
            ThemeStyle.INDIGO_CALM -> Color(0xFFA5B4FC)
            ThemeStyle.SAKURA_MIST -> Color(0xFFF9A8D4)
            ThemeStyle.AMBER_TEAL -> Color(0xFF5EEAD4)
        }
        val onAccentDark = when (style) {
            ThemeStyle.INK_MINIMAL -> Color(0xFF18181B)
            ThemeStyle.SAGE_MINT -> Color(0xFF081C15)
            ThemeStyle.WARM_APRICOT -> Color(0xFF431407)
            ThemeStyle.INDIGO_CALM -> Color(0xFF1E1B4B)
            ThemeStyle.SAKURA_MIST -> Color(0xFF500724)
            ThemeStyle.AMBER_TEAL -> Color(0xFF042F2E)
        }
        val containerDark = when (style) {
            ThemeStyle.INK_MINIMAL -> Color(0xFF27272A)
            ThemeStyle.SAGE_MINT -> Color(0xFF1B4332)
            ThemeStyle.WARM_APRICOT -> Color(0xFF7C2D12)
            ThemeStyle.INDIGO_CALM -> Color(0xFF312E81)
            ThemeStyle.SAKURA_MIST -> Color(0xFF831843)
            ThemeStyle.AMBER_TEAL -> Color(0xFF115E59)
        }

        return if (darkTheme) {
            darkColorScheme(
                primary = accentDark,
                onPrimary = onAccentDark,
                primaryContainer = containerDark,
                onPrimaryContainer = Color(0xFFF4F4F5),
                secondary = Color(0xFFA1A1AA),
                onSecondary = Color(0xFF18181B),
                secondaryContainer = Color(0xFF2C2C2E),
                onSecondaryContainer = Color(0xFFE4E4E7),
                background = Color(0xFF121214),
                onBackground = Color(0xFFF4F4F6),
                surface = Color(0xFF1C1C1E),
                onSurface = Color(0xFFF4F4F6),
                surfaceVariant = Color(0xFF2C2C2E),
                onSurfaceVariant = Color(0xFF9E9EA7),
                surfaceContainerLowest = Color(0xFF121214),
                surfaceContainerLow = Color(0xFF1C1C1E),
                surfaceContainer = Color(0xFF1C1C1E),
                surfaceContainerHigh = Color(0xFF242426),
                surfaceContainerHighest = Color(0xFF2C2C2E),
                surfaceTint = Color.Transparent,
                outline = Color(0xFF3A3A3D),
                outlineVariant = Color(0xFF2C2C2E)
            )
        } else {
            lightColorScheme(
                primary = accentLight,
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = containerLight,
                onPrimaryContainer = Color(0xFF111827),
                secondary = Color(0xFF4B5563),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFEEF0F3),
                onSecondaryContainer = Color(0xFF111827),
                background = Color(0xFFF5F6F8),
                onBackground = Color(0xFF111827),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF111827),
                surfaceVariant = Color(0xFFF0F2F5),
                onSurfaceVariant = Color(0xFF6B7280),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFFFFFF),
                surfaceContainer = Color(0xFFFFFFFF),
                surfaceContainerHigh = Color(0xFFF9FAFB),
                surfaceContainerHighest = Color(0xFFF0F2F5),
                surfaceTint = Color.Transparent,
                outline = Color(0xFFD1D5DB),
                outlineVariant = Color(0xFFEAECEF)
            )
        }
    }
}

private val MinimalTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun MinimalLedgerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeStyle: ThemeStyle = ThemeStyle.INK_MINIMAL,
    showDecimals: Boolean = true,
    isTranslucentWindow: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = AppThemePalettes.colorScheme(themeStyle, darkTheme)
    val semantic = if (darkTheme) {
        SemanticColors(
            expenseRed = Color(0xFFF87171),
            incomeGreen = Color(0xFF4ADE80),
            warningAmber = Color(0xFFFBBF24),
            chartPalette = listOf(
                Color(0xFF60A5FA),
                Color(0xFFF87171),
                Color(0xFF34D399),
                Color(0xFFFBBF24),
                Color(0xFFA78BFA),
                Color(0xFFF472B6),
                Color(0xFF2DD4BF),
                Color(0xFFFB923C)
            )
        )
    } else {
        SemanticColors(
            expenseRed = Color(0xFFDC2626),
            incomeGreen = Color(0xFF16A34A),
            warningAmber = Color(0xFFD97706),
            chartPalette = listOf(
                Color(0xFF2563EB),
                Color(0xFFDC2626),
                Color(0xFF059669),
                Color(0xFFD97706),
                Color(0xFF7C3AED),
                Color(0xFFDB2777),
                Color(0xFF0D9488),
                Color(0xFFEA580C)
            )
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode && !isTranslucentWindow) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalSemanticColors provides semantic,
        LocalShowDecimals provides showDecimals,
        LocalIsDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MinimalTypography,
            content = content
        )
    }
}
