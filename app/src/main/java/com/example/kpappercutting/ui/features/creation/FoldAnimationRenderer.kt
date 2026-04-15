package com.example.kpappercutting.ui.features.creation

import android.graphics.Bitmap
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

class FoldAnimationRenderer {
    data class RenderModel(
        val crease: FoldCrease,
        val direction: FoldDirection,
        val state: FoldInteractionState,
        val paperColor: Color,
        val staticPolygon: List<Offset>,
        val movingPolygon: List<Offset>,
        val mirroredMovingPolygon: List<Offset>,
        val displayBitmap: Bitmap?
    )

    private val movingSidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = true
        isDither = true
    }

    private val backFacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = true
        isDither = true
    }

    private val creaseGuidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val bitmapMatrix = Matrix()
    private val reflectionMatrix = Matrix()
    private val identityMatrix = Matrix()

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
        val movingWarp = creaseNormal(model.crease, model.direction) * buildFoldWarp(
            progress = progress,
            direction = model.direction
        )
        val movingFrontPolygon = interpolatePolygon(
            from = model.movingPolygon,
            to = model.mirroredMovingPolygon,
            progress = progress
        ).offsetBy(movingWarp)
        val movingFrontPath = movingFrontPolygon.toComposePath()
        val movingBackPath = movingFrontPolygon.toComposePath()

        drawPath(
            path = staticPath,
            color = model.paperColor.copy(alpha = 0.12f),
            style = Fill
        )

        drawPath(
            path = movingBackPath,
            color = CanvasBackFaceColor.copy(
                alpha = (0.42f + 0.4f * progress).coerceIn(0f, 1f)
            ),
            style = Fill
        )

        model.displayBitmap?.let { bitmap ->
            drawIntoCanvas { canvas ->
                val staticClip = model.staticPolygon.toAndroidPath()
                val movingClip = model.movingPolygon.toAndroidPath()
                val interpolatedMatrix = buildInterpolatedFoldMatrix(
                    crease = model.crease,
                    progress = progress,
                    normalWarp = movingWarp
                )

                canvas.nativeCanvas.save()
                canvas.nativeCanvas.clipPath(staticClip)
                canvas.nativeCanvas.drawBitmap(bitmap, 0f, 0f, movingSidePaint)
                canvas.nativeCanvas.restore()

                canvas.nativeCanvas.save()
                canvas.nativeCanvas.concat(interpolatedMatrix)
                canvas.nativeCanvas.clipPath(movingClip)
                canvas.nativeCanvas.drawBitmap(bitmap, 0f, 0f, movingSidePaint)
                canvas.nativeCanvas.restore()
            }
        }

        val shadowWidth = (12.dp.toPx() + 24.dp.toPx() * progress)
        val normal = creaseNormal(model.crease, model.direction)
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.24f * progress),
                    Color.Black.copy(alpha = 0.08f * progress),
                    Color.Transparent
                ),
                start = model.crease.center,
                end = model.crease.center + normal * shadowWidth
            ),
            start = model.crease.center - creaseDirection(model.crease) * (model.crease.length / 2f),
            end = model.crease.center + creaseDirection(model.crease) * (model.crease.length / 2f),
            strokeWidth = shadowWidth
        )
    }

    private fun DrawScope.drawCreaseGuides(model: RenderModel) {
        val direction = creaseDirection(model.crease)
        val normal = creaseNormal(model.crease, model.direction)
        val start = model.crease.center - direction * (model.crease.length / 2f)
        val end = model.crease.center + direction * (model.crease.length / 2f)
        val rotationHandle = model.crease.center + direction * (model.crease.length * 0.32f)
        val hintPoint = model.crease.center + normal * 54.dp.toPx()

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
            radius = 10.dp.toPx(),
            center = model.crease.center
        )
        drawCircle(
            color = Color(0xFF7F6550),
            radius = 10.dp.toPx(),
            center = model.crease.center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = Color(0xFFFFF3C4),
            radius = 11.dp.toPx(),
            center = rotationHandle
        )
        drawCircle(
            color = Color(0xFF7F6550),
            radius = 11.dp.toPx(),
            center = rotationHandle,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawLine(
            color = Color(0xCC8A6B56),
            start = model.crease.center,
            end = rotationHandle,
            strokeWidth = 1.2.dp.toPx()
        )
        drawLine(
            color = Color(0xCC8A6B56),
            start = model.crease.center,
            end = hintPoint,
            strokeWidth = 2.dp.toPx()
        )
        drawCircle(
            color = Color(0xCC8A6B56),
            radius = 4.dp.toPx(),
            center = hintPoint
        )
    }

    private fun interpolatePolygon(
        from: List<Offset>,
        to: List<Offset>,
        progress: Float
    ): List<Offset> {
        val count = minOf(from.size, to.size)
        if (count == 0) return emptyList()
        return List(count) { index ->
            val start = from[index]
            val end = to[index]
            Offset(
                x = start.x + (end.x - start.x) * progress,
                y = start.y + (end.y - start.y) * progress
            )
        }
    }

    private fun DrawScope.buildFoldWarp(progress: Float, direction: FoldDirection): Float {
        val previewEnvelope = 1f - kotlin.math.abs(progress - 0.5f) * 2f
        return 18.dp.toPx() * previewEnvelope * direction.multiplier()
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

    private fun List<Offset>.toAndroidPath(): AndroidPath {
        val path = AndroidPath()
        if (isEmpty()) return path
        val first = first()
        path.moveTo(first.x, first.y)
        drop(1).forEach { point ->
            path.lineTo(point.x, point.y)
        }
        path.close()
        return path
    }

    private fun buildInterpolatedFoldMatrix(
        crease: FoldCrease,
        progress: Float,
        normalWarp: Offset
    ): Matrix {
        identityMatrix.reset()
        reflectionMatrix.reset()
        val angleDeg = Math.toDegrees(crease.angleRad.toDouble()).toFloat()
        reflectionMatrix.postTranslate(-crease.center.x, -crease.center.y)
        reflectionMatrix.postRotate(-angleDeg)
        reflectionMatrix.postScale(1f, -1f)
        reflectionMatrix.postRotate(angleDeg)
        reflectionMatrix.postTranslate(crease.center.x, crease.center.y)

        val identityValues = FloatArray(9)
        val reflectionValues = FloatArray(9)
        val blendedValues = FloatArray(9)
        identityMatrix.getValues(identityValues)
        reflectionMatrix.getValues(reflectionValues)
        for (index in blendedValues.indices) {
            blendedValues[index] = identityValues[index] +
                (reflectionValues[index] - identityValues[index]) * progress
        }
        blendedValues[Matrix.MTRANS_X] += normalWarp.x
        blendedValues[Matrix.MTRANS_Y] += normalWarp.y
        bitmapMatrix.setValues(blendedValues)
        return bitmapMatrix
    }

    private fun List<Offset>.offsetBy(offset: Offset): List<Offset> {
        return map { point -> point + offset }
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

    private companion object {
        val CanvasBackFaceColor = Color(0xFFFDF8F2)
    }
}
