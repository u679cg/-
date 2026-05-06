package com.example.kpappercutting.ui.features.creation

import androidx.compose.ui.geometry.Offset
import com.example.kpappercutting.data.model.PaperShape

enum class FoldMode {
    NONE,
    TWO_PART,
    THREE_PART,
    FOUR_PART,
    FIVE_POINT,
    SIX_PART,
    EIGHT_PART,
    TEN_PART,
    TWELVE_PART,
    EIGHT_POINT
}

enum class FoldType(val label: String) {
    HALF_FOLD("二分法"),
    QUARTER_FOLD("四分法"),
    EIGHTH_FOLD("八分法"),
    SIXTEENTH_FOLD("十六分法"),
    THIRD_FOLD("三分法"),
    SIXTH_FOLD("六分法"),
    TWELFTH_FOLD("十二分法"),
    FIFTH_FOLD("五分法"),
    TENTH_FOLD("十分法"),
    CONTINUOUS_HALF_FOLD("二分连续法")
}

enum class CanvasMode {
    SECTOR,
    SPECIAL_SHAPE
}

enum class CanvasShapeType {
    SECTOR,
    RECTANGLE,
    SQUARE,
    TRIANGLE
}

enum class CanvasEdgeRole {
    FOLD,
    OPEN
}

enum class PreviewBoundsStrategy {
    CENTERED_FIT,
    CENTERED_TALL
}

enum class UnfoldStrategy {
    ROTATE_AND_OPTIONAL_MIRROR
}

data class SectorParameters(
    val startAngle: Float,
    val sweepAngle: Float
)

data class NormalizedPoint(
    val xFraction: Float,
    val yFraction: Float
)

data class CanvasEdgeSpec(
    val startIndex: Int,
    val endIndex: Int,
    val role: CanvasEdgeRole
)

data class FoldSymmetryInfo(
    val rotationCopies: Int,
    val rotationStepAngle: Float,
    val mirrorEnabled: Boolean
)

data class FoldCanvasSpec(
    val foldType: FoldType,
    val foldMode: FoldMode,
    val canvasMode: CanvasMode,
    val shapeType: CanvasShapeType,
    val basePaperShapeOverride: PaperShape? = null,
    val sectorParameters: SectorParameters? = null,
    val polygonPoints: List<NormalizedPoint> = emptyList(),
    val foldEdges: List<CanvasEdgeSpec> = emptyList(),
    val openEdges: List<CanvasEdgeSpec> = emptyList(),
    val symmetryInfo: FoldSymmetryInfo,
    val previewBoundsStrategy: PreviewBoundsStrategy,
    val unfoldStrategy: UnfoldStrategy = UnfoldStrategy.ROTATE_AND_OPTIONAL_MIRROR
) {
    val isPolygonal: Boolean
        get() = polygonPoints.isNotEmpty()

    fun resolvePolygonPoints(left: Float, top: Float, right: Float, bottom: Float): List<Offset> {
        val width = right - left
        val height = bottom - top
        return polygonPoints.map { point ->
            Offset(
                x = left + width * point.xFraction,
                y = top + height * point.yFraction
            )
        }
    }
}

enum class FoldTechniqueCategory(val title: String) {
    TWO_PART("二分法"),
    THREE_PART("三分法"),
    FIVE_PART("五分法"),
    CONTINUOUS_TWO_PART("二分连续")
}

