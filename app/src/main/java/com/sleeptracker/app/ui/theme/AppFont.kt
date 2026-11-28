package com.sleeptracker.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.sleeptracker.app.R
import kotlin.math.roundToInt

/**
 * Google Sans Flex variation-axis ranges from the shipped font's `fvar` table.
 */
object GoogleSansFlexAxes {
    val WEIGHT_RANGE = 1f..1000f
    val WIDTH_RANGE = 25f..151f
    val ROUNDNESS_RANGE = 0f..100f

    const val WEIGHT_DEFAULT = 450f
    const val WIDTH_DEFAULT = 100f
    const val ROUNDNESS_DEFAULT = 75f

    const val WEIGHT_MAX = 1000f
    const val WIDTH_MAX = 151f
    const val ROUNDNESS_MAX = 100f

    private const val NEUTRAL_WEIGHT = 400f

    fun resolveWeight(styleWeight: FontWeight, weightAxis: Float): Int {
        val delta = styleWeight.weight - NEUTRAL_WEIGHT
        return (weightAxis + delta).roundToInt().coerceIn(1, 1000)
    }
}

@OptIn(ExperimentalTextApi::class)
private fun buildGoogleSansFlexFamily(
    weightAxis: Float,
    widthAxis: Float,
    roundnessAxis: Float,
    isHeader: Boolean
): FontFamily {
    val weights = listOf(
        FontWeight.Thin, FontWeight.ExtraLight, FontWeight.Light, FontWeight.Normal,
        FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold, FontWeight.Black
    )
    val resolvedRoundness = if (isHeader) {
        (roundnessAxis + 20f).coerceIn(GoogleSansFlexAxes.ROUNDNESS_RANGE)
    } else {
        roundnessAxis.coerceIn(GoogleSansFlexAxes.ROUNDNESS_RANGE)
    }
    return FontFamily(
        weights.map { w ->
            val resolvedWeight = if (isHeader) {
                (GoogleSansFlexAxes.resolveWeight(w, weightAxis) + 80).coerceIn(1, 1000)
            } else {
                GoogleSansFlexAxes.resolveWeight(w, weightAxis)
            }
            val resolvedWidth = widthAxis.coerceIn(GoogleSansFlexAxes.WIDTH_RANGE)
            Font(
                resId = R.font.google_sans_flex,
                weight = w,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(resolvedWeight),
                    FontVariation.width(resolvedWidth),
                    FontVariation.Setting("ROND", resolvedRoundness),
                    FontVariation.Setting("opsz", if (isHeader) 32f else 16f)
                )
            )
        }
    )
}

@Composable
fun rememberAppTypography(
    useApplicationFont: Boolean,
    weightAxis: Float,
    widthAxis: Float,
    roundnessAxis: Float
): Typography = remember(useApplicationFont, weightAxis, widthAxis, roundnessAxis) {
    if (!useApplicationFont) {
        SleepTrackerTypography
    } else {
        val bodyFamily = buildGoogleSansFlexFamily(weightAxis, widthAxis, roundnessAxis, isHeader = false)
        val headerFamily = buildGoogleSansFlexFamily(weightAxis, widthAxis, roundnessAxis, isHeader = true)

        fun TextStyle.withGoogleSansFlex(isHeader: Boolean = false): TextStyle = copy(
            fontFamily = if (isHeader) headerFamily else bodyFamily,
            lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified,
            lineHeightStyle = null
        )
        with(SleepTrackerTypography) {
            copy(
                displayLarge = displayLarge.withGoogleSansFlex(isHeader = true),
                displayMedium = displayMedium.withGoogleSansFlex(isHeader = true),
                displaySmall = displaySmall.withGoogleSansFlex(isHeader = true),
                headlineLarge = headlineLarge.withGoogleSansFlex(isHeader = true),
                headlineMedium = headlineMedium.withGoogleSansFlex(isHeader = true),
                headlineSmall = headlineSmall.withGoogleSansFlex(isHeader = true),
                titleLarge = titleLarge.withGoogleSansFlex(isHeader = true),
                titleMedium = titleMedium.withGoogleSansFlex(isHeader = true),
                titleSmall = titleSmall.withGoogleSansFlex(isHeader = false),
                bodyLarge = bodyLarge.withGoogleSansFlex(isHeader = false),
                bodyMedium = bodyMedium.withGoogleSansFlex(isHeader = false),
                bodySmall = bodySmall.withGoogleSansFlex(isHeader = false),
                labelLarge = labelLarge.withGoogleSansFlex(isHeader = false),
                labelMedium = labelMedium.withGoogleSansFlex(isHeader = false),
                labelSmall = labelSmall.withGoogleSansFlex(isHeader = false)
            )
        }
    }
}
