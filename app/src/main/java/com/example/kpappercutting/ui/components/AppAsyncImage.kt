package com.example.kpappercutting.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter

@Composable
fun AppAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    alpha: Float = DefaultAlpha,
    colorFilter: ColorFilter? = null,
    error: Painter? = null
) {
    val hasModel = model != null && (model !is String || model.isNotBlank())
    val painter = rememberAsyncImagePainter(model = model)
    val state = painter.state
    val showError = state is AsyncImagePainter.State.Error && error != null
    val showImage = state is AsyncImagePainter.State.Success || showError
    val displayPainter: Painter = if (showError) error ?: painter else painter
    val imageAlpha by animateFloatAsState(
        targetValue = if (showImage) alpha else 0f,
        animationSpec = tween(durationMillis = 260, easing = LinearEasing),
        label = "app_image_fade_in"
    )

    Box(modifier = modifier) {
        if (!showImage && hasModel) {
            ImageLoadingShimmer(modifier = Modifier.fillMaxSize())
        }
        Image(
            painter = displayPainter,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .alpha(imageAlpha),
            alignment = alignment,
            contentScale = contentScale,
            colorFilter = colorFilter
        )
    }
}

@Composable
fun ImageLoadingShimmer(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "app_image_shimmer")
    val progress by transition.animateFloat(
        initialValue = -0.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "app_image_shimmer_progress"
    )

    BoxWithConstraints(
        modifier = modifier.background(Color(0xFFF5EDE2))
    ) {
        val width = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val height = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val sweep = maxOf(width, height) * 0.75f
        val start = Offset(
            x = width * progress - sweep,
            y = height * progress - sweep
        )
        val end = Offset(
            x = width * progress + sweep,
            y = height * progress + sweep
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x33E8B84A),
                            Color(0x4DDC6A5A),
                            Color(0x33FFF3C4),
                            Color.Transparent
                        ),
                        start = start,
                        end = end
                    )
                )
        )
    }
}