enum class FoldTechniqueOption(
    val label: String,
    val category: FoldTechniqueCategory,
    val foldMode: FoldMode?,
    val foldType: FoldType
) {
    TWO_PART(label = "二分法", category = FoldTechniqueCategory.TWO_PART, foldMode = FoldMode.TWO_PART, foldType = FoldType.HALF_FOLD),
    FOUR_PART(label = "四分法", category = FoldTechniqueCategory.TWO_PART, foldMode = FoldMode.FOUR_PART, foldType = FoldType.QUARTER_FOLD),
    EIGHT_PART(label = "八分法", category = FoldTechniqueCategory.TWO_PART, foldMode = FoldMode.EIGHT_PART, foldType = FoldType.EIGHTH_FOLD),
    SIXTEEN_PART(label = "十六分法", category = FoldTechniqueCategory.TWO_PART, foldMode = FoldMode.EIGHT_POINT, foldType = FoldType.SIXTEENTH_FOLD),
    THREE_PART(label = "三分法", category = FoldTechniqueCategory.THREE_PART, foldMode = FoldMode.THREE_PART, foldType = FoldType.THIRD_FOLD),
    SIX_PART(label = "六分法", category = FoldTechniqueCategory.THREE_PART, foldMode = FoldMode.SIX_PART, foldType = FoldType.SIXTH_FOLD),
    TWELVE_PART(label = "十二分法", category = FoldTechniqueCategory.THREE_PART, foldMode = FoldMode.TWELVE_PART, foldType = FoldType.TWELFTH_FOLD),
    FIVE_PART(label = "五分法", category = FoldTechniqueCategory.FIVE_PART, foldMode = FoldMode.FIVE_POINT, foldType = FoldType.FIFTH_FOLD),
    TEN_PART(label = "十分法", category = FoldTechniqueCategory.FIVE_PART, foldMode = FoldMode.TEN_PART, foldType = FoldType.TENTH_FOLD),
    CONTINUOUS(label = "二分连续法", category = FoldTechniqueCategory.CONTINUOUS_TWO_PART, foldMode = null, foldType = FoldType.CONTINUOUS_HALF_FOLD);

    fun effectiveFoldMode(continuousLayerCount: Int): FoldMode {
        return when (this) {
            CONTINUOUS -> {
                require(continuousLayerCount in ContinuousFoldLayerOptions) {
                    "Unsupported continuous fold layer count: $continuousLayerCount"
                }
                FoldMode.TWO_PART
            }

            else -> requireNotNull(foldMode)
        }
    }

    companion object {
        val selectableOptionsByCategory: Map<FoldTechniqueCategory, List<FoldTechniqueOption>> = linkedMapOf(
            FoldTechniqueCategory.TWO_PART to listOf(TWO_PART, FOUR_PART, EIGHT_PART, SIXTEEN_PART),
            FoldTechniqueCategory.THREE_PART to listOf(THREE_PART, SIX_PART, TWELVE_PART),
            FoldTechniqueCategory.FIVE_PART to listOf(FIVE_PART, TEN_PART),
            FoldTechniqueCategory.CONTINUOUS_TWO_PART to listOf(CONTINUOUS)
        )

        fun fromFoldMode(mode: FoldMode): FoldTechniqueOption {
            return when (mode) {
                FoldMode.TWO_PART -> TWO_PART
                FoldMode.THREE_PART -> THREE_PART
                FoldMode.FOUR_PART -> FOUR_PART
                FoldMode.FIVE_POINT -> FIVE_PART
                FoldMode.SIX_PART -> SIX_PART
                FoldMode.EIGHT_PART -> EIGHT_PART
                FoldMode.TEN_PART -> TEN_PART
                FoldMode.TWELVE_PART -> TWELVE_PART
                FoldMode.EIGHT_POINT -> SIXTEEN_PART
                FoldMode.NONE -> TWO_PART
            }
        }
    }
}

val ContinuousFoldLayerOptions: List<Int> = listOf(2, 4, 8, 16)

data class FoldGeometry(
    val wedgeSweepAngle: Float,
    val rotationCopies: Int,
    val mirrorEnabled: Boolean = true,
    val rotationStepAngle: Float = 360f / rotationCopies.coerceAtLeast(1)
)

private fun FoldGeometry.toSymmetryInfo(): FoldSymmetryInfo {
    return FoldSymmetryInfo(
        rotationCopies = rotationCopies,
        rotationStepAngle = rotationStepAngle,
        mirrorEnabled = mirrorEnabled
    )
}

data class FoldSpec(
    val mode: FoldMode,
    val displayName: String,
    val legacyNames: List<String>,
    val segmentCount: Int,
    val baseUnitAngle: Float,
    val layerCount: Int,
    val derivedFrom: FoldMode? = null,
    val derivedByHalving: Boolean = false,
    val description: String,
    val geometry: FoldGeometry
)

