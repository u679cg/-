package com.example.kpappercutting.ui.features.creation

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.util.Base64
import androidx.compose.ui.geometry.Offset
import com.example.kpappercutting.data.model.PaperShape
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import java.io.ByteArrayOutputStream
import java.lang.reflect.Type

data class PersistentCreationDraft(
    val version: Int = 1,
    val canvasWidth: Int = 0,
    val canvasHeight: Int = 0,
    val documentWidth: Int? = canvasWidth,
    val documentHeight: Int? = canvasHeight,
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
    val manualFoldActiveCount: Int = 0,
    val foldStateType: String = inferPersistentFoldStateType(foldMode, manualFoldStack, manualCrease)
)

object PersistentFoldStateType {
    const val NONE = "NONE"
    const val TRADITIONAL = "TRADITIONAL"
    const val MANUAL = "MANUAL"

    val all = setOf(NONE, TRADITIONAL, MANUAL)
}

fun inferPersistentFoldStateType(
    foldMode: FoldMode,
    manualFoldStack: List<PersistentManualCreaseFoldRecord>,
    manualCrease: PersistentFoldCrease?
): String {
    return when {
        foldMode == FoldMode.NONE && manualFoldStack.isEmpty() -> PersistentFoldStateType.NONE
        manualFoldStack.isNotEmpty() || manualCrease != null -> PersistentFoldStateType.MANUAL
        else -> PersistentFoldStateType.TRADITIONAL
    }
}

fun PersistentCreationDraft.resolvedFoldStateType(): String {
    val storedType: String? = foldStateType
    val inferredType = inferPersistentFoldStateType(foldMode, manualFoldStack, manualCrease)
    return when {
        storedType == PersistentFoldStateType.NONE -> PersistentFoldStateType.NONE
        inferredType == PersistentFoldStateType.MANUAL -> PersistentFoldStateType.MANUAL
        storedType in PersistentFoldStateType.all -> requireNotNull(storedType)
        else -> inferredType
    }
}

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
    val contours: List<PersistentContour> = emptyList(),
    val closed: Boolean = true,
    val fillType: String = Path.FillType.WINDING.name,
    val bounds: PersistentRect? = null,
    val pointCount: Int = 0
) {
    fun toPath(): Path {
        val path = Path()
        path.fillType = runCatching {
            Path.FillType.valueOf(fillType)
        }.getOrDefault(Path.FillType.WINDING)
        val resolvedContours = contours.ifEmpty {
            listOf(PersistentContour(points = points, closed = closed))
                .filter { it.points.isNotEmpty() }
        }
        resolvedContours.forEach { contour ->
            val first = contour.points.firstOrNull() ?: return@forEach
            path.moveTo(first.x, first.y)
            contour.points.drop(1).forEach { point ->
                path.lineTo(point.x, point.y)
            }
            if (contour.closed) {
                path.close()
            }
        }
        return path
    }

    companion object {
        fun from(path: Path?, acceptableError: Float = 0.5f): PersistentPath? {
            if (path == null || path.isEmpty) return null
            val contours = mutableListOf<PersistentContour>()

            val measure = PathMeasure(path, false)
            do {
                if (measure.length <= 0f) continue
                val contourPath = Path()
                measure.getSegment(0f, measure.length, contourPath, true)
                contours += contoursFromApproximation(
                    approximation = contourPath.approximate(acceptableError),
                    closed = measure.isClosed
                )
            } while (measure.nextContour())

            if (contours.isEmpty()) {
                contours += contoursFromApproximation(
                    approximation = path.approximate(acceptableError),
                    closed = true
                )
            }

            val bounds = RectF().also { path.computeBounds(it, true) }
            return PersistentPath(
                points = contours.firstOrNull()?.points.orEmpty(),
                contours = contours,
                closed = contours.all { it.closed },
                fillType = path.fillType.name,
                bounds = PersistentRect.from(bounds),
                pointCount = contours.sumOf { it.points.size }
            )
        }

        private fun contoursFromApproximation(
            approximation: FloatArray,
            closed: Boolean
        ): List<PersistentContour> {
            val contours = mutableListOf<PersistentContour>()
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
                    contours += currentContour.toPersistentContour(closed)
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
                contours += currentContour.toPersistentContour(closed)
            }
            return contours
        }

        private fun List<PersistentPoint>.toPersistentContour(defaultClosed: Boolean): PersistentContour {
            val isExplicitlyClosed = size > 1 && first() == last()
            return PersistentContour(
                points = if (isExplicitlyClosed) dropLast(1) else this,
                closed = defaultClosed || isExplicitlyClosed
            )
        }
    }
}

data class PersistentContour(
    val points: List<PersistentPoint> = emptyList(),
    val closed: Boolean = true
)

