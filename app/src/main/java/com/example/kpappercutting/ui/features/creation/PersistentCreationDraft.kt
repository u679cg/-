package com.example.kpappercutting.ui.features.creation

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Path
import android.graphics.PathMeasure
import android.util.Base64
import androidx.compose.ui.geometry.Offset
import com.example.kpappercutting.data.model.PaperShape
import java.io.ByteArrayOutputStream

data class PersistentCreationDraft(
    val version: Int = 1,
    val canvasWidth: Int = 0,
    val canvasHeight: Int = 0,
    val selectedShape: PaperShape = PaperShape.CIRCLE,
    val selectedTool: EditTool = EditTool.SCISSORS,
    val selectedEraserSize: EraserSize = EraserSize.MEDIUM,
    val selectedPaperColor: Int = CreationPaperDefaults.DEFAULT_PAPER_COLOR,
    val foldMode: FoldMode = FoldMode.SIX_PART,
    val foldType: FoldType? = null,
    val selectedCanvasMode: CanvasMode = CanvasMode.SECTOR,
    val continuousFoldLayerCount: Int? = null,
    val isFolded: Boolean = false,
    val mainPath: PersistentPath = PersistentPath(),
    val sketchBitmapPngBase64: String? = null,
    val preFoldPaperPath: PersistentPath? = null,
    val preFoldSketchBitmapPngBase64: String? = null,
    val foldedBasePath: PersistentPath? = null,
    val foldedBaseSketchBitmapPngBase64: String? = null,
    val manualFoldedPath: PersistentPath? = null,
    val manualUnfoldedPath: PersistentPath? = null,
    val manualUnfoldedSketchBitmapPngBase64: String? = null,
    val manualCrease: PersistentFoldCrease? = null,
    val manualFoldedCompositeBitmapPngBase64: String? = null,
    val manualFoldStack: List<PersistentManualCreaseFoldRecord> = emptyList(),
    val manualFoldActiveCount: Int = 0
)

data class PersistentManualCreaseFoldRecord(
    val foldedPath: PersistentPath = PersistentPath(),
    val unfoldedPath: PersistentPath = PersistentPath(),
    val unfoldedSketchBitmapPngBase64: String? = null,
    val crease: PersistentFoldCrease = PersistentFoldCrease(),
    val direction: FoldDirection = FoldDirection.POSITIVE_NORMAL,
    val foldedCompositeBitmapPngBase64: String? = null
)

data class PersistentFoldCrease(
    val centerX: Float = 0f,
    val centerY: Float = 0f,
    val angleRad: Float = 0f,
    val length: Float = 0f
) {
    fun toFoldCrease(): FoldCrease = FoldCrease(
        center = Offset(centerX, centerY),
        angleRad = angleRad,
        length = length
    )

    companion object {
        fun from(crease: FoldCrease): PersistentFoldCrease = PersistentFoldCrease(
            centerX = crease.center.x,
            centerY = crease.center.y,
            angleRad = crease.angleRad,
            length = crease.length
        )
    }
}

data class PersistentPath(
    val points: List<PersistentPoint> = emptyList(),
    val contours: List<List<PersistentPoint>> = emptyList(),
    val closed: Boolean = true
) {
    fun toPath(): Path {
        val path = Path()
        val resolvedContours = contours.ifEmpty { listOf(points).filter { it.isNotEmpty() } }
        resolvedContours.forEach { contour ->
            val first = contour.firstOrNull() ?: return@forEach
            path.moveTo(first.x, first.y)
            contour.drop(1).forEach { point ->
                path.lineTo(point.x, point.y)
            }
            if (closed) {
                path.close()
            }
        }
        return path
    }

    companion object {
        fun from(path: Path?, acceptableError: Float = 0.5f): PersistentPath? {
            if (path == null || path.isEmpty) return null
            val contours = mutableListOf<MutableList<PersistentPoint>>()

            val measure = PathMeasure(path, false)
            do {
                if (measure.length <= 0f) continue
                val contourPath = Path()
                measure.getSegment(0f, measure.length, contourPath, true)
                contours += contoursFromApproximation(contourPath.approximate(acceptableError))
            } while (measure.nextContour())

            if (contours.isEmpty()) {
                contours += contoursFromApproximation(path.approximate(acceptableError))
            }

            return PersistentPath(
                points = contours.firstOrNull().orEmpty(),
                contours = contours
            )
        }

        private fun contoursFromApproximation(
            approximation: FloatArray
        ): List<MutableList<PersistentPoint>> {
            val contours = mutableListOf<MutableList<PersistentPoint>>()
            var currentContour = mutableListOf<PersistentPoint>()
            var index = 0
            var previous: PersistentPoint? = null
            var previousFraction = -1f
            while (index <= approximation.lastIndex - 2) {
                val fraction = approximation[index]
                val point = PersistentPoint(
                    x = approximation[index + 1],
                    y = approximation[index + 2]
                )
                val isNewContour = previous != null &&
                    fraction <= previousFraction &&
                    (previous.x != point.x || previous.y != point.y)
                if (isNewContour && currentContour.isNotEmpty()) {
                    contours += currentContour
                    currentContour = mutableListOf()
                    previous = null
                }
                if (previous == null || previous.x != point.x || previous.y != point.y) {
                    currentContour += point
                }
                previous = point
                previousFraction = fraction
                index += 3
            }
            if (currentContour.isNotEmpty()) {
                contours += currentContour
            }
            return contours
        }
    }
}

data class PersistentPoint(
    val x: Float = 0f,
    val y: Float = 0f
)

fun Bitmap?.toPngBase64(): String? {
    val bitmap = this ?: return null
    val output = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
    return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
}

fun String?.toBitmapOrNull(): Bitmap? {
    if (this.isNullOrBlank()) return null
    return runCatching {
        val bytes = Base64.decode(this, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?.copy(Bitmap.Config.ARGB_8888, true)
    }.getOrNull()
}
