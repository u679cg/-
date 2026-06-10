package com.example.kpappercutting.data.draft

import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.PathMeasure
import androidx.compose.ui.geometry.Offset
import com.example.kpappercutting.data.model.PaperShape
import com.example.kpappercutting.ui.features.creation.CanvasMode
import com.example.kpappercutting.ui.features.creation.FoldCrease
import com.example.kpappercutting.ui.features.creation.FoldDirection
import com.example.kpappercutting.ui.features.creation.FoldMode

data class PaperDraftStateDto(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val selectedShape: PaperShape,
    val selectedPaperColor: Int,
    val foldMode: FoldMode,
    val selectedCanvasMode: CanvasMode,
    val isFolded: Boolean,
    val transformValues: List<Float>,
    val mainPath: PathDto,
    val sketchBitmap: Bitmap?,
    val preFoldPaperPath: PathDto?,
    val preFoldSketchBitmap: Bitmap?,
    val foldedBasePath: PathDto?,
    val foldedBaseSketchBitmap: Bitmap?,
    val manualFoldedPath: PathDto?,
    val manualUnfoldedPath: PathDto?,
    val manualUnfoldedSketchBitmap: Bitmap?,
    val manualCrease: FoldCreaseDto?,
    val manualFoldStack: List<ManualCreaseFoldRecordDto>,
    val manualFoldActiveCount: Int,
    val usesExpandedFoldSnapshot: Boolean = false
)

data class DraftManifest(
    val schemaVersion: Int = 1,
    val draftId: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val selectedShape: PaperShape,
    val selectedPaperColor: Int,
    val foldMode: FoldMode,
    val selectedCanvasMode: CanvasMode,
    val isFolded: Boolean,
    val transformValues: List<Float>,
    val manualCrease: FoldCreaseDto?,
    val manualFoldActiveCount: Int,
    val usesExpandedFoldSnapshot: Boolean = false
)

data class PathDto(
    val points: List<PathPointDto> = emptyList(),
    val fillType: Path.FillType = Path.FillType.WINDING
) {
    fun toPath(): Path {
        val path = Path()
        path.fillType = fillType ?: Path.FillType.WINDING
        points.forEach { point ->
            if (point.moveTo) {
                path.moveTo(point.x, point.y)
            } else {
                path.lineTo(point.x, point.y)
            }
            if (point.close) {
                path.close()
            }
        }
        return path
    }

    companion object {
        fun fromPath(path: Path?): PathDto? {
            if (path == null || path.isEmpty) return null
            val points = mutableListOf<PathPointDto>()

            val measure = PathMeasure(path, false)
            do {
                val contourLength = measure.length
                if (contourLength <= 0f) continue

                val contourPath = Path()
                measure.getSegment(0f, contourLength, contourPath, true)
                var previousX = Float.NaN
                var previousY = Float.NaN
                val contourPoints = contourPath.approximate(PATH_ACCEPTABLE_ERROR)
                    .asIterable()
                    .chunked(3)
                    .mapIndexedNotNull { index, triple ->
                        val x = triple[1]
                        val y = triple[2]
                        if (x == previousX && y == previousY) {
                            null
                        } else {
                            previousX = x
                            previousY = y
                            PathPointDto(
                                x = x,
                                y = y,
                                moveTo = index == 0,
                                close = false
                            )
                        }
                    }
                    .toMutableList()

                if (contourPoints.isNotEmpty()) {
                    if (measure.isClosed) {
                        val last = contourPoints.last()
                        contourPoints[contourPoints.lastIndex] = last.copy(close = true)
                    }
                    points += contourPoints
                }
            } while (measure.nextContour())

            return PathDto(
                points = points,
                fillType = path.fillType
            )
        }

        private const val PATH_ACCEPTABLE_ERROR = 0.5f
    }
}

data class PathPointDto(
    val x: Float,
    val y: Float,
    val moveTo: Boolean,
    val close: Boolean = false
)

data class FoldCreaseDto(
    val centerX: Float,
    val centerY: Float,
    val angleRad: Float,
    val length: Float
) {
    fun toFoldCrease(): FoldCrease {
        return FoldCrease(
            center = Offset(centerX, centerY),
            angleRad = angleRad,
            length = length
        )
    }

    companion object {
        fun fromFoldCrease(crease: FoldCrease?): FoldCreaseDto? {
            if (crease == null) return null
            return FoldCreaseDto(
                centerX = crease.center.x,
                centerY = crease.center.y,
                angleRad = crease.angleRad,
                length = crease.length
            )
        }
    }
}

data class ManualCreaseFoldRecordDto(
    val foldedPath: PathDto,
    val unfoldedPath: PathDto,
    val unfoldedSketchBitmap: Bitmap?,
    val foldedSketchBitmap: Bitmap? = null,
    val crease: FoldCreaseDto,
    val direction: FoldDirection
)