data class PersistentPoint(
    val x: Float = 0f,
    val y: Float = 0f
)

data class PersistentRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f
) {
    companion object {
        fun from(rect: RectF): PersistentRect = PersistentRect(
            left = rect.left,
            top = rect.top,
            right = rect.right,
            bottom = rect.bottom
        )
    }
}

object CreationDraftJson {
    val gson: Gson = GsonBuilder()
        .registerTypeAdapter(PersistentPath::class.java, PersistentPathAdapter)
        .create()
}

private object PersistentPathAdapter : JsonSerializer<PersistentPath>, JsonDeserializer<PersistentPath> {
    override fun serialize(
        src: PersistentPath?,
        typeOfSrc: Type?,
        context: JsonSerializationContext
    ): JsonElement {
        if (src == null) return JsonNull.INSTANCE
        val pointCount = src.pointCount.takeIf { it > 0 }
            ?: src.contours.sumOf { it.points.size }.takeIf { it > 0 }
            ?: src.points.size
        return JsonObject().apply {
            add("points", context.serialize(src.points))
            add("contours", context.serialize(src.contours))
            addProperty("closed", src.closed)
            addProperty("fillType", src.fillType)
            src.bounds?.let { add("bounds", context.serialize(it)) }
            addProperty("pointCount", pointCount)
        }
    }

    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext
    ): PersistentPath {
        val jsonObject = json?.takeIf { it.isJsonObject }?.asJsonObject ?: return PersistentPath()
        val fillType = jsonObject.stringOrNull("fillType") ?: Path.FillType.WINDING.name
        val closed = jsonObject.booleanOrDefault("closed", true)
        val legacyPoints = readPoints(jsonObject.get("points"))
        val contours = readContours(jsonObject.get("contours"), closed)
        val resolvedContours = contours.ifEmpty {
            legacyPoints.takeIf { it.isNotEmpty() }
                ?.let { listOf(PersistentContour(points = it, closed = closed)) }
                .orEmpty()
        }
        val points = legacyPoints.ifEmpty { resolvedContours.firstOrNull()?.points.orEmpty() }
        val bounds = readBounds(jsonObject.get("bounds"))
        val resolvedPointCount = jsonObject.intOrDefault(
            name = "pointCount",
            defaultValue = resolvedContours.sumOf { it.points.size }.takeIf { it > 0 } ?: points.size
        )
        return PersistentPath(
            points = points,
            contours = resolvedContours,
            closed = closed,
            fillType = fillType,
            bounds = bounds,
            pointCount = resolvedPointCount
        )
    }

    private fun readContours(
        element: JsonElement?,
        defaultClosed: Boolean
    ): List<PersistentContour> {
        if (element == null || !element.isJsonArray) return emptyList()
        return element.asJsonArray.mapNotNull { contourElement ->
            when {
                contourElement.isJsonArray -> PersistentContour(
                    points = readPoints(contourElement),
                    closed = defaultClosed
                )

                contourElement.isJsonObject -> {
                    val contourObject = contourElement.asJsonObject
                    PersistentContour(
                        points = readPoints(contourObject.get("points")),
                        closed = contourObject.booleanOrDefault("closed", defaultClosed)
                    )
                }

                else -> null
            }
        }.filter { it.points.isNotEmpty() }
    }

    private fun readPoints(element: JsonElement?): List<PersistentPoint> {
        if (element == null || !element.isJsonArray) return emptyList()
        return element.asJsonArray.mapNotNull { pointElement ->
            val pointObject = pointElement.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            PersistentPoint(
                x = pointObject.floatOrDefault("x", 0f),
                y = pointObject.floatOrDefault("y", 0f)
            )
        }
    }

    private fun readBounds(element: JsonElement?): PersistentRect? {
        val boundsObject = element?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        return PersistentRect(
            left = boundsObject.floatOrDefault("left", 0f),
            top = boundsObject.floatOrDefault("top", 0f),
            right = boundsObject.floatOrDefault("right", 0f),
            bottom = boundsObject.floatOrDefault("bottom", 0f)
        )
    }

    private fun JsonObject.stringOrNull(name: String): String? {
        return runCatching { get(name)?.asString }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    private fun JsonObject.booleanOrDefault(name: String, defaultValue: Boolean): Boolean {
        return runCatching { get(name)?.asBoolean }.getOrNull() ?: defaultValue
    }

    private fun JsonObject.intOrDefault(name: String, defaultValue: Int): Int {
        return runCatching { get(name)?.asInt }.getOrNull() ?: defaultValue
    }

    private fun JsonObject.floatOrDefault(name: String, defaultValue: Float): Float {
        return runCatching { get(name)?.asFloat }.getOrNull() ?: defaultValue
    }
}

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