object FoldCatalog {
    private val specs = linkedMapOf(
        FoldMode.NONE to FoldSpec(
            mode = FoldMode.NONE,
            displayName = "不折叠",
            legacyNames = emptyList(),
            segmentCount = 1,
            baseUnitAngle = 360f,
            layerCount = 1,
            description = "完整纸面自由创作",
            geometry = FoldGeometry(
                wedgeSweepAngle = 360f,
                rotationCopies = 1,
                mirrorEnabled = false,
                rotationStepAngle = 360f
            )
        ),
        FoldMode.TWO_PART to FoldSpec(
            mode = FoldMode.TWO_PART,
            displayName = "二分法",
            legacyNames = emptyList(),
            segmentCount = 2,
            baseUnitAngle = 180f,
            layerCount = 1,
            description = "半幅对折，适合轴对称纹样",
            geometry = FoldGeometry(wedgeSweepAngle = 180f, rotationCopies = 1)
        ),
        FoldMode.THREE_PART to FoldSpec(
            mode = FoldMode.THREE_PART,
            displayName = "三分法",
            legacyNames = emptyList(),
            segmentCount = 3,
            baseUnitAngle = 60f,
            layerCount = 3,
            description = "180° 三等分，每份 60°",
            geometry = FoldGeometry(wedgeSweepAngle = 60f, rotationCopies = 3)
        ),
        FoldMode.FOUR_PART to FoldSpec(
            mode = FoldMode.FOUR_PART,
            displayName = "四分法",
            legacyNames = emptyList(),
            segmentCount = 4,
            baseUnitAngle = 90f,
            layerCount = 2,
            description = "4 分区，90° 基础单元",
            geometry = FoldGeometry(wedgeSweepAngle = 90f, rotationCopies = 2)
        ),
        FoldMode.FIVE_POINT to FoldSpec(
            mode = FoldMode.FIVE_POINT,
            displayName = "五分法",
            legacyNames = listOf("五角折法"),
            segmentCount = 5,
            baseUnitAngle = 36f,
            layerCount = 5,
            description = "180° 五等分，每份 36°",
            geometry = FoldGeometry(wedgeSweepAngle = 36f, rotationCopies = 5)
        ),
        FoldMode.SIX_PART to FoldSpec(
            mode = FoldMode.SIX_PART,
            displayName = "六分法",
            legacyNames = emptyList(),
            segmentCount = 6,
            baseUnitAngle = 30f,
            layerCount = 6,
            derivedFrom = FoldMode.THREE_PART,
            derivedByHalving = true,
            description = "三分法再对折，30°",
            geometry = FoldGeometry(wedgeSweepAngle = 30f, rotationCopies = 6)
        ),
        FoldMode.EIGHT_PART to FoldSpec(
            mode = FoldMode.EIGHT_PART,
            displayName = "八分法",
            legacyNames = emptyList(),
            segmentCount = 8,
            baseUnitAngle = 45f,
            layerCount = 4,
            derivedFrom = FoldMode.FOUR_PART,
            derivedByHalving = true,
            description = "四分法再对折，45°",
            geometry = FoldGeometry(wedgeSweepAngle = 45f, rotationCopies = 4)
        ),
        FoldMode.TEN_PART to FoldSpec(
            mode = FoldMode.TEN_PART,
            displayName = "十分法",
            legacyNames = emptyList(),
            segmentCount = 10,
            baseUnitAngle = 18f,
            layerCount = 10,
            derivedFrom = FoldMode.FIVE_POINT,
            derivedByHalving = true,
            description = "五分法再对折，18°",
            geometry = FoldGeometry(wedgeSweepAngle = 18f, rotationCopies = 10)
        ),
        FoldMode.TWELVE_PART to FoldSpec(
            mode = FoldMode.TWELVE_PART,
            displayName = "十二分法",
            legacyNames = emptyList(),
            segmentCount = 12,
            baseUnitAngle = 15f,
            layerCount = 12,
            derivedFrom = FoldMode.SIX_PART,
            derivedByHalving = true,
            description = "六分法再对折，15°",
            geometry = FoldGeometry(wedgeSweepAngle = 15f, rotationCopies = 12)
        ),
        FoldMode.EIGHT_POINT to FoldSpec(
            mode = FoldMode.EIGHT_POINT,
            displayName = "十六分法",
            legacyNames = listOf("八角折法"),
            segmentCount = 16,
            baseUnitAngle = 22.5f,
            layerCount = 8,
            derivedFrom = FoldMode.EIGHT_PART,
            derivedByHalving = true,
            description = "八分法再对折，22.5°",
            geometry = FoldGeometry(wedgeSweepAngle = 22.5f, rotationCopies = 8)
        )
    )

