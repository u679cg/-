package com.example.kpappercutting.ui.features.creation

import android.graphics.Bitmap
import android.graphics.DashPathEffect
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class FoldAnimationRenderer {
    data class RenderModel(
        val crease: FoldCrease,
        val direction: FoldDirection,
        val foldSideSelected: Boolean,
        val state: FoldInteractionState,
        val paperColor: Color,
        val staticPolygon: List<Offset>,
        val movingPolygon: List<Offset>,
        val mirroredMovingPolygon: List<Offset>,
        val displayBitmap: Bitmap?
    )

    private val creaseGuidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    fun DrawScope.draw(model: RenderModel) {
        drawCreaseGuides(model)

        val progress = when (val state = model.state) {
            FoldInteractionState.Idle,
            FoldInteractionState.ReadyToFold,
            FoldInteractionState.Folded,
            is FoldInteractionState.EditingCrease -> 0f

            is FoldInteractionState.Previewing -> state.progress
            is FoldInteractionState.Folding -> state.progress
        }

        if (progress <= 0f) return

        val staticPath = model.staticPolygon.toComposePath()
        val movingSourcePolygon = densifyPolygon(
            polygon = model.movingPolygon,
            maxSegmentLength = 18.dp.toPx()
        )
        val movingSourcePath = model.movingPolygon.toComposePath()
        val movingFrontPolygon = buildCurledMovingPolygon(
            polygon = movingSourcePolygon,
            crease = model.crease,
            direction = model.direction,
            progress = progress
        )
        val movingFrontPath = movingFrontPolygon.toSmoothComposePath()
        val foldDirection = creaseDirection(model.crease)
        val foldNormal = creaseNormal(model.crease, model.direction)
        val curlPeak = buildCurlPeak(progress)
        val faceSpan = 120.dp.toPx() + curlPeak

        drawPath(
            path = staticPath,
            color = model.paperColor.copy(alpha = 0.08f),
            style = Fill
        )

        drawPath(
            path = movingFrontPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    model.paperColor.blend(Color.White, 0.18f).copy(alpha = 0.96f),
                    model.paperColor.blend(CanvasBackFaceColor, 0.34f).copy(alpha = 0.98f),
                    model.paperColor.blend(Color.Black, 0.14f).copy(alpha = 0.96f)
                ),
                start = model.crease.center - foldNormal * (faceSpan * 0.35f),
                end = model.crease.center + foldNormal * faceSpan
            ),
            style = Fill
        )

        drawPath(
            path = movingFrontPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.20f * progress),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.18f * progress)
                ),
                start = model.crease.center - foldDirection * (model.crease.length * 0.55f),
                end = model.crease.center + foldDirection * (model.crease.length * 0.55f)
            ),
            style = Fill
        )

        drawPath(
            path = movingFrontPath,
            color = Color.White.copy(alpha = 0.08f + 0.12f * progress),
            style = Stroke(width = 1.2.dp.toPx() + progress * 1.1.dp.toPx())
        )
    }

    private fun DrawScope.drawCreaseGuides(model: RenderModel) {
        val direction = creaseDirection(model.crease)
        val start = model.crease.center - direction * (model.crease.length / 2f)
        val end = model.crease.center + direction * (model.crease.length / 2f)
        val rotationHandle = model.crease.center + direction * 72.dp.toPx()

        if (model.foldSideSelected && model.movingPolygon.size >= 3) {
            val selectedSidePath = model.movingPolygon.toComposePath()
            drawPath(
                path = selectedSidePath,
                color = Color(0xFFE4B23C).copy(alpha = 0.16f),
                style = Fill
            )
            drawPath(
                path = selectedSidePath,
                color = Color(0xFFE4B23C).copy(alpha = 0.45f),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        drawIntoCanvas { canvas ->
            val strokeWidth = 2.dp.toPx()
            creaseGuidePaint.color = android.graphics.Color.argb(0xFF, 0xDA, 0xBF, 0xA6)
            creaseGuidePaint.strokeWidth = strokeWidth
            creaseGuidePaint.pathEffect = DashPathEffect(
                floatArrayOf(22.dp.toPx(), 12.dp.toPx()),
                0f
            )
            canvas.nativeCanvas.drawLine(start.x, start.y, end.x, end.y, creaseGuidePaint)
        }
        drawCircle(
            color = Color.White,
            radius = 12.dp.toPx(),
            center = model.crease.center
        )
        drawCircle(
            color = Color(0xFF7F6550),
            radius = 12.dp.toPx(),
            center = model.crease.center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawMoveIcon(
            center = model.crease.center,
            color = Color(0xFF7F6550)
        )
        drawCircle(
            color = Color(0xFFFFF3C4),
            radius = 12.dp.toPx(),
            center = rotationHandle
        )
        drawCircle(
            color = Color(0xFF7F6550),
            radius = 12.dp.toPx(),
            center = rotationHandle,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawRotateIcon(
            center = rotationHandle,
            color = Color(0xFF7F6550)
        )
        drawLine(
            color = Color(0xCC8A6B56),
            start = model.crease.center,
            end = rotationHandle,
            strokeWidth = 1.2.dp.toPx()
        )
    }

    private fun DrawScope.drawMoveIcon(center: Offset, color: Color) {
        val size = 5.5.dp.toPx()
        val arrow = 2.2.dp.toPx()
        val strokeWidth = 1.4.dp.toPx()
        drawLine(color, center - Offset(size, 0f), center + Offset(size, 0f), strokeWidth)
        drawLine(color, center - Offset(0f, size), center + Offset(0f, size), strokeWidth)
        drawLine(color, center - Offset(size, 0f), center - Offset(size - arrow, -arrow), strokeWidth)
        drawLine(color, center - Offset(size, 0f), center - Offset(size - arrow, arrow), strokeWidth)
        drawLine(color, center + Offset(size, 0f), center + Offset(size - arrow, -arrow), strokeWidth)
        drawLine(color, center + Offset(size, 0f), center + Offset(size - arrow, arrow), strokeWidth)
        drawLine(color, center - Offset(0f, size), center - Offset(-arrow, size - arrow), strokeWidth)
        drawLine(color, center - Offset(0f, size), center - Offset(arrow, size - arrow), strokeWidth)
        drawLine(color, center + Offset(0f, size), center + Offset(-arrow, size - arrow), strokeWidth)
        drawLine(color, center + Offset(0f, size), center + Offset(arrow, size - arrow), strokeWidth)
    }

    private fun DrawScope.drawRotateIcon(center: Offset, color: Color) {
        val radius = 5.2.dp.toPx()
        val strokeWidth = 1.5.dp.toPx()
        drawArc(
            color = color,
            startAngle = 30f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = center - Offset(radius, radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = strokeWidth)
        )
        val arrowTip = center + Offset(radius * 0.86f, -radius * 0.5f)
        drawLine(color, arrowTip, arrowTip + Offset(-3.6.dp.toPx(), -0.5.dp.toPx()), strokeWidth)
        drawLine(color, arrowTip, arrowTip + Offset(-1.2.dp.toPx(), 3.2.dp.toPx()), strokeWidth)
    }

    private fun DrawScope.buildCurledMovingPolygon(
        polygon: List<Offset>,
        crease: FoldCrease,
        direction: FoldDirection,
        progress: Float
    ): List<Offset> {
        if (polygon.isEmpty()) return emptyList()
        val easedProgress = fastOutSlowIn(progress)
        val foldDirection = creaseDirection(crease)
        val foldNormal = creaseNormal(crease, direction)
        val localPoints = polygon.map { point ->
            val relative = point - crease.center
            LocalFoldPoint(
                tangent = relative.dot(foldDirection),
                normal = relative.dot(foldNormal)
            )
        }
        val maxDistance = localPoints.maxOfOrNull { it.normal.coerceAtLeast(0f) } ?: 0f
        val maxTangent = localPoints.maxOfOrNull { abs(it.tangent) } ?: 0f
        if (maxDistance <= 0.5f) return polygon

        val curlEnvelope = sin(progress * PI).toFloat().coerceAtLeast(0f)
        val maxCurlLift = 44.dp.toPx() * curlEnvelope
        val maxEdgeBow = 18.dp.toPx() * curlEnvelope

        return localPoints.map { point ->
            val distanceRatio = (point.normal / maxDistance).coerceIn(0f, 1f)
            val tangentRatio = if (maxTangent > 0.5f) {
                (point.tangent / maxTangent).coerceIn(-1f, 1f)
            } else {
                0f
            }
            val localProgress = (
                easedProgress +
                    0.09f * distanceRatio * curlEnvelope -
                    0.12f * (1f - distanceRatio) * curlEnvelope
                ).coerceIn(0f, 1f)
            val reflectedNormal = lerp(point.normal, -point.normal, localProgress)
            val neutralBulge = maxCurlLift * distanceRatio * (1f - distanceRatio)
            val freeEdgePull = maxEdgeBow * distanceRatio * (1f - abs(tangentRatio))
            val compressedTangent = point.tangent * (1f - 0.12f * distanceRatio * curlEnvelope)
            val bentTangent = compressedTangent + (tangentRatio * maxEdgeBow * 0.18f * distanceRatio * curlEnvelope)
            val bentNormal = reflectedNormal + neutralBulge + freeEdgePull
            crease.center + foldDirection * bentTangent + foldNormal * bentNormal
        }
    }

    private fun List<Offset>.toComposePath(): Path {
        val path = Path()
        if (isEmpty()) return path
        val first = first()
        path.moveTo(first.x, first.y)
        drop(1).forEach { point ->
            path.lineTo(point.x, point.y)
        }
        path.close()
        return path
    }

    private fun List<Offset>.toSmoothComposePath(): Path {
        val path = Path()
        if (isEmpty()) return path
        if (size <= 2) return toComposePath()
        path.moveTo(first().x, first().y)
        for (index in indices) {
            val current = this[index]
            val next = this[(index + 1) % size]
            val midpoint = midpoint(current, next)
            path.quadraticTo(current.x, current.y, midpoint.x, midpoint.y)
        }
        path.close()
        return path
    }

    private fun DrawScope.densifyPolygon(
        polygon: List<Offset>,
        maxSegmentLength: Float
    ): List<Offset> {
        if (polygon.size < 2) return polygon
        val result = mutableListOf<Offset>()
        polygon.forEachIndexed { index, start ->
            val end = polygon[(index + 1) % polygon.size]
            result += start
            val distance = (end - start).magnitude()
            val steps = max(1, (distance / maxSegmentLength).toInt())
            for (step in 1 until steps) {
                val t = step / steps.toFloat()
                result += Offset(
                    x = lerp(start.x, end.x, t),
                    y = lerp(start.y, end.y, t)
                )
            }
        }
        return result
    }

    private fun buildCurlPeak(progress: Float): Float {
        return 46f * sin(progress * PI).toFloat().coerceAtLeast(0f)
    }

    private fun creaseDirection(crease: FoldCrease): Offset {
        return Offset(
            x = cos(crease.angleRad),
            y = sin(crease.angleRad)
        )
    }

    private fun creaseNormal(crease: FoldCrease, direction: FoldDirection): Offset {
        val sign = direction.multiplier()
        return Offset(
            x = -sin(crease.angleRad) * sign,
            y = cos(crease.angleRad) * sign
        )
    }

    private operator fun Offset.times(scale: Float): Offset {
        return Offset(x = x * scale, y = y * scale)
    }

    private fun Offset.dot(other: Offset): Float {
        return x * other.x + y * other.y
    }

    private fun Offset.magnitude(): Float {
        return kotlin.math.sqrt(x * x + y * y)
    }

    private fun midpoint(a: Offset, b: Offset): Offset {
        return Offset(
            x = (a.x + b.x) / 2f,
            y = (a.y + b.y) / 2f
        )
    }

    private fun lerp(start: Float, end: Float, fraction: Float): Float {
        return start + (end - start) * fraction
    }

    private fun fastOutSlowIn(value: Float): Float {
        val t = value.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun Color.blend(other: Color, fraction: Float): Color {
        val t = fraction.coerceIn(0f, 1f)
        return Color(
            red = lerp(red, other.red, t),
            green = lerp(green, other.green, t),
            blue = lerp(blue, other.blue, t),
            alpha = lerp(alpha, other.alpha, t)
        )
    }

    private companion object {
        val CanvasBackFaceColor = Color(0xFFFDF8F2)
    }

    private data class LocalFoldPoint(
        val tangent: Float,
        val normal: Float
    )
}
