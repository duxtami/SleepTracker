@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sleeptracker.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.color.utilities.DynamicScheme
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.sleeptracker.app.data.model.ColorStyle
import com.sleeptracker.app.data.model.ThemeMode

private fun DynamicScheme.toComposeColorScheme(): ColorScheme {
    val mdc = MaterialDynamicColors()
    return ColorScheme(
        primary = Color(mdc.primary().getArgb(this)),
        onPrimary = Color(mdc.onPrimary().getArgb(this)),
        primaryContainer = Color(mdc.primaryContainer().getArgb(this)),
        onPrimaryContainer = Color(mdc.onPrimaryContainer().getArgb(this)),
        inversePrimary = Color(mdc.inversePrimary().getArgb(this)),
        secondary = Color(mdc.secondary().getArgb(this)),
        onSecondary = Color(mdc.onSecondary().getArgb(this)),
        secondaryContainer = Color(mdc.secondaryContainer().getArgb(this)),
        onSecondaryContainer = Color(mdc.onSecondaryContainer().getArgb(this)),
        tertiary = Color(mdc.tertiary().getArgb(this)),
        onTertiary = Color(mdc.onTertiary().getArgb(this)),
        tertiaryContainer = Color(mdc.tertiaryContainer().getArgb(this)),
        onTertiaryContainer = Color(mdc.onTertiaryContainer().getArgb(this)),
        background = Color(mdc.background().getArgb(this)),
        onBackground = Color(mdc.onBackground().getArgb(this)),
        surface = Color(mdc.surface().getArgb(this)),
        onSurface = Color(mdc.onSurface().getArgb(this)),
        surfaceVariant = Color(mdc.surfaceVariant().getArgb(this)),
        onSurfaceVariant = Color(mdc.onSurfaceVariant().getArgb(this)),
        surfaceTint = Color(mdc.primary().getArgb(this)),
        inverseSurface = Color(mdc.inverseSurface().getArgb(this)),
        inverseOnSurface = Color(mdc.inverseOnSurface().getArgb(this)),
        error = Color(mdc.error().getArgb(this)),
        onError = Color(mdc.onError().getArgb(this)),
        errorContainer = Color(mdc.errorContainer().getArgb(this)),
        onErrorContainer = Color(mdc.onErrorContainer().getArgb(this)),
        outline = Color(mdc.outline().getArgb(this)),
        outlineVariant = Color(mdc.outlineVariant().getArgb(this)),
        scrim = Color(mdc.scrim().getArgb(this)),
        surfaceBright = Color(mdc.surfaceBright().getArgb(this)),
        surfaceContainer = Color(mdc.surfaceContainer().getArgb(this)),
        surfaceContainerHigh = Color(mdc.surfaceContainerHigh().getArgb(this)),
        surfaceContainerHighest = Color(mdc.surfaceContainerHighest().getArgb(this)),
        surfaceContainerLow = Color(mdc.surfaceContainerLow().getArgb(this)),
        surfaceContainerLowest = Color(mdc.surfaceContainerLowest().getArgb(this)),
        surfaceDim = Color(mdc.surfaceDim().getArgb(this)),
    )
}

private fun getSeedColor(style: ColorStyle): Color = when (style) {
    ColorStyle.TEAL -> SeedTeal
    ColorStyle.SUNSET -> SeedSunset
    ColorStyle.FOREST -> SeedForest
    ColorStyle.ROSE -> SeedRose
    ColorStyle.OCEAN -> SeedOcean
    ColorStyle.AMBER -> SeedAmber
    else -> SeedLavender
}

private fun generateScheme(style: ColorStyle, isDark: Boolean): ColorScheme {
    val seed = getSeedColor(style).toArgb()
    return SchemeTonalSpot(Hct.fromInt(seed), isDark, 0.0).toComposeColorScheme()
}

/** Pure-black surfaces for OLED panels, preserving tonal container contrast hierarchy (LastTrack pattern). */
private fun ColorScheme.toAmoled(): ColorScheme {
    val black = Color.Black
    return copy(
        background = black,
        surface = black,
        surfaceDim = black,
        surfaceContainerLowest = black,
        surfaceContainerLow = lerp(surfaceContainerLow, black, 0.72f),
        surfaceContainer = lerp(surfaceContainer, black, 0.56f),
        surfaceContainerHigh = lerp(surfaceContainerHigh, black, 0.40f),
        surfaceContainerHighest = lerp(surfaceContainerHighest, black, 0.25f),
    )
}

@Composable
fun SleepTrackerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    colorStyle: ColorStyle = ColorStyle.DYNAMIC,
    useApplicationFont: Boolean = true,
    fontWeightAxis: Float = GoogleSansFlexAxes.WEIGHT_DEFAULT,
    fontWidthAxis: Float = GoogleSansFlexAxes.WIDTH_DEFAULT,
    fontRoundnessAxis: Float = GoogleSansFlexAxes.ROUNDNESS_DEFAULT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val context = LocalContext.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    var colorScheme = when {
        dynamicColor && supportsDynamic && useDark -> dynamicDarkColorScheme(context)
        dynamicColor && supportsDynamic && !useDark -> dynamicLightColorScheme(context)
        else -> generateScheme(colorStyle, useDark)
    }

    if (themeMode == ThemeMode.AMOLED) {
        colorScheme = colorScheme.toAmoled()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
            val controller = WindowInsetsControllerCompat(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    val typography = rememberAppTypography(
        useApplicationFont = useApplicationFont,
        weightAxis = fontWeightAxis,
        widthAxis = fontWidthAxis,
        roundnessAxis = fontRoundnessAxis
    )

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = typography,
        shapes = SleepTrackerShapes,
        content = content
    )
}
