@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sleeptracker.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AppContainerShape = RoundedCornerShape(34.dp)

val SleepTrackerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    largeIncreased = RoundedCornerShape(30.dp),
    extraLarge = AppContainerShape,
)

val PillShape = RoundedCornerShape(50)

/** Shared outer corners and compact inner corners for expressive grouped containers. */
object GroupedItemShapes {
    val Single = AppContainerShape
    val Top = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    val Middle = RoundedCornerShape(6.dp)
    val Bottom = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 34.dp, bottomEnd = 34.dp)

    fun forIndex(index: Int, count: Int): RoundedCornerShape = when {
        count <= 1 -> Single
        index == 0 -> Top
        index == count - 1 -> Bottom
        else -> Middle
    }
}
