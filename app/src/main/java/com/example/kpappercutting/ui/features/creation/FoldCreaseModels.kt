package com.example.kpappercutting.ui.features.creation

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI

data class FoldCrease(
    val center: Offset,
    val angleRad: Float,
    val length: Float
)

enum class FoldDirection {
    POSITIVE_NORMAL,
    NEGATIVE_NORMAL;

    fun multiplier(): Float = if (this == POSITIVE_NORMAL) 1f else -1f

    fun toggled(): FoldDirection {
        return if (this == POSITIVE_NORMAL) NEGATIVE_NORMAL else POSITIVE_NORMAL
    }
}

enum class CreaseHandle {
    CENTER,
    ROTATION
}

sealed interface FoldInteractionState {
    data object Idle : FoldInteractionState
    data class EditingCrease(
        val activeHandle: CreaseHandle? = null
    ) : FoldInteractionState
    data object ReadyToFold : FoldInteractionState
    data class Previewing(val progress: Float) : FoldInteractionState
    data class Folding(val progress: Float) : FoldInteractionState
    data object Folded : FoldInteractionState
}

data class FoldSensorConfig(
    val previewTiltDegrees: Float = 8f,
    val completeTiltDegrees: Float = 36f,
    val lowPassAlpha: Float = 0.16f,
    val neutralToleranceDegrees: Float = 3f,
    val settleProgressEpsilon: Float = 0.02f
)

data class FoldPreviewSnapshot(
    val crease: FoldCrease,
    val direction: FoldDirection,
    val state: FoldInteractionState
) {
    val progress: Float
        get() = when (state) {
            FoldInteractionState.Idle,
            FoldInteractionState.ReadyToFold,
            is FoldInteractionState.EditingCrease,
            FoldInteractionState.Folded -> 0f

            is FoldInteractionState.Previewing -> state.progress
            is FoldInteractionState.Folding -> state.progress
        }
}

data class PaperCanvasSnapshot(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val selectedShape: com.example.kpappercutting.data.model.PaperShape,
    val paperColor: Int,
    val isFolded: Boolean,
    val paperLeft: Float,
    val paperTop: Float,
    val paperRight: Float,
    val paperBottom: Float
) {
    val center: Offset
        get() = Offset(
            x = (paperLeft + paperRight) / 2f,
            y = (paperTop + paperBottom) / 2f
        )

    val paperWidth: Float
        get() = paperRight - paperLeft

    val paperHeight: Float
        get() = paperBottom - paperTop
}

internal val FoldSnapAnglesRad: List<Float> = listOf(
    0f,
    (PI / 8f).toFloat(),
    (PI / 4f).toFloat(),
    (PI / 2f).toFloat(),
    (3f * PI / 4f).toFloat(),
    PI.toFloat()
)
