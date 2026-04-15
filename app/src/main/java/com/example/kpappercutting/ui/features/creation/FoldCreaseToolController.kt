package com.example.kpappercutting.ui.features.creation

import androidx.compose.ui.geometry.Offset
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

class FoldCreaseToolController {
    fun createDefaultCrease(snapshot: PaperCanvasSnapshot): FoldCrease {
        // Use a line longer than the paper diagonal so the crease guide still feels continuous
        // after rotation and while the user is dragging it near the paper edge.
        val diagonal = hypot(snapshot.paperWidth.toDouble(), snapshot.paperHeight.toDouble()).toFloat()
        val length = diagonal * 1.8f
        return FoldCrease(
            center = snapshot.center,
            angleRad = 0f,
            length = length
        )
    }

    fun moveCrease(
        crease: FoldCrease,
        snapshot: PaperCanvasSnapshot,
        newCenter: Offset
    ): FoldCrease {
        val halfWidth = snapshot.paperWidth / 2f
        val halfHeight = snapshot.paperHeight / 2f
        return crease.copy(
            center = Offset(
                x = newCenter.x.coerceIn(snapshot.center.x - halfWidth, snapshot.center.x + halfWidth),
                y = newCenter.y.coerceIn(snapshot.center.y - halfHeight, snapshot.center.y + halfHeight)
            )
        )
    }

    fun rotateCrease(
        crease: FoldCrease,
        pointerCanvasPosition: Offset
    ): FoldCrease {
        val rawAngle = atan2(
            pointerCanvasPosition.y - crease.center.y,
            pointerCanvasPosition.x - crease.center.x
        )
        return crease.copy(angleRad = snappedAngle(rawAngle))
    }

    fun rotationHandlePosition(crease: FoldCrease): Offset {
        val radius = crease.length * 0.32f
        return Offset(
            x = crease.center.x + cos(crease.angleRad) * radius,
            y = crease.center.y + sin(crease.angleRad) * radius
        )
    }

    private fun snappedAngle(rawAngle: Float): Float {
        val normalized = normalizeAngle(rawAngle)
        val candidates = buildList {
            FoldSnapAnglesRad.forEach { base ->
                add(base)
                add(normalizeAngle(base + Math.PI.toFloat()))
            }
        }
        return candidates.minBy { candidate ->
            angularDistance(candidate, normalized)
        }
    }

    private fun normalizeAngle(angle: Float): Float {
        var normalized = angle
        while (normalized < 0f) normalized += (Math.PI * 2f).toFloat()
        while (normalized >= (Math.PI * 2f).toFloat()) normalized -= (Math.PI * 2f).toFloat()
        return normalized
    }

    private fun angularDistance(a: Float, b: Float): Float {
        val diff = kotlin.math.abs(a - b)
        return min(diff, (Math.PI * 2f).toFloat() - diff)
    }
}
