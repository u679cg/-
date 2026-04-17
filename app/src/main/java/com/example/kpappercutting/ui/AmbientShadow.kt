package com.example.kpappercutting.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.ambientShadow(
    elevation: Dp,
    shape: Shape,
    clip: Boolean = false,
    ambientColor: Color = ambientShadowColorFor(elevation),
    spotColor: Color = Color.Transparent
): Modifier {
    if (elevation.value <= 0f) return this

    return graphicsLayer {
        this.shape = shape
        this.clip = clip
        shadowElevation = elevation.toPx()
        ambientShadowColor = ambientColor
        spotShadowColor = spotColor
    }
}

private fun ambientShadowColorFor(elevation: Dp): Color {
    val alpha = when {
        elevation <= 2.dp -> 0.22f
        elevation <= 4.dp -> 0.26f
        elevation <= 8.dp -> 0.32f
        elevation <= 14.dp -> 0.38f
        else -> 0.44f
    }
    return Color.Black.copy(alpha = alpha)
}