    val selectableModes: List<FoldMode> = specs.keys.filterNot { it == FoldMode.NONE }

    fun specOf(mode: FoldMode): FoldSpec = specs.getValue(mode)

    fun specsForSelection(): List<FoldSpec> = selectableModes.map(::specOf)

    fun matchesLegacyName(mode: FoldMode, name: String): Boolean {
        val spec = specOf(mode)
        return name == spec.displayName || name in spec.legacyNames
    }

    fun fromDisplayName(name: String): FoldMode? {
        return specs.values.firstOrNull { spec ->
            name == spec.displayName || name in spec.legacyNames
        }?.mode
    }
}

val FoldMode.spec: FoldSpec
    get() = FoldCatalog.specOf(this)

fun supportsSpecialCanvasMode(foldType: FoldType): Boolean {
    return when (foldType) {
        FoldType.HALF_FOLD,
        FoldType.QUARTER_FOLD,
        FoldType.EIGHTH_FOLD -> true

        else -> false
    }
}

fun supportsSpecialCanvasMode(option: FoldTechniqueOption): Boolean {
    return supportsSpecialCanvasMode(option.foldType)
}

fun FoldMode.toFoldType(): FoldType {
    return FoldTechniqueOption.fromFoldMode(this).foldType
}

fun CanvasMode.toggleFor(foldType: FoldType): CanvasMode {
    if (!supportsSpecialCanvasMode(foldType)) return CanvasMode.SECTOR
    return when (this) {
        CanvasMode.SECTOR -> CanvasMode.SPECIAL_SHAPE
        CanvasMode.SPECIAL_SHAPE -> CanvasMode.SECTOR
    }
}

fun getCanvasModeLabel(foldType: FoldType, canvasMode: CanvasMode): String {
    return when (canvasMode) {
        CanvasMode.SECTOR -> "圆"
        CanvasMode.SPECIAL_SHAPE -> when (foldType) {
            FoldType.HALF_FOLD,
            FoldType.QUARTER_FOLD,
            FoldType.EIGHTH_FOLD -> "异形"

            else -> "默认"
        }
    }
}

object FoldCanvasRegistry {
    fun getFreeCreateCanvasSpec(): FoldCanvasSpec {
        return FoldCanvasSpec(
            foldType = FoldType.HALF_FOLD,
            foldMode = FoldMode.NONE,
            canvasMode = CanvasMode.SPECIAL_SHAPE,
            shapeType = CanvasShapeType.SQUARE,
            basePaperShapeOverride = PaperShape.SQUARE,
            polygonPoints = listOf(
                NormalizedPoint(0f, 0f),
                NormalizedPoint(1f, 0f),
                NormalizedPoint(1f, 1f),
                NormalizedPoint(0f, 1f)
            ),
            symmetryInfo = FoldMode.NONE.spec.geometry.toSymmetryInfo(),
            previewBoundsStrategy = PreviewBoundsStrategy.CENTERED_FIT
        )
    }

