package com.example.kpappercutting.ui.features.creation

import androidx.compose.ui.geometry.Offset
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.round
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
        newCenter: Offset,
        snapDistance: Float
    ): FoldCrease {
        val halfWidth = snapshot.paperWidth / 2f
        val halfHeight = snapshot.paperHeight / 2f
        val boundedCenter = Offset(
            x = newCenter.x.coerceIn(snapshot.center.x - halfWidth, snapshot.center.x + halfWidth),
            y = newCenter.y.coerceIn(snapshot.center.y - halfHeight, snapshot.center.y + halfHeight)
        )
        return crease.copy(
            center = snapCenterToPaperGuides(
                center = boundedCenter,
                snapshot = snapshot,
                snapDistance = snapDistance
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

    private fun snappedAngle(rawAngle: Float): Float {
        val normalized = normalizeAngle(rawAngle)
        val snapStep = (Math.PI / 12.0).toFloat()
        return normalizeAngle(round(normalized / snapStep) * snapStep)
    }

    private fun snapCenterToPaperGuides(
        center: Offset,
        snapshot: PaperCanvasSnapshot,
        snapDistance: Float
    ): Offset {
        if (snapDistance <= 0f) return center
        val xCandidates = buildSnapCoordinates(snapshot.paperLeft, snapshot.paperRight)
        val yCandidates = buildSnapCoordinates(snapshot.paperTop, snapshot.paperBottom)
        return Offset(
            x = snapCoordinate(center.x, xCandidates, snapDistance),
            y = snapCoordinate(center.y, yCandidates, snapDistance)
        )
    }

    private fun buildSnapCoordinates(start: Float, end: Float): List<Float> {
        val span = end - start
        if (span <= 0f) return listOf(start)
        return SnapDivisors
            .flatMap { divisor ->
                (0..divisor).map { index ->
                    start + span * (index.toFloat() / divisor.toFloat())
                }
            }
            .distinctBy { value -> (value * 100f).toInt() }
            .sorted()
    }

    private fun snapCoordinate(value: Float, candidates: List<Float>, snapDistance: Float): Float {
        val nearest = candidates.minByOrNull { candidate ->
            kotlin.math.abs(candidate - value)
        } ?: return value
        return if (kotlin.math.abs(nearest - value) <= snapDistance) nearest else value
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

    private companion object {
        val SnapDivisors = listOf(1, 2, 3, 4, 5, 6)
    }
}
