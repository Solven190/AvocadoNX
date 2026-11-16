package org.kenjinx.android.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

private const val PREFS_NAME = "app_theme_prefs"
private const val KEY_THEME = "selected_theme"
private const val KEY_MODE = "theme_mode"
private const val KEY_CUSTOM_ACCENT = "custom_accent"
private const val DEFAULT_CUSTOM_ACCENT = 0xFF0055FF.toInt()

private val legacyThemeNames = mapOf(
    "GOLD" to AppThemeEnum.AMBER,
    "BLUE" to AppThemeEnum.MARCESCENCE
)

var themeRecomposeKey by mutableStateOf(0L)
    private set

fun triggerThemeRecompose() {
    themeRecomposeKey = System.currentTimeMillis()
}

private fun themePrefs(context: Context) =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

fun saveThemePreference(context: Context, theme: AppThemeEnum) {
    themePrefs(context).edit()
        .putString(KEY_THEME, theme.name)
        .apply()
    triggerThemeRecompose()
}

fun saveThemeMode(context: Context, mode: ThemeMode) {
    themePrefs(context).edit()
        .putString(KEY_MODE, mode.name)
        .apply()
    triggerThemeRecompose()
}

fun saveCustomAccent(context: Context, accent: Color) {
    themePrefs(context).edit()
        .putInt(KEY_CUSTOM_ACCENT, accent.toArgb())
        .putString(KEY_THEME, AppThemeEnum.CUSTOM.name)
        .apply()
    triggerThemeRecompose()
}

fun getSavedTheme(context: Context): AppThemeEnum {
    val name = themePrefs(context).getString(KEY_THEME, null) ?: return DEFAULT_THEME
    return legacyThemeNames[name]
        ?: AppThemeEnum.values().firstOrNull { it.name == name }
        ?: DEFAULT_THEME
}

fun getSavedThemeMode(context: Context): ThemeMode {
    val name = themePrefs(context).getString(KEY_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
    return try {
        ThemeMode.valueOf(name)
    } catch (_: Exception) {
        ThemeMode.SYSTEM
    }
}

fun getSavedCustomAccent(context: Context): Color =
    Color(themePrefs(context).getInt(KEY_CUSTOM_ACCENT, DEFAULT_CUSTOM_ACCENT))

fun getSavedPreset(context: Context): ThemePreset {
    val theme = getSavedTheme(context)
    return if (theme == AppThemeEnum.CUSTOM) {
        theme.preset.withAccent(getSavedCustomAccent(context))
    } else {
        theme.preset
    }
}

@Suppress("DEPRECATION")
@Composable
fun KenjinxAndroidTheme(
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    val recomposeKey = themeRecomposeKey

    val preset = remember(recomposeKey) { getSavedPreset(context) }
    val resolvedMode = remember(recomposeKey) { getSavedThemeMode(context) }

    val isDark = when (resolvedMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = remember(isDark, preset, dynamicColor) {
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            isDark -> preset.toDarkColorScheme()
            else -> preset.toLightColorScheme()
        }
    }

    val glassColors = remember(colorScheme, isDark) { glassColorsOf(colorScheme, isDark) }

    val backgroundBrush = remember(preset, isDark) {
        if (isDark) {
            Brush.radialGradient(
                colors = listOf(
                    lerp(preset.background, preset.primary, 0.30f),
                    lerp(preset.background, preset.surfaceVariant, 0.15f),
                    preset.background
                ),
                radius = 1800f
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    preset.toLightColorScheme().background,
                    preset.toLightColorScheme().surface
                )
            )
        }
    }

    val shapes = remember {
        Shapes(
            extraSmall = RoundedCornerShape(4.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
            extraLarge = RoundedCornerShape(24.dp)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalGlassColors provides glassColors) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = Typography,
                shapes = shapes,
                content = content
            )
        }
    }
}