    fun getCanvasSpec(foldType: FoldType, canvasMode: CanvasMode): FoldCanvasSpec {
        val effectiveCanvasMode = if (supportsSpecialCanvasMode(foldType)) {
            canvasMode
        } else {
            CanvasMode.SECTOR
        }
        return when (foldType) {
            FoldType.HALF_FOLD -> halfFoldSpec(effectiveCanvasMode)
            FoldType.QUARTER_FOLD -> quarterFoldSpec(effectiveCanvasMode)
            FoldType.EIGHTH_FOLD -> eighthFoldSpec(effectiveCanvasMode)
            FoldType.SIXTEENTH_FOLD -> defaultSectorSpec(FoldMode.EIGHT_POINT, foldType)
            FoldType.THIRD_FOLD -> defaultSectorSpec(FoldMode.THREE_PART, foldType)
            FoldType.SIXTH_FOLD -> defaultSectorSpec(FoldMode.SIX_PART, foldType)
            FoldType.TWELFTH_FOLD -> defaultSectorSpec(FoldMode.TWELVE_PART, foldType)
            FoldType.FIFTH_FOLD -> defaultSectorSpec(FoldMode.FIVE_POINT, foldType)
            FoldType.TENTH_FOLD -> defaultSectorSpec(FoldMode.TEN_PART, foldType)
            FoldType.CONTINUOUS_HALF_FOLD -> continuousHalfFoldSpec(ContinuousFoldLayerOptions.first())
        }
    }

    fun getContinuousHalfFoldSpec(layerCount: Int): FoldCanvasSpec {
        require(layerCount in ContinuousFoldLayerOptions) {
            "Unsupported continuous fold layer count: $layerCount"
        }
        return continuousHalfFoldSpec(layerCount)
    }

    fun getCanvasSpec(option: FoldTechniqueOption, canvasMode: CanvasMode): FoldCanvasSpec {
        return getCanvasSpec(option.foldType, canvasMode)
    }

    fun getCanvasSpec(foldMode: FoldMode, canvasMode: CanvasMode): FoldCanvasSpec {
        return getCanvasSpec(foldMode.toFoldType(), canvasMode)
    }

    private fun defaultSectorSpec(foldMode: FoldMode, foldType: FoldType): FoldCanvasSpec {
        val foldGeometry = foldMode.spec.geometry
        return FoldCanvasSpec(
            foldType = foldType,
            foldMode = foldMode,
            canvasMode = CanvasMode.SECTOR,
            shapeType = CanvasShapeType.SECTOR,
            sectorParameters = SectorParameters(
                startAngle = -90f,
                sweepAngle = foldGeometry.wedgeSweepAngle
            ),
            symmetryInfo = foldGeometry.toSymmetryInfo(),
            previewBoundsStrategy = PreviewBoundsStrategy.CENTERED_TALL
        )
    }

    private fun halfFoldSpec(canvasMode: CanvasMode): FoldCanvasSpec {
        return when (canvasMode) {
            CanvasMode.SECTOR -> defaultSectorSpec(FoldMode.TWO_PART, FoldType.HALF_FOLD)
            CanvasMode.SPECIAL_SHAPE -> FoldCanvasSpec(
                foldType = FoldType.HALF_FOLD,
                foldMode = FoldMode.TWO_PART,
                canvasMode = CanvasMode.SPECIAL_SHAPE,
                shapeType = CanvasShapeType.RECTANGLE,
                polygonPoints = listOf(
                    NormalizedPoint(0.5f, 0f),
                    NormalizedPoint(1f, 0f),
                    NormalizedPoint(1f, 1f),
                    NormalizedPoint(0.5f, 1f)
                ),
                foldEdges = listOf(CanvasEdgeSpec(3, 0, CanvasEdgeRole.FOLD)),
                openEdges = listOf(
                    CanvasEdgeSpec(0, 1, CanvasEdgeRole.OPEN),
                    CanvasEdgeSpec(1, 2, CanvasEdgeRole.OPEN),
                    CanvasEdgeSpec(2, 3, CanvasEdgeRole.OPEN)
                ),
                symmetryInfo = FoldMode.TWO_PART.spec.geometry.toSymmetryInfo(),
                previewBoundsStrategy = PreviewBoundsStrategy.CENTERED_FIT
            )
        }
    }

