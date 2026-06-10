package com.example.kpappercutting.ui.features.creation

import androidx.compose.ui.geometry.Offset
import com.example.kpappercutting.data.model.PaperShape
import kotlin.math.cos
import kotlin.math.sin

class PaperGeometryEngine {
    data class FoldGeometryResult(
        val staticPolygon: List<Offset>,
        val movingPolygon: List<Offset>,
        val mirroredMovingPolygon: List<Offset>
    )

    fun buildPaperPolygon(snapshot: PaperCanvasSnapshot): List<Offset> {
        return when (snapshot.selectedShape) {
            PaperShape.SQUARE -> listOf(
                Offset(snapshot.paperLeft, snapshot.paperTop),
                Offset(snapshot.paperRight, snapshot.paperTop),
                Offset(snapshot.paperRight, snapshot.paperBottom),
                Offset(snapshot.paperLeft, snapshot.paperBottom)
            )

            PaperShape.CIRCLE -> buildCirclePolygon(snapshot)
        }
    }

    fun resolveFoldGeometry(
        snapshot: PaperCanvasSnapshot,
        crease: FoldCrease,
        direction: FoldDirection
    ): FoldGeometryResult {
        return resolveFoldGeometry(
            polygon = buildPaperPolygon(snapshot),
            crease = crease,
            direction = direction
        )
    }

    fun resolveFoldGeometry(
        polygon: List<Offset>,
        crease: FoldCrease,
        direction: FoldDirection
    ): FoldGeometryResult {
        val line = crease.asLineEquation()
        val movingPolygon = clipPolygon(
            polygon = polygon,
            keepPositiveSide = direction == FoldDirection.POSITIVE_NORMAL,
            line = line
        )
        val staticPolygon = clipPolygon(
            polygon = polygon,
            keepPositiveSide = direction != FoldDirection.POSITIVE_NORMAL,
            line = line
        )
        val mirrored = movingPolygon.map { point -> reflectPointAcrossCrease(point, crease) }
        return FoldGeometryResult(
            staticPolygon = staticPolygon,
            movingPolygon = movingPolygon,
            mirroredMovingPolygon = mirrored
        )
    }

    private fun buildCirclePolygon(snapshot: PaperCanvasSnapshot): List<Offset> {
        val radiusX = snapshot.paperWidth / 2f
        val radiusY = snapshot.paperHeight / 2f
        return List(48) { index ->
            val angle = (index.toFloat() / 48f) * (Math.PI * 2f).toFloat()
            Offset(
                x = snapshot.center.x + cos(angle) * radiusX,
                y = snapshot.center.y + sin(angle) * radiusY
            )
        }
    }

    private fun clipPolygon(
        polygon: List<Offset>,
        keepPositiveSide: Boolean,
        line: LineEquation
    ): List<Offset> {
        if (polygon.isEmpty()) return emptyList()
        val result = mutableListOf<Offset>()
        polygon.indices.forEach { index ->
            val current = polygon[index]
            val previous = polygon[(index - 1 + polygon.size) % polygon.size]
            val currentInside = line.isInside(current, keepPositiveSide)
            val previousInside = line.isInside(previous, keepPositiveSide)

            if (currentInside != previousInside) {
                intersectSegmentWithLine(previous, current, line)?.let(result::add)
            }
            if (currentInside) {
                result += current
            }
        }
        return dedupePolygon(result)
    }

    private fun intersectSegmentWithLine(
        start: Offset,
        end: Offset,
        line: LineEquation
    ): Offset? {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val denominator = line.a * dx + line.b * dy
        if (kotlin.math.abs(denominator) < 1e-4f) return null
        val t = -(line.a * start.x + line.b * start.y + line.c) / denominator
        if (t !in 0f..1f) return null
        return Offset(
            x = start.x + dx * t,
            y = start.y + dy * t
        )
    }

    private fun dedupePolygon(points: List<Offset>): List<Offset> {
        if (points.isEmpty()) return points
        val result = mutableListOf<Offset>()
        points.forEach { point ->
            val last = result.lastOrNull()
            if (last == null || distanceSquared(last, point) > 1f) {
                result += point
            }
        }
        if (result.size > 1 && distanceSquared(result.first(), result.last()) <= 1f) {
            result.removeAt(result.lastIndex)
        }
        return result
    }

    private fun distanceSquared(a: Offset, b: Offset): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return dx * dx + dy * dy
    }

    private fun reflectPointAcrossCrease(point: Offset, crease: FoldCrease): Offset {
        val line = crease.asLineEquation()
        val scale = (line.a * point.x + line.b * point.y + line.c) / (line.a * line.a + line.b * line.b)
        return Offset(
            x = point.x - 2f * line.a * scale,
            y = point.y - 2f * line.b * scale
        )
    }

    private data class LineEquation(
        val a: Float,
        val b: Float,
        val c: Float
    ) {
        fun isInside(point: Offset, keepPositiveSide: Boolean): Boolean {
            val signedDistance = a * point.x + b * point.y + c
            return if (keepPositiveSide) {
                signedDistance >= -1e-3f
            } else {
                signedDistance <= 1e-3f
            }
        }
    }

    private fun FoldCrease.asLineEquation(): LineEquation {
        val directionX = cos(angleRad)
        val directionY = sin(angleRad)
        val normalX = -directionY
        val normalY = directionX
        return LineEquation(
            a = normalX,
            b = normalY,
            c = -(normalX * center.x + normalY * center.y)
        )
    }
}
