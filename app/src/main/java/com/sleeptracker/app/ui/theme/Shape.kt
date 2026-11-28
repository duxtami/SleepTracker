@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sleeptracker.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val SleepTrackerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    largeIncreased = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

val PillShape = RoundedCornerShape(50)

/** Expressive grouped list item corner shapes (LastTrack grouped card pattern). */
object GroupedItemShapes {
    val Single = RoundedCornerShape(22.dp)
    val Top = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    val Middle = RoundedCornerShape(6.dp)
    val Bottom = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 22.dp, bottomEnd = 22.dp)

    fun forIndex(index: Int, count: Int): RoundedCornerShape = when {
        count <= 1 -> Single
        index == 0 -> Top
        index == count - 1 -> Bottom
        else -> Middle
    }
}