    private fun quarterFoldSpec(canvasMode: CanvasMode): FoldCanvasSpec {
        return when (canvasMode) {
            CanvasMode.SECTOR -> defaultSectorSpec(FoldMode.FOUR_PART, FoldType.QUARTER_FOLD)
            CanvasMode.SPECIAL_SHAPE -> FoldCanvasSpec(
                foldType = FoldType.QUARTER_FOLD,
                foldMode = FoldMode.FOUR_PART,
                canvasMode = CanvasMode.SPECIAL_SHAPE,
                shapeType = CanvasShapeType.SQUARE,
                polygonPoints = listOf(
                    NormalizedPoint(0.5f, 0f),
                    NormalizedPoint(1f, 0f),
                    NormalizedPoint(1f, 0.5f),
                    NormalizedPoint(0.5f, 0.5f)
                ),
                foldEdges = listOf(
                    CanvasEdgeSpec(3, 0, CanvasEdgeRole.FOLD),
                    CanvasEdgeSpec(2, 3, CanvasEdgeRole.FOLD)
                ),
                openEdges = listOf(
                    CanvasEdgeSpec(0, 1, CanvasEdgeRole.OPEN),
                    CanvasEdgeSpec(1, 2, CanvasEdgeRole.OPEN)
                ),
                symmetryInfo = FoldMode.FOUR_PART.spec.geometry.toSymmetryInfo(),
                previewBoundsStrategy = PreviewBoundsStrategy.CENTERED_FIT
            )
        }
    }

    private fun eighthFoldSpec(canvasMode: CanvasMode): FoldCanvasSpec {
        return when (canvasMode) {
            CanvasMode.SECTOR -> defaultSectorSpec(FoldMode.EIGHT_PART, FoldType.EIGHTH_FOLD)
            CanvasMode.SPECIAL_SHAPE -> FoldCanvasSpec(
                foldType = FoldType.EIGHTH_FOLD,
                foldMode = FoldMode.EIGHT_PART,
                canvasMode = CanvasMode.SPECIAL_SHAPE,
                shapeType = CanvasShapeType.TRIANGLE,
                polygonPoints = listOf(
                    NormalizedPoint(0.5f, 0f),
                    NormalizedPoint(1f, 0f),
                    NormalizedPoint(0.5f, 0.5f)
                ),
                foldEdges = listOf(
                    CanvasEdgeSpec(2, 0, CanvasEdgeRole.FOLD),
                    CanvasEdgeSpec(0, 1, CanvasEdgeRole.FOLD)
                ),
                openEdges = listOf(CanvasEdgeSpec(1, 2, CanvasEdgeRole.OPEN)),
                symmetryInfo = FoldMode.EIGHT_PART.spec.geometry.toSymmetryInfo(),
                previewBoundsStrategy = PreviewBoundsStrategy.CENTERED_FIT
            )
        }
    }

    private fun continuousHalfFoldSpec(layerCount: Int): FoldCanvasSpec {
        val foldedWidthFraction = 0.5f
        val left = 0.5f - foldedWidthFraction / 2f
        val right = 0.5f + foldedWidthFraction / 2f
        return FoldCanvasSpec(
            foldType = FoldType.CONTINUOUS_HALF_FOLD,
            foldMode = FoldMode.TWO_PART,
            canvasMode = CanvasMode.SPECIAL_SHAPE,
            shapeType = CanvasShapeType.RECTANGLE,
            polygonPoints = listOf(
                NormalizedPoint(left, 0f),
                NormalizedPoint(right, 0f),
                NormalizedPoint(right, 1f),
                NormalizedPoint(left, 1f)
            ),
            foldEdges = listOf(
                CanvasEdgeSpec(3, 0, CanvasEdgeRole.FOLD),
                CanvasEdgeSpec(1, 2, CanvasEdgeRole.FOLD)
            ),
            openEdges = listOf(
                CanvasEdgeSpec(0, 1, CanvasEdgeRole.OPEN),
                CanvasEdgeSpec(2, 3, CanvasEdgeRole.OPEN)
            ),
            symmetryInfo = FoldSymmetryInfo(
                rotationCopies = layerCount / 2,
                rotationStepAngle = 0f,
                mirrorEnabled = true
            ),
            previewBoundsStrategy = PreviewBoundsStrategy.CENTERED_FIT
        )
    }
}
