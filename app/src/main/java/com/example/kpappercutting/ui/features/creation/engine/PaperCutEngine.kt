// 该文件用于实现创作页的核心剪纸引擎，负责纸张路径、草稿层、折叠逻辑和历史记录。
package com.example.kpappercutting.ui.features.creation.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Region
import androidx.compose.ui.geometry.Offset
import com.example.kpappercutting.data.draft.FoldCreaseDto
import com.example.kpappercutting.data.draft.ManualCreaseFoldRecordDto
import com.example.kpappercutting.data.draft.PaperDraftStateDto
import com.example.kpappercutting.data.draft.PathDto
import com.example.kpappercutting.ui.features.creation.CreationPaperDefaults
import com.example.kpappercutting.data.model.PaperShape
import com.example.kpappercutting.ui.features.creation.CanvasMode
import com.example.kpappercutting.ui.features.creation.CanvasShapeType
import com.example.kpappercutting.ui.features.creation.EditTool
import com.example.kpappercutting.ui.features.creation.EraserSize
import com.example.kpappercutting.ui.features.creation.FoldCrease
import com.example.kpappercutting.ui.features.creation.FoldCanvasRegistry
import com.example.kpappercutting.ui.features.creation.FoldCanvasSpec
import com.example.kpappercutting.ui.features.creation.FoldCatalog
import com.example.kpappercutting.ui.features.creation.FoldGeometry
import com.example.kpappercutting.ui.features.creation.FoldDirection
import com.example.kpappercutting.ui.features.creation.FoldMode
import com.example.kpappercutting.ui.features.creation.FoldType
import com.example.kpappercutting.ui.features.creation.PaperCanvasSnapshot
import com.example.kpappercutting.ui.features.creation.spec
import kotlin.math.hypot
import kotlin.math.roundToInt

class PaperCutEngine {
    companion object {
        private const val SCISSORS_SMOOTHING_THRESHOLD = 5f
        private const val BRUSH_SMOOTHING_THRESHOLD = 4f
        private const val IMPORT_SKETCH_INSET_RATIO = 0.06f
    }

    data class SessionState(
        val canvasWidth: Int,
        val canvasHeight: Int,
        val selectedShape: PaperShape,
        val selectedTool: EditTool,
        val selectedEraserSize: EraserSize,
        val selectedPaperColor: Int,
        val foldMode: FoldMode,
        val selectedCanvasMode: CanvasMode,
        val isFolded: Boolean,
        val renderVersion: Int,
        val transformValues: FloatArray,
        val mainPath: Path,
        val sketchBitmap: Bitmap?,
        val undoStack: List<HistorySnapshot>,
        val redoStack: List<HistorySnapshot>,
        val preFoldPaperPath: Path?,
        val preFoldSketchBitmap: Bitmap?,
        val foldedBasePath: Path?,
        val foldedBaseSketchBitmap: Bitmap?,
        val manualFoldedPath: Path?,
        val manualUnfoldedPath: Path?,
        val manualUnfoldedSketchBitmap: Bitmap?,
        val manualCrease: FoldCrease?,
        val manualFoldedCompositeBitmap: Bitmap?,
        val manualFoldStack: List<ManualCreaseFoldRecord>,
        val manualFoldActiveCount: Int,
        val usesExpandedFoldSnapshotBaseline: Boolean,
        val expandedFoldSnapshotEdited: Boolean
    )

    data class HistorySnapshot(
        val paperPath: Path,
        val sketchBitmap: Bitmap?,
        val paperColor: Int,
        val shape: PaperShape,
        val foldMode: FoldMode,
        val selectedCanvasMode: CanvasMode,
        val isFolded: Boolean,
        val preFoldPaperPath: Path?,
        val preFoldSketchBitmap: Bitmap?,
        val foldedBasePath: Path?,
        val foldedBaseSketchBitmap: Bitmap?,
        val manualFoldedPath: Path?,
        val manualUnfoldedPath: Path?,
        val manualUnfoldedSketchBitmap: Bitmap?,
        val manualCrease: FoldCrease?,
        val manualFoldedCompositeBitmap: Bitmap?,
        val manualFoldStack: List<ManualCreaseFoldRecord>,
        val manualFoldActiveCount: Int
    )

    data class ManualCreaseFoldRecord(
        val foldedPath: Path,
        val unfoldedPath: Path,
        val unfoldedSketchBitmap: Bitmap?,
        val foldedSketchBitmap: Bitmap?,
        val crease: FoldCrease,
        val direction: FoldDirection,
        val foldedCompositeBitmap: Bitmap?
    )

    private data class FoldViewState(
        val isFolded: Boolean,
        val manualFoldActiveCount: Int
    )

    private val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B02621")
        style = Paint.Style.FILL
    }
    private val paperShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B02621")
        style = Paint.Style.FILL
        setShadowLayer(28f, 0f, 14f, Color.argb(80, 54, 18, 16))
    }
    private val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#80FFD700")
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFD700")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val brushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val eraserPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.TRANSPARENT
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        style = Paint.Style.STROKE
        strokeWidth = 28f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val eraserPreviewPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2f
        alpha = 150
        pathEffect = DashPathEffect(floatArrayOf(10f, 20f), 0f)
    }
    private val clearFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.TRANSPARENT
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        style = Paint.Style.FILL
    }
    private val clearBitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val importedSketchPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        isDither = true
    }

    private var canvasWidth: Int = 0
    private var canvasHeight: Int = 0
    private var centerX: Float = 0f
    private var centerY: Float = 0f
    private var radius: Float = 0f
    private var paperCanvasMarginPx: Float = 0f
    private val paperBounds = RectF()
    private var paperRegion = Region()
    private val transformMatrix = Matrix()
    private val inverseMatrix = Matrix()
    private val matrixValues = FloatArray(9)
    private val foldedDisplayBaseMatrix = Matrix()
    private val currentDisplayMatrixCache = Matrix()
    private var foldedDisplayBaseDirty = true
    private var currentDisplayMatrixDirty = true

    private var mainPath = Path()
    private var drawingPath = Path()
    private var sketchBitmap: Bitmap? = null
    private var sketchCanvas: Canvas? = null

    private val undoStack = mutableListOf<HistorySnapshot>()
    private val redoStack = mutableListOf<HistorySnapshot>()
    private var editRevisionInternal = 0

    private var lastPointerX = 0f
    private var lastPointerY = 0f
    private var lastPathX = 0f
    private var lastPathY = 0f
    private var strokeActive = false
    private var strokePendingEntry = false
    private var renderVersionInternal = 0
    private var loadedBitmap: Bitmap? = null
    private var preFoldPaperPath: Path? = null
    private var preFoldSketchBitmap: Bitmap? = null
    private var foldedBasePath: Path? = null
    private var foldedBaseSketchBitmap: Bitmap? = null
    private var manualFoldedPath: Path? = null
    private var manualUnfoldedPath: Path? = null
    private var manualUnfoldedSketchBitmap: Bitmap? = null
    private var manualCrease: FoldCrease? = null
    private var manualFoldedCompositeBitmap: Bitmap? = null
    private var manualFoldStack: MutableList<ManualCreaseFoldRecord> = mutableListOf()
    private var manualFoldActiveCount: Int = 0
    private var usesExpandedFoldSnapshotBaseline: Boolean = false
    private var expandedFoldSnapshotEdited: Boolean = false

    var selectedShape: PaperShape = PaperShape.CIRCLE
        private set
    var selectedTool: EditTool = EditTool.SCISSORS
        private set
    var selectedEraserSize: EraserSize = EraserSize.MEDIUM
        private set
    var selectedPaperColor: Int = CreationPaperDefaults.DEFAULT_PAPER_COLOR
        private set
    var foldMode: FoldMode = FoldMode.SIX_PART
        private set
    private var currentCanvasSpec: FoldCanvasSpec =
        FoldCanvasRegistry.getCanvasSpec(FoldMode.SIX_PART, CanvasMode.SECTOR)
    var isFolded: Boolean = false
        private set

    val renderVersion: Int
        get() = renderVersionInternal

    val canUndo: Boolean
        get() = undoStack.size > 1

    val canRedo: Boolean
        get() = redoStack.isNotEmpty()

    val editRevision: Int
        get() = editRevisionInternal

    val canExpand: Boolean
        get() = foldMode != FoldMode.NONE && isFolded

    fun saveSessionState(): SessionState {
        transformMatrix.getValues(matrixValues)
        return SessionState(
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            selectedShape = selectedShape,
            selectedTool = selectedTool,
            selectedEraserSize = selectedEraserSize,
            selectedPaperColor = selectedPaperColor,
            foldMode = foldMode,
            selectedCanvasMode = currentCanvasSpec.canvasMode,
            isFolded = isFolded,
            renderVersion = renderVersionInternal,
            transformValues = matrixValues.copyOf(),
            mainPath = Path(mainPath),
            sketchBitmap = sketchBitmap.deepCopy(),
            undoStack = undoStack.map(::copyHistorySnapshot),
            redoStack = redoStack.map(::copyHistorySnapshot),
            preFoldPaperPath = preFoldPaperPath?.let(::Path),
            preFoldSketchBitmap = preFoldSketchBitmap.deepCopy(),
            foldedBasePath = foldedBasePath?.let(::Path),
            foldedBaseSketchBitmap = foldedBaseSketchBitmap.deepCopy(),
            manualFoldedPath = manualFoldedPath?.let(::Path),
            manualUnfoldedPath = manualUnfoldedPath?.let(::Path),
            manualUnfoldedSketchBitmap = manualUnfoldedSketchBitmap.deepCopy(),
            manualCrease = manualCrease,
            manualFoldedCompositeBitmap = manualFoldedCompositeBitmap.deepCopy(),
            manualFoldStack = manualFoldStack.map(::copyManualFoldRecord),
            manualFoldActiveCount = manualFoldActiveCount,
            usesExpandedFoldSnapshotBaseline = usesExpandedFoldSnapshotBaseline,
            expandedFoldSnapshotEdited = expandedFoldSnapshotEdited
        )
    }

    fun exportDraftState(): PaperDraftStateDto {
        val saveTraditionalFoldedBaseline = isFolded && !isManualCreaseFolded()
        val draftPreFoldPaperPath = if (saveTraditionalFoldedBaseline) {
            buildExpandedPaperPath()
        } else {
            preFoldPaperPath
        }
        val draftFoldedBasePath = if (saveTraditionalFoldedBaseline) {
            foldedBasePath ?: createCanvasBoundaryPath(currentCanvasSpec)
        } else {
            foldedBasePath
        }
        return PaperDraftStateDto(
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            selectedShape = selectedShape,
            selectedPaperColor = selectedPaperColor,
            foldMode = foldMode,
            selectedCanvasMode = currentCanvasSpec.canvasMode,
            isFolded = isFolded,
            transformValues = identityTransformValues(),
            mainPath = PathDto.fromPath(mainPath) ?: PathDto(),
            sketchBitmap = sketchBitmap.deepCopy(),
            preFoldPaperPath = PathDto.fromPath(draftPreFoldPaperPath),
            preFoldSketchBitmap = preFoldSketchBitmap.deepCopy(),
            foldedBasePath = PathDto.fromPath(draftFoldedBasePath),
            foldedBaseSketchBitmap = foldedBaseSketchBitmap.deepCopy(),
            manualFoldedPath = PathDto.fromPath(manualFoldedPath),
            manualUnfoldedPath = PathDto.fromPath(manualUnfoldedPath),
            manualUnfoldedSketchBitmap = manualUnfoldedSketchBitmap.deepCopy(),
            manualCrease = FoldCreaseDto.fromFoldCrease(manualCrease),
            manualFoldStack = manualFoldStack.map { record ->
                ManualCreaseFoldRecordDto(
                    foldedPath = PathDto.fromPath(record.foldedPath) ?: PathDto(),
                    unfoldedPath = PathDto.fromPath(record.unfoldedPath) ?: PathDto(),
                    unfoldedSketchBitmap = record.unfoldedSketchBitmap.deepCopy(),
                    foldedSketchBitmap = record.foldedSketchBitmap.deepCopy(),
                    crease = FoldCreaseDto.fromFoldCrease(record.crease)
                        ?: FoldCreaseDto(0f, 0f, 0f, 0f),
                    direction = record.direction
                )
            },
            manualFoldActiveCount = manualFoldActiveCount,
            usesExpandedFoldSnapshot = saveTraditionalFoldedBaseline
        )
    }

    fun importDraftState(dto: PaperDraftStateDto) {
        val attachedCanvasWidth = canvasWidth
        val attachedCanvasHeight = canvasHeight
        val targetCanvasWidth = if (attachedCanvasWidth > 0 && attachedCanvasHeight > 0) {
            attachedCanvasWidth
        } else {
            dto.canvasWidth
        }
        val targetCanvasHeight = if (attachedCanvasWidth > 0 && attachedCanvasHeight > 0) {
            attachedCanvasHeight
        } else {
            dto.canvasHeight
        }

        canvasWidth = dto.canvasWidth
        canvasHeight = dto.canvasHeight
        selectedShape = dto.selectedShape
        selectedPaperColor = dto.selectedPaperColor
        foldMode = dto.foldMode
        currentCanvasSpec = draftCanvasSpecFor(
            foldMode = dto.foldMode,
            canvasMode = dto.selectedCanvasMode,
            selectedShape = dto.selectedShape
        )
        isFolded = dto.isFolded
        renderVersionInternal = 0
        applyPaperColor(selectedPaperColor)

        if (canvasWidth <= 0 || canvasHeight <= 0) {
            mainPath = Path()
            sketchBitmap = null
            sketchCanvas = null
            undoStack.clear()
            redoStack.clear()
            resetTransform()
            invalidateDisplayMatrices(baseMatrixChanged = true)
            bumpRenderVersion()
            return
        }

        centerX = canvasWidth / 2f
        centerY = canvasHeight / 2f
        radius = minOf(canvasWidth, canvasHeight) / 2f * 0.85f
        paperBounds.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        paperRegion = Region(0, 0, canvasWidth, canvasHeight)
        mainPath = dto.mainPath.toPath()
        sketchBitmap = dto.sketchBitmap.deepCopy()
            ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        sketchCanvas = Canvas(sketchBitmap!!)
        preFoldPaperPath = dto.preFoldPaperPath?.toPath()
        preFoldSketchBitmap = dto.preFoldSketchBitmap.deepCopy()
        foldedBasePath = dto.foldedBasePath?.toPath()
        foldedBaseSketchBitmap = dto.foldedBaseSketchBitmap.deepCopy()
        manualFoldedPath = dto.manualFoldedPath?.toPath()
        manualUnfoldedPath = dto.manualUnfoldedPath?.toPath()
        manualUnfoldedSketchBitmap = dto.manualUnfoldedSketchBitmap.deepCopy()
        manualCrease = dto.manualCrease?.toFoldCrease()
        manualFoldStack = dto.manualFoldStack.map { record ->
            ManualCreaseFoldRecord(
                foldedPath = record.foldedPath.toPath(),
                unfoldedPath = record.unfoldedPath.toPath(),
                unfoldedSketchBitmap = record.unfoldedSketchBitmap.deepCopy(),
                foldedSketchBitmap = record.foldedSketchBitmap.deepCopy(),
                crease = record.crease.toFoldCrease(),
                direction = record.direction,
                foldedCompositeBitmap = null
            )
        }.toMutableList()
        manualFoldActiveCount = dto.manualFoldActiveCount.coerceIn(0, manualFoldStack.size)
        usesExpandedFoldSnapshotBaseline = dto.usesExpandedFoldSnapshot && isFolded && manualFoldActiveCount == 0
        expandedFoldSnapshotEdited = false
        resetTransform()
        syncManualFoldTopFields()
        if (manualFoldActiveCount > 0) {
            mainPath = dto.mainPath.toPath()
            refreshManualFoldedCompositeIfNeeded()
        }
        if (isFolded && preFoldPaperPath == null) {
            preFoldPaperPath = Path(buildUnfoldBasePath(currentCanvasSpec))
        }
        if (isFolded && foldedBasePath == null) {
            foldedBasePath = Path(mainPath)
        }
        undoStack.clear()
        redoStack.clear()
        if (
            targetCanvasWidth > 0 &&
            targetCanvasHeight > 0 &&
            (targetCanvasWidth != canvasWidth || targetCanvasHeight != canvasHeight)
        ) {
            resizeCanvas(targetCanvasWidth, targetCanvasHeight)
        } else {
            resetTransform()
        }
        strokeActive = false
        strokePendingEntry = false
        drawingPath.reset()
        updatePaperRegion()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        saveSnapshot()
        bumpRenderVersion()
    }

    fun restoreSessionState(sessionState: SessionState) {
        canvasWidth = sessionState.canvasWidth
        canvasHeight = sessionState.canvasHeight
        selectedShape = sessionState.selectedShape
        selectedTool = sessionState.selectedTool
        selectedEraserSize = sessionState.selectedEraserSize
        selectedPaperColor = sessionState.selectedPaperColor
        foldMode = sessionState.foldMode
        currentCanvasSpec = canvasSpecFor(
            foldMode = sessionState.foldMode,
            canvasMode = sessionState.selectedCanvasMode,
            selectedShape = sessionState.selectedShape
        )
        isFolded = sessionState.isFolded
        renderVersionInternal = sessionState.renderVersion
        preFoldPaperPath = sessionState.preFoldPaperPath?.let(::Path)
        preFoldSketchBitmap = sessionState.preFoldSketchBitmap.deepCopy()
        foldedBasePath = sessionState.foldedBasePath?.let(::Path)
        foldedBaseSketchBitmap = sessionState.foldedBaseSketchBitmap.deepCopy()
        manualFoldedPath = sessionState.manualFoldedPath?.let(::Path)
        manualUnfoldedPath = sessionState.manualUnfoldedPath?.let(::Path)
        manualUnfoldedSketchBitmap = sessionState.manualUnfoldedSketchBitmap.deepCopy()
        manualCrease = sessionState.manualCrease
        manualFoldedCompositeBitmap = sessionState.manualFoldedCompositeBitmap.deepCopy()
        manualFoldStack = sessionState.manualFoldStack.map(::copyManualFoldRecord).toMutableList()
        manualFoldActiveCount = sessionState.manualFoldActiveCount.coerceIn(0, manualFoldStack.size)
        usesExpandedFoldSnapshotBaseline = sessionState.usesExpandedFoldSnapshotBaseline
        expandedFoldSnapshotEdited = sessionState.expandedFoldSnapshotEdited
        syncManualFoldTopFields()

        eraserPaint.strokeWidth = selectedEraserSize.strokeWidth
        eraserPreviewPaint.strokeWidth = selectedEraserSize.previewWidth
        applyPaperColor(selectedPaperColor)

        if (canvasWidth <= 0 || canvasHeight <= 0) {
            mainPath = Path()
            sketchBitmap = null
            sketchCanvas = null
            undoStack.clear()
            redoStack.clear()
            resetTransform()
            invalidateDisplayMatrices(baseMatrixChanged = true)
            bumpRenderVersion()
            return
        }

        centerX = canvasWidth / 2f
        centerY = canvasHeight / 2f
        radius = minOf(canvasWidth, canvasHeight) / 2f * 0.85f
        paperBounds.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        mainPath = Path(sessionState.mainPath)
        sketchBitmap = sessionState.sketchBitmap.deepCopy()
            ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        sketchCanvas = Canvas(sketchBitmap!!)
        transformMatrix.setValues(sessionState.transformValues)

        undoStack.clear()
        undoStack += sessionState.undoStack.map(::copyHistorySnapshot)
        redoStack.clear()
        redoStack += sessionState.redoStack.map(::copyHistorySnapshot)

        strokeActive = false
        strokePendingEntry = false
        drawingPath.reset()
        updatePaperRegion()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        bumpRenderVersion()
    }

    fun attachSize(width: Int, height: Int, canvasMarginPx: Float = paperCanvasMarginPx) {
        if (width <= 0 || height <= 0) return
        val previousMarginPx = paperCanvasMarginPx
        paperCanvasMarginPx = canvasMarginPx.coerceAtLeast(0f)
        if (width == canvasWidth && height == canvasHeight) {
            if (previousMarginPx != paperCanvasMarginPx) {
                invalidateDisplayMatrices(baseMatrixChanged = true)
                bumpRenderVersion()
            }
            return
        }

        if (canvasWidth > 0 && canvasHeight > 0) {
            resizeCanvas(width, height)
            return
        }

        canvasWidth = width
        canvasHeight = height
        centerX = width / 2f
        centerY = height / 2f
        radius = minOf(width, height) / 2f * 0.85f
        paperBounds.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        paperRegion = Region(0, 0, width, height)
        resetTransform()

        sketchBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        sketchCanvas = Canvas(sketchBitmap!!)
        rebuildInitialPaperPath()
    }

    fun setTool(tool: EditTool) {
        selectedTool = tool
        bumpRenderVersion()
    }

    fun setEraserSize(size: EraserSize) {
        if (selectedEraserSize == size) return
        selectedEraserSize = size
        eraserPaint.strokeWidth = size.strokeWidth
        eraserPreviewPaint.strokeWidth = size.previewWidth
        bumpRenderVersion()
    }

    fun setPaperColor(color: Int) {
        if (selectedPaperColor == color) return
        selectedPaperColor = color
        applyPaperColor(color)
        refreshManualFoldedCompositeIfNeeded()
        recolorHistorySnapshots(color)
        bumpRenderVersion()
    }

    fun setShape(shape: PaperShape, recordHistory: Boolean = true) {
        if (selectedShape == shape) return
        val previousShape = selectedShape
        selectedShape = shape
        updatePaperShapePreservingContent(
            previousShape = previousShape,
            recordHistory = recordHistory
        )
    }

    fun clearCanvas() {
        resetAll()
    }

    fun clearCanvasPreservingFoldSelection() {
        val preservedFoldMode = foldMode
        val preservedCanvasMode = currentCanvasSpec.canvasMode
        val preservedFoldedState = isFolded

        selectedTool = EditTool.SCISSORS
        selectedEraserSize = EraserSize.MEDIUM
        eraserPaint.strokeWidth = selectedEraserSize.strokeWidth
        eraserPreviewPaint.strokeWidth = selectedEraserSize.previewWidth
        selectedPaperColor = CreationPaperDefaults.DEFAULT_PAPER_COLOR
        applyPaperColor(selectedPaperColor)
        preFoldPaperPath = null
        preFoldSketchBitmap = null
        foldedBasePath = null
        foldedBaseSketchBitmap = null
        manualFoldedPath = null
        manualUnfoldedPath = null
        manualUnfoldedSketchBitmap = null
        manualCrease = null
        manualFoldedCompositeBitmap = null
        manualFoldStack.clear()
        manualFoldActiveCount = 0
        usesExpandedFoldSnapshotBaseline = false
        expandedFoldSnapshotEdited = false
        loadedBitmap = null
        isFolded = false
        foldMode = preservedFoldMode
        currentCanvasSpec = canvasSpecFor(
            foldMode = preservedFoldMode,
            canvasMode = preservedCanvasMode,
            selectedShape = selectedShape
        )
        rebuildPaperPath(clearSketch = true, resetHistory = true)

        if (preservedFoldedState && foldMode != FoldMode.NONE) {
            enterFoldedState()
            saveSnapshot()
            bumpRenderVersion()
        }
    }

    fun clearSketchLayer() {
        sketchBitmap?.eraseColor(Color.TRANSPARENT)
        preFoldSketchBitmap = null
        foldedBaseSketchBitmap = null
        manualUnfoldedSketchBitmap = null
        manualFoldedCompositeBitmap = null
        manualFoldStack.replaceAll { record ->
                record.copy(
                    unfoldedSketchBitmap = null,
                    foldedSketchBitmap = null,
                    foldedCompositeBitmap = null
                )
        }
        loadedBitmap = null
        syncManualFoldTopFields()
        saveSnapshot()
        bumpRenderVersion()
    }

    fun resetAll() {
        selectedTool = EditTool.SCISSORS
//        selectedShape = PaperShape.SQUARE
        selectedEraserSize = EraserSize.MEDIUM
        eraserPaint.strokeWidth = selectedEraserSize.strokeWidth
        eraserPreviewPaint.strokeWidth = selectedEraserSize.previewWidth
        selectedPaperColor = CreationPaperDefaults.DEFAULT_PAPER_COLOR
        applyPaperColor(selectedPaperColor)
        foldMode = FoldMode.SIX_PART
        currentCanvasSpec = FoldCanvasRegistry.getCanvasSpec(FoldMode.SIX_PART, CanvasMode.SECTOR)
        isFolded = false
        preFoldPaperPath = null
        preFoldSketchBitmap = null
        foldedBasePath = null
        foldedBaseSketchBitmap = null
        manualFoldedPath = null
        manualUnfoldedPath = null
        manualUnfoldedSketchBitmap = null
        manualCrease = null
        manualFoldedCompositeBitmap = null
        manualFoldStack.clear()
        manualFoldActiveCount = 0
        usesExpandedFoldSnapshotBaseline = false
        expandedFoldSnapshotEdited = false
        loadedBitmap = null
        rebuildInitialPaperPath()
        resetTransform()
    }

    fun loadBitmap(bitmap: Bitmap?) {
        loadedBitmap = bitmap
        bumpRenderVersion()
    }

    fun getBitmap(): Bitmap? {
        if (canvasWidth <= 0 || canvasHeight <= 0) return null
        val output = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val outputCanvas = Canvas(output)
        if (isManualCreaseFolded()) {
            drawPaperContent(outputCanvas, mainPath)
            sketchBitmap?.let { outputCanvas.drawBitmap(it, 0f, 0f, null) }
            return output
        }
        drawPaperContent(outputCanvas, mainPath)
        sketchBitmap?.let { outputCanvas.drawBitmap(it, 0f, 0f, null) }
        return output
    }

    fun getExpandedBitmap(): Bitmap? {
        if (canvasWidth <= 0 || canvasHeight <= 0) return null

        if (isManualCreaseFolded()) {
            val output = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
            val outputCanvas = Canvas(output)
            val expandedPath = manualUnfoldedPath ?: return null
            drawPaperContent(outputCanvas, expandedPath)
            manualUnfoldedSketchBitmap?.let { bitmap ->
                outputCanvas.drawBitmap(bitmap, 0f, 0f, null)
            }
            return output
        }

        val exportPaperPath = if (isFolded) buildExpandedPaperPath() else Path(mainPath)
        val exportSketchBitmap = if (isFolded) {
            preFoldSketchBitmap.deepCopy()
        } else {
            sketchBitmap.deepCopy()
        }

        val output = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val outputCanvas = Canvas(output)
        drawPaperContent(outputCanvas, exportPaperPath)
        exportSketchBitmap?.let { bitmap ->
            outputCanvas.drawBitmap(bitmap, 0f, 0f, null)
        }
        return output
    }

    fun patternPlacementCenter(): Offset {
        return if (canvasWidth > 0 && canvasHeight > 0) {
            Offset(
                x = centerX,
                y = centerY
            )
        } else {
            Offset.Zero
        }
    }

    fun patternPlacementMaxSize(): Float {
        return if (canvasWidth > 0 && canvasHeight > 0) {
            val bounds = currentPaperDisplayBounds()
            minOf(bounds.width(), bounds.height()) * 0.9f
        } else {
            320f
        }
    }

    fun displayPointToCanvas(point: Offset): Offset = mapPointToCanvas(point)

    fun canvasPointToDisplay(point: Offset): Offset {
        val values = floatArrayOf(point.x, point.y)
        currentDisplayMatrix().mapPoints(values)
        return Offset(values[0], values[1])
    }

    fun canvasPathToDisplay(path: Path): Path {
        return Path(path).apply {
            transform(currentDisplayMatrix())
        }
    }

    fun displayPathToCanvas(path: Path): Path {
        return Path(path).apply {
            currentDisplayMatrix().invert(inverseMatrix)
            transform(inverseMatrix)
        }
    }

    fun applyPatternCut(patternPath: Path) {
        if (canvasWidth == 0 || canvasHeight == 0) return
        truncateManualFoldHistoryToActiveCount()
        markExpandedFoldSnapshotEdited()
        mainPath.op(patternPath, Path.Op.DIFFERENCE)
        sketchCanvas?.drawPath(patternPath, clearFillPaint)
        updateManualFoldRecordAfterCut()
        syncCurrentPathToManualFoldIfNeeded()
        refreshManualFoldedCompositeIfNeeded()
        updatePaperRegion()
        saveSnapshot()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        bumpRenderVersion()
    }

    fun importSketchBitmap(
        bitmap: Bitmap,
        clearExistingSketch: Boolean
    ): Boolean {
        if (canvasWidth <= 0 || canvasHeight <= 0 || bitmap.width <= 0 || bitmap.height <= 0) return false
        if (isManualCreaseFolded()) return false

        val targetPath = if (isFolded) {
            preFoldPaperPath ?: buildUnfoldBasePath(currentCanvasSpec)
        } else {
            mainPath
        }
        val targetBitmap = if (isFolded) {
            preFoldSketchBitmap.deepCopy() ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        } else {
            sketchBitmap ?: return false
        }
        val targetCanvas = Canvas(targetBitmap)
        val currentBounds = RectF().also { targetPath.computeBounds(it, true) }
        if (currentBounds.isEmpty) return false

        truncateManualFoldHistoryToActiveCount()
        if (clearExistingSketch) {
            targetBitmap.eraseColor(Color.TRANSPARENT)
        }

        val insetX = currentBounds.width() * IMPORT_SKETCH_INSET_RATIO
        val insetY = currentBounds.height() * IMPORT_SKETCH_INSET_RATIO
        val availableWidth = (currentBounds.width() - insetX * 2f).coerceAtLeast(1f)
        val availableHeight = (currentBounds.height() - insetY * 2f).coerceAtLeast(1f)
        val scale = minOf(
            availableWidth / bitmap.width.toFloat(),
            availableHeight / bitmap.height.toFloat()
        )
        val drawWidth = bitmap.width * scale
        val drawHeight = bitmap.height * scale
        val destRect = RectF(
            currentBounds.centerX() - drawWidth / 2f,
            currentBounds.centerY() - drawHeight / 2f,
            currentBounds.centerX() + drawWidth / 2f,
            currentBounds.centerY() + drawHeight / 2f
        )

        targetCanvas.drawBitmap(bitmap, null, destRect, importedSketchPaint)
        if (isFolded) {
            preFoldPaperPath = Path(targetPath)
            preFoldSketchBitmap = clipBitmapToPath(targetBitmap, targetPath) ?: targetBitmap
            val foldedBoundary = foldedBasePath ?: createCanvasBoundaryPath(currentCanvasSpec)
            foldedBasePath = Path(foldedBoundary)
            foldedBaseSketchBitmap = clipBitmapToPath(preFoldSketchBitmap, foldedBoundary)
            sketchBitmap = clipBitmapToPath(preFoldSketchBitmap, mainPath)
                ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
            sketchCanvas = Canvas(sketchBitmap!!)
        } else {
            sketchBitmap = targetBitmap
            sketchCanvas = targetCanvas
            clipSketchToPaper()
        }
        updatePaperRegion()
        saveSnapshot()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        bumpRenderVersion()
        return true
    }

    fun setFoldCanvasSpec(spec: FoldCanvasSpec, forceRebuild: Boolean = false) {
        val previousSpec = currentCanvasSpec
        if (!forceRebuild &&
            currentCanvasSpec.foldType == spec.foldType &&
            currentCanvasSpec.foldMode == spec.foldMode &&
            currentCanvasSpec.canvasMode == spec.canvasMode &&
            currentCanvasSpec.shapeType == spec.shapeType &&
            currentCanvasSpec.basePaperShapeOverride == spec.basePaperShapeOverride &&
            currentCanvasSpec.sectorParameters == spec.sectorParameters &&
            currentCanvasSpec.polygonPoints == spec.polygonPoints &&
            currentCanvasSpec.symmetryInfo == spec.symmetryInfo
        ) {
            return
        }
        if (canvasWidth == 0 || canvasHeight == 0) {
            currentCanvasSpec = spec
            foldMode = spec.foldMode
            return
        }

        val preservedRemovedArea = if (isFolded) {
            unfoldLogic(saveSnapshotAfterRestore = false)
            captureRemovedArea(
                basePath = buildUnfoldBasePath(previousSpec),
                contentPath = mainPath
            )
        } else {
            captureRemovedArea(
                basePath = buildUnfoldBasePath(previousSpec),
                contentPath = mainPath
            )
        }

        currentCanvasSpec = spec
        foldMode = spec.foldMode

        if (foldMode == FoldMode.NONE) {
            enterUnfoldedState(preservedRemovedArea)
        } else {
            enterFoldedState(preservedRemovedArea)
        }
        resetTransform()
        bumpRenderVersion()
    }

    fun getDisplayBitmap(): Bitmap? {
        if (canvasWidth <= 0 || canvasHeight <= 0) return null
        val output = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val outputCanvas = Canvas(output)
        render(outputCanvas)
        return output
    }

    fun selectFoldMode(mode: FoldMode) {
        if (canvasWidth == 0 || canvasHeight == 0 || mode == FoldMode.NONE) return
        setFoldCanvasSpec(
            FoldCanvasRegistry.getCanvasSpec(
                foldMode = mode,
                canvasMode = currentCanvasSpec.canvasMode
            )
        )
    }

    fun toggleFold() {
        if (isManualCreaseFolded()) {
            expandManualCreaseFold()
            resetTransform()
            bumpRenderVersion()
            return
        }
        if (foldMode == FoldMode.NONE) return
        if (isFolded) {
            unfoldLogic(saveSnapshotAfterRestore = false)
        } else if (currentCanvasSpec.foldType == FoldType.CONTINUOUS_HALF_FOLD) {
            foldContinuousHalfFoldFromUnfoldedState()
        } else {
            foldLogic(captureRemovedAreaFromCurrentUnfoldedState())
        }
        resetTransform()
        bumpRenderVersion()
    }

    fun startStroke(point: Offset) {
        if (canvasWidth == 0 || canvasHeight == 0) return
        val mappedPoint = mapPointToCanvas(point)
        if (!isPointInsideCanvas(mappedPoint)) {
            strokeActive = false
            strokePendingEntry = false
            return
        }
        strokeActive = true
        strokePendingEntry = !canStartStrokeOnPaper(mappedPoint)
        drawingPath.reset()
        lastPointerX = mappedPoint.x
        lastPointerY = mappedPoint.y
        lastPathX = mappedPoint.x
        lastPathY = mappedPoint.y
        if (!strokePendingEntry) {
            beginStrokeAt(mappedPoint)
        }
        bumpRenderVersion()
    }

    fun appendStroke(point: Offset) {
        if (!strokeActive) return
        val mappedPoint = mapPointToCanvas(point)
        if (!isPointInsideCanvas(mappedPoint)) {
            lastPointerX = mappedPoint.x
            lastPointerY = mappedPoint.y
            return
        }

        if (strokePendingEntry) {
            if (!canStartStrokeOnPaper(mappedPoint)) {
                lastPointerX = mappedPoint.x
                lastPointerY = mappedPoint.y
                return
            }
            val entryPoint = findStrokeEntryPoint(
                from = Offset(lastPointerX, lastPointerY),
                to = mappedPoint
            )
            beginStrokeAt(entryPoint)
            appendSmoothedPoint(mappedPoint)
            lastPointerX = mappedPoint.x
            lastPointerY = mappedPoint.y
            bumpRenderVersion()
            return
        }

        val pathChanged = appendSmoothedPoint(mappedPoint)
        lastPointerX = mappedPoint.x
        lastPointerY = mappedPoint.y
        if (pathChanged) {
            bumpRenderVersion()
        }
    }

    fun endStroke() {
        if (!strokeActive) return
        if (strokePendingEntry) {
            strokeActive = false
            strokePendingEntry = false
            drawingPath.reset()
            bumpRenderVersion()
            return
        }
        if (drawingPath.isEmpty) {
            strokeActive = false
            strokePendingEntry = false
            drawingPath.reset()
            bumpRenderVersion()
            return
        }
        when (selectedTool) {
            EditTool.SCISSORS -> {
                if (finalizeStrokePath()) {
                    drawingPath.close()
                    performCut()
                }
            }
            EditTool.PENCIL, EditTool.ERASER -> {
                if (finalizeStrokePath()) {
                    applySketch()
                    saveSnapshot()
                }
            }
        }
        strokeActive = false
        strokePendingEntry = false
        drawingPath.reset()
        bumpRenderVersion()
    }

    fun transform(centroid: Offset, pan: Offset, zoom: Float) {
        if (canvasWidth == 0 || canvasHeight == 0) return
        if (strokeActive) {
            endStroke()
        }

        transformMatrix.getValues(matrixValues)
        val currentScale = matrixValues[Matrix.MSCALE_X]
        var clampedZoom = zoom
        if (currentScale * clampedZoom < 0.5f) {
            clampedZoom = 0.5f / currentScale
        }
        if (currentScale * clampedZoom > 5f) {
            clampedZoom = 5f / currentScale
        }

        transformMatrix.postTranslate(pan.x, pan.y)
        transformMatrix.postScale(clampedZoom, clampedZoom, centroid.x, centroid.y)
        invalidateDisplayMatrices()
        bumpRenderVersion()
    }

    fun undo() {
        if (undoStack.size <= 1) return
        val foldViewState = currentFoldViewState()
        val current = undoStack.removeAt(undoStack.lastIndex)
        redoStack += current
        restoreSnapshot(undoStack.last())
        restoreFoldViewState(foldViewState)
        editRevisionInternal++
        bumpRenderVersion()
    }

    fun redo() {
        val snapshot = redoStack.removeLastOrNull() ?: return
        val foldViewState = currentFoldViewState()
        undoStack += snapshot.copy(
            paperPath = Path(snapshot.paperPath),
            sketchBitmap = snapshot.sketchBitmap.deepCopy(),
            selectedCanvasMode = snapshot.selectedCanvasMode
        )
        restoreSnapshot(snapshot)
        restoreFoldViewState(foldViewState)
        editRevisionInternal++
        bumpRenderVersion()
    }

    fun render(canvas: Canvas) {
        if (canvasWidth == 0 || canvasHeight == 0) return
        canvas.save()
        canvas.concat(currentDisplayMatrix())
        var renderedBase = false
        if (isManualCreaseFolded()) {
            drawPaperContent(canvas, mainPath)
            renderedBase = true
            sketchBitmap?.let { bitmap ->
                canvas.drawBitmap(bitmap, 0f, 0f, null)
            }
        }
        if (!renderedBase) {
            drawPaperContent(canvas, mainPath)
            sketchBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        }
        if (!drawingPath.isEmpty) {
            when (selectedTool) {
                EditTool.SCISSORS -> {
                    val previewPath = currentPreviewPath()
                    canvas.drawPath(previewPath, selectionPaint)
                    canvas.drawPath(previewPath, strokePaint)
                }
                EditTool.PENCIL -> {
                    canvas.save()
                    canvas.clipPath(mainPath)
                    canvas.drawPath(drawingPath, brushPaint)
                    canvas.restore()
                }
                EditTool.ERASER -> {
                    canvas.save()
                    canvas.clipPath(mainPath)
                    canvas.drawPath(drawingPath, eraserPreviewPaint)
                    canvas.restore()
                }
            }
        }
        canvas.restore()
    }

    fun renderStaticPreviewBase(
        canvas: Canvas,
        staticPolygon: List<Offset>
    ) {
        if (canvasWidth == 0 || canvasHeight == 0 || staticPolygon.size < 3) return
        val staticPath = Path().apply {
            moveTo(staticPolygon.first().x, staticPolygon.first().y)
            staticPolygon.drop(1).forEach { point ->
                lineTo(point.x, point.y)
            }
            close()
        }
        canvas.save()
        canvas.concat(currentDisplayMatrix())
        drawPaperContent(canvas, staticPath)
        sketchBitmap?.let { bitmap ->
            canvas.save()
            canvas.clipPath(staticPath)
            canvas.drawBitmap(bitmap, 0f, 0f, null)
            canvas.restore()
        }
        canvas.restore()
    }

    fun paperCanvasSnapshot(): PaperCanvasSnapshot? {
        if (canvasWidth == 0 || canvasHeight == 0) return null
        val currentBounds = currentPaperBounds()
        return PaperCanvasSnapshot(
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            selectedShape = selectedShape,
            paperColor = selectedPaperColor,
            isFolded = isFolded,
            paperLeft = currentBounds.left,
            paperTop = currentBounds.top,
            paperRight = currentBounds.right,
            paperBottom = currentBounds.bottom
        )
    }

    fun currentPaperPolygon(): List<Offset> {
        if (canvasWidth == 0 || canvasHeight == 0 || mainPath.isEmpty) return emptyList()
        val approximation = mainPath.approximate(0.8f)
        if (approximation.size < 3) return emptyList()
        val contours = mutableListOf<MutableList<Offset>>()
        var currentContour = mutableListOf<Offset>()
        var previousFraction = -1f
        var index = 0
        while (index <= approximation.lastIndex - 2) {
            val fraction = approximation[index]
            val point = Offset(approximation[index + 1], approximation[index + 2])
            if (fraction < previousFraction && currentContour.isNotEmpty()) {
                contours += currentContour
                currentContour = mutableListOf()
            }
            val last = currentContour.lastOrNull()
            if (last == null || distanceSquared(last, point) > 1f) {
                currentContour += point
            }
            previousFraction = fraction
            index += 3
        }
        if (currentContour.isNotEmpty()) {
            contours += currentContour
        }
        return contours
            .map(::dedupePolygon)
            .filter { it.size >= 3 }
            .maxByOrNull(::polygonAreaMagnitude)
            ?: emptyList()
    }

    fun isManualCreaseFolded(): Boolean {
        return manualFoldActiveCount > 0 && isFolded && manualFoldedPath != null && manualUnfoldedPath != null
    }

    fun buildManualCreaseFoldCompositeBitmap(
        staticPolygon: List<Offset>,
        movingPolygon: List<Offset>,
        mirroredMovingPolygon: List<Offset>,
        crease: FoldCrease,
        direction: FoldDirection
    ): Bitmap? {
        if (canvasWidth == 0 || canvasHeight == 0) return null
        val visiblePaths = buildManualCreaseVisiblePaths(
            sourcePath = mainPath,
            crease = crease,
            direction = direction
        )
        if (visiblePaths.staticPath.isEmpty || visiblePaths.movingPath.isEmpty) {
            if (staticPolygon.size < 3 || movingPolygon.size < 3 || mirroredMovingPolygon.size < 3) {
                return null
            }
        }

        return buildManualCreaseFoldCompositeBitmap(
            visiblePaths = visiblePaths,
            crease = crease,
            direction = direction
        )
    }

    private fun buildManualCreaseFoldCompositeBitmap(
        visiblePaths: ManualCreaseVisiblePaths,
        crease: FoldCrease,
        direction: FoldDirection
    ): Bitmap? {
        if (canvasWidth == 0 || canvasHeight == 0) return null
        if (visiblePaths.staticPath.isEmpty && visiblePaths.movingPath.isEmpty) return null

        return Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888).also { bitmap ->
            val outputCanvas = Canvas(bitmap)
            if (!visiblePaths.staticPath.isEmpty) {
                drawPaperContent(outputCanvas, visiblePaths.staticPath)
            }
            if (!visiblePaths.movingPath.isEmpty) {
                drawPaperContent(outputCanvas, visiblePaths.movingPath)
            }
        }
    }

    private fun buildManualCreaseFoldCompositeBitmap(
        sourcePath: Path,
        crease: FoldCrease,
        direction: FoldDirection
    ): Bitmap? {
        val visiblePaths = buildManualCreaseVisiblePaths(
            sourcePath = sourcePath,
            crease = crease,
            direction = direction
        )
        return buildManualCreaseFoldCompositeBitmap(
            visiblePaths = visiblePaths,
            crease = crease,
            direction = direction
        )
    }

    fun commitManualCreaseFold(
        foldedPolygons: List<List<Offset>>,
        crease: FoldCrease,
        direction: FoldDirection,
        foldedCompositeBitmap: Bitmap?
    ) {
        if (canvasWidth == 0 || canvasHeight == 0) return
        val sourceSketch = currentSketchCopy()
        saveActiveManualFoldSketch(sourceSketch)
        truncateManualFoldHistoryToActiveCount()
        val visiblePaths = buildManualCreaseVisiblePaths(
            sourcePath = mainPath,
            crease = crease,
            direction = direction
        )
        val foldedPath = when {
            !visiblePaths.staticPath.isEmpty && !visiblePaths.movingPath.isEmpty -> {
                Path(visiblePaths.staticPath).apply {
                    op(visiblePaths.movingPath, Path.Op.UNION)
                }
            }

            else -> {
                val normalizedPolygons = foldedPolygons.filter { it.size >= 3 }
                if (normalizedPolygons.isEmpty()) return
                normalizedPolygons
                    .map(::buildClosedPolygonPath)
                    .reduce { acc, path ->
                        Path(acc).apply {
                            op(path, Path.Op.UNION)
                        }
                    }
                    .let(::Path)
            }
        }
        manualFoldStack += ManualCreaseFoldRecord(
            foldedPath = Path(foldedPath),
            unfoldedPath = Path(mainPath),
            unfoldedSketchBitmap = sourceSketch,
            foldedSketchBitmap = emptySketchBitmap(),
            crease = crease,
            direction = direction,
            foldedCompositeBitmap = foldedCompositeBitmap.deepCopy()
        )
        manualFoldActiveCount = manualFoldStack.size
        syncManualFoldTopFields()
        mainPath = Path(foldedPath)
        sketchBitmap = emptySketchBitmap()
        sketchCanvas = Canvas(sketchBitmap!!)
        isFolded = true
        updatePaperRegion()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        bumpRenderVersion()
    }

    private data class ManualCreaseVisiblePaths(
        val staticPath: Path,
        val movingPath: Path
    )

    private fun buildManualCreaseVisiblePaths(
        sourcePath: Path,
        crease: FoldCrease,
        direction: FoldDirection
    ): ManualCreaseVisiblePaths {
        if (sourcePath.isEmpty) {
            return ManualCreaseVisiblePaths(Path(), Path())
        }
        val keepPositiveSideForMoving = direction == FoldDirection.POSITIVE_NORMAL
        val staticPath = clipPathByCreaseSide(
            path = sourcePath,
            crease = crease,
            keepPositiveSide = !keepPositiveSideForMoving
        )
        val movingSourcePath = clipPathByCreaseSide(
            path = sourcePath,
            crease = crease,
            keepPositiveSide = keepPositiveSideForMoving
        )
        val mirroredMovingPath = reflectPathAcrossCrease(movingSourcePath, crease)
        return ManualCreaseVisiblePaths(
            staticPath = staticPath,
            movingPath = mirroredMovingPath
        )
    }

    private fun buildManualCreaseFoldPath(
        sourcePath: Path,
        crease: FoldCrease,
        direction: FoldDirection
    ): Path {
        val visiblePaths = buildManualCreaseVisiblePaths(
            sourcePath = sourcePath,
            crease = crease,
            direction = direction
        )
        return when {
            visiblePaths.staticPath.isEmpty && visiblePaths.movingPath.isEmpty -> Path()
            visiblePaths.staticPath.isEmpty -> Path(visiblePaths.movingPath)
            visiblePaths.movingPath.isEmpty -> Path(visiblePaths.staticPath)
            else -> Path(visiblePaths.staticPath).apply {
                op(visiblePaths.movingPath, Path.Op.UNION)
            }
        }
    }

    private fun buildClosedPolygonPath(polygon: List<Offset>): Path {
        return Path().apply {
            moveTo(polygon.first().x, polygon.first().y)
            polygon.drop(1).forEach { point ->
                lineTo(point.x, point.y)
            }
            close()
        }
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

    private fun polygonAreaMagnitude(points: List<Offset>): Float {
        if (points.size < 3) return 0f
        var areaTwice = 0f
        points.indices.forEach { index ->
            val current = points[index]
            val next = points[(index + 1) % points.size]
            areaTwice += current.x * next.y - next.x * current.y
        }
        return kotlin.math.abs(areaTwice) / 2f
    }

    private fun distanceSquared(a: Offset, b: Offset): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return dx * dx + dy * dy
    }

    private fun buildFoldedRemovedArea(
        removedArea: Path,
        crease: FoldCrease,
        direction: FoldDirection
    ): Path {
        if (removedArea.isEmpty) return Path()
        val keepPositiveSideForMoving = direction == FoldDirection.POSITIVE_NORMAL
        val movingRemovedArea = clipPathByCreaseSide(
            path = removedArea,
            crease = crease,
            keepPositiveSide = keepPositiveSideForMoving
        )
        val staticRemovedArea = clipPathByCreaseSide(
            path = removedArea,
            crease = crease,
            keepPositiveSide = !keepPositiveSideForMoving
        )
        val reflectedMovingRemovedArea = reflectPathAcrossCrease(movingRemovedArea, crease)
        return Path(staticRemovedArea).apply {
            op(reflectedMovingRemovedArea, Path.Op.UNION)
        }
    }

    private fun clipPathByCreaseSide(
        path: Path,
        crease: FoldCrease,
        keepPositiveSide: Boolean
    ): Path {
        if (path.isEmpty) return Path()
        val halfPlane = buildCreaseHalfPlanePath(crease, keepPositiveSide)
        return Path(path).apply {
            op(halfPlane, Path.Op.INTERSECT)
        }
    }

    private fun buildCreaseHalfPlanePath(
        crease: FoldCrease,
        keepPositiveSide: Boolean
    ): Path {
        val extent = maxOf(canvasWidth, canvasHeight).toFloat() * 3f
        val localRect = if (keepPositiveSide) {
            RectF(-extent, 0f, extent, extent)
        } else {
            RectF(-extent, -extent, extent, 0f)
        }
        val localPath = Path().apply {
            addRect(localRect, Path.Direction.CW)
        }
        val transform = Matrix().apply {
            postRotate(Math.toDegrees(crease.angleRad.toDouble()).toFloat())
            postTranslate(crease.center.x, crease.center.y)
        }
        return localPath.apply {
            transform(transform)
        }
    }

    private fun reflectPathAcrossCrease(path: Path, crease: FoldCrease): Path {
        if (path.isEmpty) return Path()
        val reflectionMatrix = Matrix().apply {
            val angleDeg = Math.toDegrees(crease.angleRad.toDouble()).toFloat()
            postTranslate(-crease.center.x, -crease.center.y)
            postRotate(-angleDeg)
            postScale(1f, -1f)
            postRotate(angleDeg)
            postTranslate(crease.center.x, crease.center.y)
        }
        return Path(path).apply {
            transform(reflectionMatrix)
        }
    }

    fun expandManualCreaseFold() {
        if (manualFoldActiveCount <= 0) return
        saveActiveManualFoldSketch()
        manualFoldActiveCount -= 1
        val restoreRecord = manualFoldStack.getOrNull(manualFoldActiveCount)
            ?: manualFoldStack.firstOrNull()
            ?: return
        if (manualFoldActiveCount > 0) {
            val topIndex = manualFoldActiveCount - 1
            val currentRecord = manualFoldStack[topIndex]
            val restoredPath = Path(restoreRecord.unfoldedPath)
            val restoredSketch = restoreRecord.unfoldedSketchBitmap.deepCopy()
                ?: currentRecord.foldedSketchBitmap.deepCopy()
                ?: emptySketchBitmap()
            val refreshedCompositeBitmap = buildManualCreaseFoldCompositeBitmap(
                sourcePath = currentRecord.unfoldedPath,
                crease = currentRecord.crease,
                direction = currentRecord.direction
            )
            manualFoldStack[topIndex] = currentRecord.copy(
                foldedPath = restoredPath,
                foldedSketchBitmap = restoredSketch.deepCopy(),
                foldedCompositeBitmap = refreshedCompositeBitmap.deepCopy()
            )
            mainPath = Path(restoredPath)
            sketchBitmap = restoredSketch
            sketchCanvas = Canvas(sketchBitmap!!)
            isFolded = true
        } else {
            mainPath = Path(restoreRecord.unfoldedPath)
            val restoredSketch = restoreRecord.unfoldedSketchBitmap.deepCopy()
                ?: emptySketchBitmap()
            sketchBitmap = restoredSketch
            sketchCanvas = Canvas(restoredSketch)
            isFolded = false
        }
        syncManualFoldTopFields()
        updatePaperRegion()
        clipSketchToPaper()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        bumpRenderVersion()
    }

    fun reapplyStoredManualCreaseFold(): Boolean {
        if (manualFoldActiveCount >= manualFoldStack.size) return false
        val sourceSketch = currentSketchCopy()
        saveActiveManualFoldSketch(sourceSketch)
        val record = manualFoldStack[manualFoldActiveCount]
        val sourcePath = Path(mainPath)
        val refreshedFoldedPath = buildManualCreaseFoldPath(
            sourcePath = sourcePath,
            crease = record.crease,
            direction = record.direction
        )
        val refreshedCompositeBitmap = buildManualCreaseFoldCompositeBitmap(
            sourcePath = sourcePath,
            crease = record.crease,
            direction = record.direction
        )
        manualFoldStack[manualFoldActiveCount] = record.copy(
            foldedPath = refreshedFoldedPath,
            unfoldedPath = sourcePath,
            unfoldedSketchBitmap = sourceSketch,
            foldedCompositeBitmap = refreshedCompositeBitmap.deepCopy()
        )
        val foldedSketch = manualFoldStack[manualFoldActiveCount].foldedSketchBitmap.deepCopy()
            ?: emptySketchBitmap()
        manualFoldActiveCount += 1
        mainPath = Path(refreshedFoldedPath)
        sketchBitmap = foldedSketch
        sketchCanvas = Canvas(sketchBitmap!!)
        isFolded = true
        syncManualFoldTopFields()
        updatePaperRegion()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        bumpRenderVersion()
        return true
    }

    private fun rebuildPaperPath(clearSketch: Boolean, resetHistory: Boolean) {
        if (canvasWidth == 0 || canvasHeight == 0) return
        mainPath.reset()
        drawingPath.reset()

        if (clearSketch) {
            sketchBitmap?.eraseColor(Color.TRANSPARENT)
        }
        strokeActive = false
        strokePendingEntry = false

        if (foldMode != FoldMode.NONE && isFolded) {
            mainPath.addPath(createCanvasBoundaryPath(currentCanvasSpec))
        } else {
            mainPath.addPath(buildUnfoldBasePath(currentCanvasSpec))
        }

        if (resetHistory) {
            undoStack.clear()
            redoStack.clear()
            saveSnapshot()
        }
        updatePaperRegion()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        bumpRenderVersion()
    }

    private fun rebuildInitialPaperPath() {
        if (canvasWidth == 0 || canvasHeight == 0) return
        val shouldStartFolded = foldMode != FoldMode.NONE
        isFolded = false
        preFoldPaperPath = null
        preFoldSketchBitmap = null
        foldedBasePath = null
        foldedBaseSketchBitmap = null
        manualFoldedPath = null
        manualUnfoldedPath = null
        manualUnfoldedSketchBitmap = null
        manualCrease = null
        manualFoldedCompositeBitmap = null
        manualFoldStack.clear()
        manualFoldActiveCount = 0
        usesExpandedFoldSnapshotBaseline = false
        expandedFoldSnapshotEdited = false

        rebuildPaperPath(clearSketch = true, resetHistory = false)
        if (shouldStartFolded) {
            enterFoldedState()
        }
        undoStack.clear()
        redoStack.clear()
        saveSnapshot()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        bumpRenderVersion()
    }

    private fun performCut() {
        truncateManualFoldHistoryToActiveCount()
        markExpandedFoldSnapshotEdited()
        mainPath.op(drawingPath, Path.Op.DIFFERENCE)
        sketchCanvas?.drawPath(drawingPath, clearFillPaint)
        saveActiveManualFoldSketch()
        updateManualFoldRecordAfterCut()
        syncCurrentPathToManualFoldIfNeeded()
        refreshManualFoldedCompositeIfNeeded()
        saveSnapshot()
    }

    private fun applySketch() {
        val targetCanvas = sketchCanvas ?: return
        val targetPaint = if (selectedTool == EditTool.ERASER) eraserPaint else brushPaint
        targetCanvas.drawPath(drawingPath, targetPaint)
        if (selectedTool == EditTool.PENCIL) {
            clipSketchToPaper()
        }
        syncFoldSketchSnapshotsAfterSketch(targetPaint)
    }

    private fun syncFoldSketchSnapshotsAfterSketch(targetPaint: Paint) {
        val clippedStrokeArea = buildClippedStrokeArea(drawingPath, targetPaint, mainPath)
            ?: return
        val fillPaint = targetPaint.asFillPaint()
        if (isManualCreaseFolded()) {
            val topIndex = manualFoldActiveCount - 1
            val foldRecord = manualFoldStack.getOrNull(topIndex) ?: return
            manualFoldStack[topIndex] = foldRecord.copy(
                foldedSketchBitmap = currentSketchCopy()
            )
            propagateManualSketchStrokeToUnfoldedLayers(
                foldedStrokeArea = clippedStrokeArea,
                fillPaint = fillPaint
            )
            syncManualFoldTopFields()
            return
        }

        if (!isFolded) return
        val geometry = currentFoldGeometry() ?: return
        val expandedPath = preFoldPaperPath ?: return
        val updatedPreFoldSketch = preFoldSketchBitmap.deepCopy()
            ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        Canvas(updatedPreFoldSketch).drawPath(
            expandPathByFoldSymmetry(clippedStrokeArea, geometry),
            fillPaint
        )
        preFoldSketchBitmap = clipBitmapToPath(
            sourceBitmap = updatedPreFoldSketch,
            clipPath = expandedPath
        ) ?: updatedPreFoldSketch
        foldedBaseSketchBitmap = sketchBitmap.deepCopy()
    }

    private fun propagateManualSketchStrokeToUnfoldedLayers(
        foldedStrokeArea: Path,
        fillPaint: Paint
    ) {
        var strokeAreaForLevel = Path(foldedStrokeArea)
        for (index in (manualFoldActiveCount - 1) downTo 0) {
            if (strokeAreaForLevel.isEmpty) return
            val record = manualFoldStack.getOrNull(index) ?: return
            val unfoldedStrokeArea = mapManualFoldedAreaToUnfolded(
                foldedArea = strokeAreaForLevel,
                record = record
            )
            if (unfoldedStrokeArea.isEmpty) return

            val updatedUnfoldedSketch = record.unfoldedSketchBitmap.deepCopy()
                ?: emptySketchBitmap()
            Canvas(updatedUnfoldedSketch).drawPath(unfoldedStrokeArea, fillPaint)
            val clippedUnfoldedSketch = clipBitmapToPath(
                sourceBitmap = updatedUnfoldedSketch,
                clipPath = record.unfoldedPath
            ) ?: updatedUnfoldedSketch

            manualFoldStack[index] = manualFoldStack[index].copy(
                unfoldedSketchBitmap = clippedUnfoldedSketch
            )
            if (index > 0) {
                val parent = manualFoldStack[index - 1]
                manualFoldStack[index - 1] = parent.copy(
                    foldedSketchBitmap = clippedUnfoldedSketch.deepCopy()
                )
            }
            strokeAreaForLevel = unfoldedStrokeArea
        }
    }

    private fun mapManualFoldedAreaToUnfolded(
        foldedArea: Path,
        record: ManualCreaseFoldRecord
    ): Path {
        val visiblePaths = buildManualCreaseVisiblePaths(
            sourcePath = record.unfoldedPath,
            crease = record.crease,
            direction = record.direction
        )
        val staticArea = Path(foldedArea).apply {
            op(visiblePaths.staticPath, Path.Op.INTERSECT)
        }
        val movingDisplayArea = Path(foldedArea).apply {
            op(visiblePaths.movingPath, Path.Op.INTERSECT)
        }
        val movingOriginalArea = reflectPathAcrossCrease(
            path = movingDisplayArea,
            crease = record.crease
        )
        return Path(staticArea).apply {
            if (!movingOriginalArea.isEmpty) {
                op(movingOriginalArea, Path.Op.UNION)
            }
            op(record.unfoldedPath, Path.Op.INTERSECT)
        }
    }

    private fun buildClippedStrokeArea(path: Path, paint: Paint, clipPath: Path): Path? {
        val strokeArea = Path()
        if (!paint.getFillPath(path, strokeArea) || strokeArea.isEmpty) {
            return null
        }
        strokeArea.op(clipPath, Path.Op.INTERSECT)
        return strokeArea.takeIf { !it.isEmpty }
    }

    private fun Paint.asFillPaint(): Paint {
        return Paint(this).apply {
            style = Paint.Style.FILL
        }
    }

    private fun clipSketchToPaper() {
        val targetCanvas = sketchCanvas ?: return
        val outside = Path().apply {
            addRect(0f, 0f, canvasWidth.toFloat(), canvasHeight.toFloat(), Path.Direction.CW)
            op(mainPath, Path.Op.DIFFERENCE)
        }
        targetCanvas.drawPath(outside, clearFillPaint)
    }

    private fun emptySketchBitmap(): Bitmap {
        return Bitmap.createBitmap(
            canvasWidth.coerceAtLeast(1),
            canvasHeight.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
    }

    private fun currentSketchCopy(): Bitmap {
        return sketchBitmap.deepCopy() ?: emptySketchBitmap()
    }

    private fun saveActiveManualFoldSketch(sketch: Bitmap = currentSketchCopy()) {
        if (manualFoldActiveCount <= 0) return
        val activeIndex = manualFoldActiveCount - 1
        val activeRecord = manualFoldStack.getOrNull(activeIndex) ?: return
        manualFoldStack[activeIndex] = activeRecord.copy(
            foldedSketchBitmap = sketch.deepCopy()
        )
    }

    private fun refreshManualFoldedCompositeIfNeeded() {
        val foldRecord = manualFoldStack.getOrNull(manualFoldActiveCount - 1) ?: return
        if (!isManualCreaseFolded()) return
        val refreshedBitmap = buildManualCreaseFoldCompositeBitmap(
            sourcePath = foldRecord.unfoldedPath,
            crease = foldRecord.crease,
            direction = foldRecord.direction
        )
        manualFoldedCompositeBitmap = refreshedBitmap
        manualFoldStack[manualFoldActiveCount - 1] = foldRecord.copy(
            foldedCompositeBitmap = refreshedBitmap.deepCopy()
        )
        syncManualFoldTopFields()
    }

    private fun updateManualFoldRecordAfterCut() {
        val foldRecord = manualFoldStack.getOrNull(manualFoldActiveCount - 1) ?: return
        if (!isManualCreaseFolded()) return

        var foldedRemovedAreaForLevel = Path(foldRecord.foldedPath).apply {
            op(mainPath, Path.Op.DIFFERENCE)
        }
        if (foldedRemovedAreaForLevel.isEmpty) return

        for (index in (manualFoldActiveCount - 1) downTo 0) {
            val record = manualFoldStack[index]
            val visiblePaths = buildManualCreaseVisiblePaths(
                sourcePath = record.unfoldedPath,
                crease = record.crease,
                direction = record.direction
            )
            val staticCutPath = Path(foldedRemovedAreaForLevel).apply {
                op(visiblePaths.staticPath, Path.Op.INTERSECT)
            }
            val movingDisplayCutPath = Path(foldedRemovedAreaForLevel).apply {
                op(visiblePaths.movingPath, Path.Op.INTERSECT)
            }
            val movingOriginalCutPath = reflectPathAcrossCrease(
                path = movingDisplayCutPath,
                crease = record.crease
            )
            val unfoldedCutPath = Path(staticCutPath).apply {
                if (!movingOriginalCutPath.isEmpty) {
                    op(movingOriginalCutPath, Path.Op.UNION)
                }
            }
            val updatedUnfoldedPath = Path(record.unfoldedPath).apply {
                if (!unfoldedCutPath.isEmpty) {
                    op(unfoldedCutPath, Path.Op.DIFFERENCE)
                }
            }
            val updatedFoldedPath = buildManualCreaseFoldPath(
                sourcePath = updatedUnfoldedPath,
                crease = record.crease,
                direction = record.direction
            )
            val updatedUnfoldedSketchBitmap = (
                record.unfoldedSketchBitmap.deepCopy()
                    ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
            ).also { bitmap ->
                if (!unfoldedCutPath.isEmpty) {
                    Canvas(bitmap).drawPath(unfoldedCutPath, clearFillPaint)
                }
            }
            val updatedCompositeBitmap = buildManualCreaseFoldCompositeBitmap(
                sourcePath = updatedUnfoldedPath,
                crease = record.crease,
                direction = record.direction
            )
            val updatedFoldedSketchBitmap = clipBitmapToPath(
                sourceBitmap = record.foldedSketchBitmap,
                clipPath = updatedFoldedPath
            )

            manualFoldStack[index] = record.copy(
                foldedPath = updatedFoldedPath,
                unfoldedPath = updatedUnfoldedPath,
                unfoldedSketchBitmap = updatedUnfoldedSketchBitmap,
                foldedSketchBitmap = updatedFoldedSketchBitmap,
                foldedCompositeBitmap = updatedCompositeBitmap.deepCopy()
            )

            foldedRemovedAreaForLevel = unfoldedCutPath
        }
        syncManualFoldTopFields()
    }

    private fun syncCurrentPathToManualFoldIfNeeded() {
        if (!isManualCreaseFolded()) return
        val foldedPath = manualFoldedPath ?: return
        mainPath = Path(foldedPath)
        updatePaperRegion()
    }

    private fun markExpandedFoldSnapshotEdited() {
        if (usesExpandedFoldSnapshotBaseline && isFolded && !isManualCreaseFolded()) {
            expandedFoldSnapshotEdited = true
        }
    }

    private fun truncateManualFoldHistoryToActiveCount() {
        if (manualFoldActiveCount >= manualFoldStack.size) return
        while (manualFoldStack.size > manualFoldActiveCount) {
            manualFoldStack.removeLast()
        }
        syncManualFoldTopFields()
    }

    private fun foldLogic(removedArea: Path? = null) {
        enterFoldedState(removedArea)
    }

    private fun foldContinuousHalfFoldFromUnfoldedState() {
        if (canvasWidth == 0 || canvasHeight == 0) return
        val unfoldedPaperPath = Path(mainPath)
        val foldedBoundary = createCanvasBoundaryPath(currentCanvasSpec)
        val removedFromFoldedBase = captureContinuousHalfFoldRemovedAreaFromUnfoldedPaper(unfoldedPaperPath)

        preFoldPaperPath = unfoldedPaperPath
        preFoldSketchBitmap = clipBitmapToPath(sketchBitmap.deepCopy(), preFoldPaperPath!!)
            ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        mainPath = Path(foldedBoundary).apply {
            op(removedFromFoldedBase, Path.Op.DIFFERENCE)
        }
        sketchBitmap = clipBitmapToPath(preFoldSketchBitmap, foldedBoundary)
            ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        sketchCanvas = Canvas(sketchBitmap!!)
        foldedBasePath = Path(mainPath)
        foldedBaseSketchBitmap = sketchBitmap.deepCopy()
        isFolded = true
        usesExpandedFoldSnapshotBaseline = false
        expandedFoldSnapshotEdited = false
        updatePaperRegion()
        invalidateDisplayMatrices(baseMatrixChanged = true)
    }

    private fun buildExpandedPaperPath(): Path {
        val geometry = currentFoldGeometry() ?: return Path(mainPath)
        val basePath = preFoldPaperPath ?: return Path(mainPath)
        val baseFoldedPath = foldedBasePath ?: return Path(mainPath)

        val foldedRemovedArea = Path(baseFoldedPath).apply {
            op(mainPath, Path.Op.DIFFERENCE)
        }
        val expandedRemovedArea = expandPathByFoldSymmetry(
            path = foldedRemovedArea,
            geometry = geometry
        )
        return Path(basePath).apply {
            op(expandedRemovedArea, Path.Op.DIFFERENCE)
        }
    }

    private fun unfoldLogic(saveSnapshotAfterRestore: Boolean = true) {
        val geometry = currentFoldGeometry() ?: return
        val basePath = preFoldPaperPath
        val baseFoldedPath = foldedBasePath
        if (basePath == null || baseFoldedPath == null) {
            isFolded = false
            return
        }

        mainPath = if (usesExpandedFoldSnapshotBaseline && !expandedFoldSnapshotEdited) {
            Path(basePath)
        } else {
            val foldedRemovedArea = Path(baseFoldedPath).apply {
                op(mainPath, Path.Op.DIFFERENCE)
            }
            val expandedRemovedArea = expandPathByFoldSymmetry(
                path = foldedRemovedArea,
                geometry = geometry
            )
            Path(basePath).apply {
                op(expandedRemovedArea, Path.Op.DIFFERENCE)
            }
        }

        val restoredSketch = preFoldSketchBitmap.deepCopy()
            ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        sketchBitmap = restoredSketch
        sketchCanvas = Canvas(restoredSketch)
        isFolded = false
        usesExpandedFoldSnapshotBaseline = false
        expandedFoldSnapshotEdited = false
        preFoldPaperPath = null
        preFoldSketchBitmap = null
        foldedBasePath = null
        foldedBaseSketchBitmap = null
        manualFoldedPath = null
        manualUnfoldedPath = null
        manualUnfoldedSketchBitmap = null
        manualCrease = null
        manualFoldedCompositeBitmap = null
        manualFoldStack.clear()
        manualFoldActiveCount = 0
        updatePaperRegion()
        clipSketchToPaper()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        if (saveSnapshotAfterRestore) {
            saveSnapshot()
        }
    }

    private fun saveSnapshot() {
        if (undoStack.size >= 20) {
            undoStack.removeAt(0)
        }
        undoStack += HistorySnapshot(
            paperPath = Path(mainPath),
            sketchBitmap = sketchBitmap.deepCopy(),
            paperColor = selectedPaperColor,
            shape = selectedShape,
            foldMode = foldMode,
            selectedCanvasMode = currentCanvasSpec.canvasMode,
            isFolded = isFolded,
            preFoldPaperPath = preFoldPaperPath?.let(::Path),
            preFoldSketchBitmap = preFoldSketchBitmap.deepCopy(),
            foldedBasePath = foldedBasePath?.let(::Path),
            foldedBaseSketchBitmap = foldedBaseSketchBitmap.deepCopy(),
            manualFoldedPath = manualFoldedPath?.let(::Path),
            manualUnfoldedPath = manualUnfoldedPath?.let(::Path),
            manualUnfoldedSketchBitmap = manualUnfoldedSketchBitmap.deepCopy(),
            manualCrease = manualCrease,
            manualFoldedCompositeBitmap = manualFoldedCompositeBitmap.deepCopy(),
            manualFoldStack = manualFoldStack.map(::copyManualFoldRecord),
            manualFoldActiveCount = manualFoldActiveCount
        )
        editRevisionInternal++
        redoStack.clear()
    }

    private fun restoreSnapshot(snapshot: HistorySnapshot) {
        selectedPaperColor = snapshot.paperColor
        applyPaperColor(selectedPaperColor)
        selectedShape = snapshot.shape
        foldMode = snapshot.foldMode
        currentCanvasSpec = canvasSpecFor(
            foldMode = snapshot.foldMode,
            canvasMode = snapshot.selectedCanvasMode,
            selectedShape = snapshot.shape
        )
        isFolded = snapshot.isFolded
        preFoldPaperPath = snapshot.preFoldPaperPath?.let(::Path)
        preFoldSketchBitmap = snapshot.preFoldSketchBitmap.deepCopy()
        foldedBasePath = snapshot.foldedBasePath?.let(::Path)
        foldedBaseSketchBitmap = snapshot.foldedBaseSketchBitmap.deepCopy()
        manualFoldedPath = snapshot.manualFoldedPath?.let(::Path)
        manualUnfoldedPath = snapshot.manualUnfoldedPath?.let(::Path)
        manualUnfoldedSketchBitmap = snapshot.manualUnfoldedSketchBitmap.deepCopy()
        manualCrease = snapshot.manualCrease
        manualFoldedCompositeBitmap = snapshot.manualFoldedCompositeBitmap.deepCopy()
        manualFoldStack = snapshot.manualFoldStack.map(::copyManualFoldRecord).toMutableList()
        manualFoldActiveCount = snapshot.manualFoldActiveCount.coerceIn(0, manualFoldStack.size)
        syncManualFoldTopFields()
        mainPath = Path(snapshot.paperPath)
        sketchBitmap = snapshot.sketchBitmap.deepCopy() ?: Bitmap.createBitmap(
            canvasWidth,
            canvasHeight,
            Bitmap.Config.ARGB_8888
        )
        sketchCanvas = Canvas(sketchBitmap!!)
        strokeActive = false
        strokePendingEntry = false
        drawingPath.reset()
        updatePaperRegion()
        invalidateDisplayMatrices(baseMatrixChanged = true)
    }

    private fun currentFoldViewState(): FoldViewState {
        return FoldViewState(
            isFolded = isFolded,
            manualFoldActiveCount = manualFoldActiveCount
        )
    }

    private fun restoreFoldViewState(viewState: FoldViewState) {
        val desiredManualFoldCount = viewState.manualFoldActiveCount
            .coerceIn(0, manualFoldStack.size)

        if (desiredManualFoldCount > 0) {
            while (manualFoldActiveCount > desiredManualFoldCount && isManualCreaseFolded()) {
                expandManualCreaseFold()
            }
            while (manualFoldActiveCount < desiredManualFoldCount) {
                if (!reapplyStoredManualCreaseFold()) break
            }
            return
        }

        while (manualFoldActiveCount > 0 && isManualCreaseFolded()) {
            expandManualCreaseFold()
        }

        if (viewState.isFolded) {
            if (!isFolded && foldMode != FoldMode.NONE) {
                if (currentCanvasSpec.foldType == FoldType.CONTINUOUS_HALF_FOLD) {
                    foldContinuousHalfFoldFromUnfoldedState()
                } else {
                    foldLogic(captureRemovedAreaFromCurrentUnfoldedState())
                }
            }
        } else if (isFolded) {
            unfoldLogic(saveSnapshotAfterRestore = false)
        }
    }

    private fun drawPaperContent(canvas: Canvas, path: Path) {
        canvas.save()
        canvas.drawPath(path, paperShadowPaint)
        canvas.drawPath(path, paperPaint)
        loadedBitmap?.let { bitmap ->
            canvas.clipPath(path)
            canvas.drawBitmap(bitmap, null, paperBounds, null)
        }
        canvas.restore()
    }

    private fun isPointInsideCanvas(point: Offset): Boolean {
        if (canvasWidth <= 0 || canvasHeight <= 0) return false
        return point.x in 0f..canvasWidth.toFloat() && point.y in 0f..canvasHeight.toFloat()
    }

    private fun beginStrokeAt(point: Offset) {
        strokePendingEntry = false
        drawingPath.reset()
        drawingPath.moveTo(point.x, point.y)
        lastPathX = point.x
        lastPathY = point.y
    }

    private fun appendSmoothedPoint(point: Offset): Boolean {
        val dx = point.x - lastPathX
        val dy = point.y - lastPathY
        if (hypot(dx.toDouble(), dy.toDouble()).toFloat() < currentSmoothingThreshold()) {
            return false
        }

        val midX = (lastPathX + point.x) / 2f
        val midY = (lastPathY + point.y) / 2f
        drawingPath.quadTo(lastPathX, lastPathY, midX, midY)
        if (selectedTool == EditTool.PENCIL || selectedTool == EditTool.ERASER) {
            applySketch()
            drawingPath.reset()
            drawingPath.moveTo(midX, midY)
        }
        lastPathX = point.x
        lastPathY = point.y
        return true
    }

    private fun finalizeStrokePath(): Boolean {
        if (drawingPath.isEmpty) {
            return false
        }
        drawingPath.quadTo(lastPathX, lastPathY, lastPathX, lastPathY)
        return true
    }

    private fun currentPreviewPath(): Path {
        // Avoid allocating a copied preview path on every frame. In free mode a
        // stale stroke preview can keep rendering after a gesture conflict, and
        // repeatedly cloning large paths quickly drives the app into GC thrash.
        return drawingPath
    }

    private fun currentSmoothingThreshold(): Float {
        return when (selectedTool) {
            EditTool.SCISSORS -> SCISSORS_SMOOTHING_THRESHOLD
            EditTool.PENCIL, EditTool.ERASER -> BRUSH_SMOOTHING_THRESHOLD
        }
    }

    private fun canStartStrokeOnPaper(point: Offset): Boolean {
        return isPointOnPaper(point, tolerance = 14f)
    }

    private fun findStrokeEntryPoint(from: Offset, to: Offset): Offset {
        if (isPointOnPaper(from, tolerance = 0f)) {
            return from
        }
        if (!isPointOnPaper(to, tolerance = 0f)) {
            return to
        }

        var low = 0f
        var high = 1f
        repeat(16) {
            val mid = (low + high) / 2f
            val candidate = lerp(from, to, mid)
            if (isPointOnPaper(candidate, tolerance = 0f)) {
                high = mid
            } else {
                low = mid
            }
        }
        return lerp(from, to, high)
    }

    private fun isPointOnPaper(point: Offset, tolerance: Float = 0f): Boolean {
        val roundedX = point.x.roundToInt()
        val roundedY = point.y.roundToInt()
        if (paperRegion.contains(roundedX, roundedY)) {
            return true
        }
        if (tolerance <= 0f) {
            return false
        }

        val toleranceInt = tolerance.roundToInt()
        for (dx in -toleranceInt..toleranceInt) {
            for (dy in -toleranceInt..toleranceInt) {
                if (dx * dx + dy * dy > toleranceInt * toleranceInt) continue
                if (paperRegion.contains(roundedX + dx, roundedY + dy)) {
                    return true
                }
            }
        }
        return false
    }

    private fun lerp(start: Offset, end: Offset, fraction: Float): Offset {
        return Offset(
            x = start.x + (end.x - start.x) * fraction,
            y = start.y + (end.y - start.y) * fraction
        )
    }

    private fun mapPointToCanvas(point: Offset): Offset {
        val values = floatArrayOf(point.x, point.y)
        currentDisplayMatrix().invert(inverseMatrix)
        inverseMatrix.mapPoints(values)
        return Offset(values[0], values[1])
    }

    private fun currentDisplayMatrix(): Matrix {
        if (currentDisplayMatrixDirty) {
            if (isFolded && foldMode != FoldMode.NONE) {
                updateFoldedDisplayBaseMatrixIfNeeded()
                currentDisplayMatrixCache.set(foldedDisplayBaseMatrix)
                // User gestures are concatenated after the folded display transform so
                // pinch-pan sensitivity stays consistent with the pre-enlargement behavior.
                currentDisplayMatrixCache.postConcat(transformMatrix)
            } else {
                currentDisplayMatrixCache.set(transformMatrix)
            }
            currentDisplayMatrixDirty = false
        }
        return currentDisplayMatrixCache
    }

    private fun getFoldedDisplayRotation(): Float {
        if (!isFolded || foldMode == FoldMode.NONE) return 0f
        return when (currentCanvasSpec.shapeType) {
            CanvasShapeType.SECTOR -> -(getFoldSweepAngle() / 2f)
            else -> 0f
        }
    }

    private fun updateFoldedDisplayBaseMatrixIfNeeded() {
        if (!foldedDisplayBaseDirty) return

        foldedDisplayBaseMatrix.reset()
        foldedDisplayBaseMatrix.postRotate(getFoldedDisplayRotation(), centerX, centerY)
        val displayBounds = RectF()
        Path(mainPath).apply {
            transform(foldedDisplayBaseMatrix)
            computeBounds(displayBounds, true)
        }
        val scale = computeFoldedDisplayScale(displayBounds)
        foldedDisplayBaseMatrix.postScale(scale, scale, centerX, centerY)
        displayBounds.setEmpty()
        Path(mainPath).apply {
            transform(foldedDisplayBaseMatrix)
            computeBounds(displayBounds, true)
        }
        foldedDisplayBaseMatrix.postTranslate(
            centerX - displayBounds.centerX(),
            centerY - displayBounds.centerY()
        )
        foldedDisplayBaseDirty = false
    }

    private fun resetTransform() {
        if (canvasWidth <= 0 || canvasHeight <= 0) return
        transformMatrix.reset()
        invalidateDisplayMatrices()
    }

    private fun identityTransformValues(): List<Float> {
        val values = FloatArray(9)
        Matrix().getValues(values)
        return values.toList()
    }

    private fun updatePaperRegion() {
        if (canvasWidth <= 0 || canvasHeight <= 0) {
            paperRegion = Region()
            return
        }
        val clipRegion = Region(0, 0, canvasWidth, canvasHeight)
        paperRegion = Region().apply {
            setPath(mainPath, clipRegion)
        }
    }

    private fun getFoldSweepAngle(): Float {
        return currentCanvasSpec.sectorParameters?.sweepAngle
            ?: currentFoldGeometry()?.wedgeSweepAngle
            ?: 360f
    }

    private fun enterFoldedState(removedArea: Path? = null) {
        if (canvasWidth == 0 || canvasHeight == 0) return
        val unfoldBasePath = buildUnfoldBasePath(currentCanvasSpec)
        val removedFromUnfoldedBase = removedArea ?: captureRemovedArea(unfoldBasePath, mainPath)
        val removedFromFoldedBase = if (currentCanvasSpec.foldType == FoldType.CONTINUOUS_HALF_FOLD) {
            collapseContinuousHalfFoldRemovedArea(removedFromUnfoldedBase)
        } else {
            removedFromUnfoldedBase
        }
        preFoldPaperPath = Path(unfoldBasePath).apply {
            op(removedFromUnfoldedBase, Path.Op.DIFFERENCE)
        }
        preFoldSketchBitmap = clipBitmapToPath(sketchBitmap.deepCopy(), preFoldPaperPath!!)
            ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val foldedBoundary = createCanvasBoundaryPath(currentCanvasSpec)
        mainPath = Path(foldedBoundary).apply {
            op(removedFromFoldedBase, Path.Op.DIFFERENCE)
        }
        sketchBitmap = clipBitmapToPath(preFoldSketchBitmap, foldedBoundary)
            ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        sketchCanvas = Canvas(sketchBitmap!!)
        foldedBasePath = Path(mainPath)
        foldedBaseSketchBitmap = sketchBitmap.deepCopy()
        isFolded = true
        usesExpandedFoldSnapshotBaseline = false
        expandedFoldSnapshotEdited = false
        updatePaperRegion()
        invalidateDisplayMatrices(baseMatrixChanged = true)
    }

    private fun enterUnfoldedState(removedArea: Path? = null) {
        if (canvasWidth == 0 || canvasHeight == 0) return
        val unfoldBasePath = buildUnfoldBasePath(currentCanvasSpec)
        val removedFromUnfoldedBase = removedArea ?: captureRemovedArea(unfoldBasePath, mainPath)
        mainPath = Path(unfoldBasePath).apply {
            op(removedFromUnfoldedBase, Path.Op.DIFFERENCE)
        }
        preFoldPaperPath = null
        preFoldSketchBitmap = null
        foldedBasePath = null
        foldedBaseSketchBitmap = null
        manualFoldedPath = null
        manualUnfoldedPath = null
        manualUnfoldedSketchBitmap = null
        manualCrease = null
        manualFoldedCompositeBitmap = null
        manualFoldStack.clear()
        manualFoldActiveCount = 0
        isFolded = false
        usesExpandedFoldSnapshotBaseline = false
        expandedFoldSnapshotEdited = false
        sketchBitmap = clipBitmapToPath(sketchBitmap, mainPath)
            ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        sketchCanvas = Canvas(sketchBitmap!!)
        strokeActive = false
        strokePendingEntry = false
        drawingPath.reset()
        updatePaperRegion()
        invalidateDisplayMatrices(baseMatrixChanged = true)
    }

    private fun expandPathByFoldSymmetry(path: Path, geometry: FoldGeometry): Path {
        if (currentCanvasSpec.foldType == FoldType.CONTINUOUS_HALF_FOLD) {
            return expandPathByContinuousHalfFold(path)
        }
        val foldedUnit = Path().apply {
            addPath(path)
            if (geometry.mirrorEnabled) {
                val mirrorMatrix = Matrix().apply { postScale(-1f, 1f, centerX, centerY) }
                addPath(path, mirrorMatrix)
            }
        }
        val fullPath = Path()
        val rotateMatrix = Matrix()
        repeat(geometry.rotationCopies) { index ->
            rotateMatrix.reset()
            rotateMatrix.postRotate(index * geometry.rotationStepAngle, centerX, centerY)
            fullPath.addPath(foldedUnit, rotateMatrix)
        }
        return fullPath
    }

    private fun expandPathByContinuousHalfFold(path: Path): Path {
        val layerCount = currentContinuousHalfFoldLayerCount()
        val unfoldBounds = continuousHalfFoldUnfoldBounds(currentCanvasSpec)
        val foldedBounds = RectF().also { createCanvasBoundaryPath(currentCanvasSpec).computeBounds(it, true) }
        val layerWidth = unfoldBounds.width() / layerCount.toFloat()
        val foldedWidth = foldedBounds.width()
        if (layerWidth <= 0f || foldedWidth <= 0f) return Path(path)

        val fullPath = Path()
        val layerScale = layerWidth / foldedWidth
        repeat(layerCount) { index ->
            val layerCenterX = unfoldBounds.left + layerWidth * (index + 0.5f)
            val matrix = continuousFoldedToUnfoldedMatrix(
                foldedBounds = foldedBounds,
                layerCenterX = layerCenterX,
                layerScale = layerScale,
                layerIndex = index
            )
            fullPath.addPath(path, matrix)
        }
        return fullPath
    }

    private fun collapseContinuousHalfFoldRemovedArea(removedArea: Path): Path {
        val layerCount = currentContinuousHalfFoldLayerCount()
        val unfoldBounds = continuousHalfFoldUnfoldBounds(currentCanvasSpec)
        val foldedBounds = RectF().also { createCanvasBoundaryPath(currentCanvasSpec).computeBounds(it, true) }
        val layerWidth = unfoldBounds.width() / layerCount.toFloat()
        val foldedWidth = foldedBounds.width()
        if (layerWidth <= 0f || foldedWidth <= 0f) return Path(removedArea)

        val collapsedPath = Path()
        val layerScale = layerWidth / foldedWidth
        repeat(layerCount) { index ->
            val layerLeft = unfoldBounds.left + layerWidth * index
            val layerRight = layerLeft + layerWidth
            val layerPath = Path(removedArea).apply {
                op(
                    Path().apply {
                        addRect(
                            layerLeft,
                            unfoldBounds.top,
                            layerRight,
                            unfoldBounds.bottom,
                            Path.Direction.CW
                        )
                    },
                    Path.Op.INTERSECT
                )
            }
            if (!layerPath.isEmpty) {
                val layerCenterX = layerLeft + layerWidth / 2f
                val matrix = continuousUnfoldedToFoldedMatrix(
                    foldedBounds = foldedBounds,
                    layerCenterX = layerCenterX,
                    layerScale = layerScale,
                    layerIndex = index
                )
                layerPath.transform(matrix)
                collapsedPath.addPath(layerPath)
            }
        }
        return collapsedPath
    }

    private fun captureContinuousHalfFoldRemovedAreaFromUnfoldedPaper(unfoldedPaperPath: Path): Path {
        val layerCount = currentContinuousHalfFoldLayerCount()
        val unfoldBounds = continuousHalfFoldUnfoldBounds(currentCanvasSpec)
        val foldedBounds = RectF().also { createCanvasBoundaryPath(currentCanvasSpec).computeBounds(it, true) }
        val layerWidth = unfoldBounds.width() / layerCount.toFloat()
        val foldedWidth = foldedBounds.width()
        if (layerWidth <= 0f || foldedWidth <= 0f) return Path()

        val collapsedPath = Path()
        val layerScale = layerWidth / foldedWidth
        repeat(layerCount) { index ->
            val layerLeft = unfoldBounds.left + layerWidth * index
            val layerRight = layerLeft + layerWidth
            val layerRectPath = Path().apply {
                addRect(
                    layerLeft,
                    unfoldBounds.top,
                    layerRight,
                    unfoldBounds.bottom,
                    Path.Direction.CW
                )
            }
            val removedInLayer = Path(layerRectPath).apply {
                op(unfoldedPaperPath, Path.Op.DIFFERENCE)
            }
            if (!removedInLayer.isEmpty) {
                val matrix = continuousUnfoldedToFoldedMatrix(
                    foldedBounds = foldedBounds,
                    layerCenterX = layerLeft + layerWidth / 2f,
                    layerScale = layerScale,
                    layerIndex = index
                )
                removedInLayer.transform(matrix)
                collapsedPath.addPath(removedInLayer)
            }
        }
        return collapsedPath
    }

    private fun continuousFoldedToUnfoldedMatrix(
        foldedBounds: RectF,
        layerCenterX: Float,
        layerScale: Float,
        layerIndex: Int
    ): Matrix {
        val foldedCenterX = foldedBounds.centerX()
        return Matrix().apply {
            if (layerScale != 1f) {
                postScale(layerScale, 1f, foldedCenterX, centerY)
            }
            if (layerIndex % 2 == 0) {
                postScale(-1f, 1f, foldedCenterX, centerY)
            }
            postTranslate(layerCenterX - foldedCenterX, 0f)
        }
    }

    private fun continuousUnfoldedToFoldedMatrix(
        foldedBounds: RectF,
        layerCenterX: Float,
        layerScale: Float,
        layerIndex: Int
    ): Matrix {
        val foldedCenterX = foldedBounds.centerX()
        return Matrix().apply {
            postTranslate(foldedCenterX - layerCenterX, 0f)
            if (layerIndex % 2 == 0) {
                postScale(-1f, 1f, foldedCenterX, centerY)
            }
            if (layerScale != 1f) {
                postScale(1f / layerScale, 1f, foldedCenterX, centerY)
            }
        }
    }

    private fun currentContinuousHalfFoldLayerCount(): Int {
        return (
            currentCanvasSpec.symmetryInfo.rotationCopies *
                if (currentCanvasSpec.symmetryInfo.mirrorEnabled) 2 else 1
            ).coerceAtLeast(1)
    }

    private fun currentFoldGeometry(): FoldGeometry? {
        if (foldMode == FoldMode.NONE) return null
        return foldMode.spec.geometry
    }

    private fun draftCanvasSpecFor(
        foldMode: FoldMode,
        canvasMode: CanvasMode,
        selectedShape: PaperShape
    ): FoldCanvasSpec {
        return canvasSpecFor(
            foldMode = foldMode,
            canvasMode = canvasMode,
            selectedShape = selectedShape
        )
    }

    private fun canvasSpecFor(
        foldMode: FoldMode,
        canvasMode: CanvasMode,
        selectedShape: PaperShape
    ): FoldCanvasSpec {
        return if (foldMode == FoldMode.NONE || selectedShape == PaperShape.SQUARE) {
            FoldCanvasRegistry.getFreeCreateCanvasSpec()
        } else {
            FoldCanvasRegistry.getCanvasSpec(
                foldMode = foldMode,
                canvasMode = canvasMode
            )
        }
    }

    private fun clipBitmapToPath(sourceBitmap: Bitmap?, clipPath: Path): Bitmap? {
        if (sourceBitmap == null) return null
        val clippedBitmap = sourceBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val clippedCanvas = Canvas(clippedBitmap)
        val outside = Path().apply {
            addRect(0f, 0f, canvasWidth.toFloat(), canvasHeight.toFloat(), Path.Direction.CW)
            op(clipPath, Path.Op.DIFFERENCE)
        }
        clippedCanvas.drawPath(outside, clearFillPaint)
        return clippedBitmap
    }

    private fun resizeCanvas(newWidth: Int, newHeight: Int) {
        val oldWidth = canvasWidth
        val oldHeight = canvasHeight
        val scaleX = newWidth.toFloat() / oldWidth.toFloat()
        val scaleY = newHeight.toFloat() / oldHeight.toFloat()
        val scale = minOf(scaleX, scaleY)
        val translateX = (newWidth - oldWidth * scale) / 2f
        val translateY = (newHeight - oldHeight * scale) / 2f
        val scaleMatrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(translateX, translateY)
        }

        canvasWidth = newWidth
        canvasHeight = newHeight
        centerX = newWidth / 2f
        centerY = newHeight / 2f
        radius = minOf(newWidth, newHeight) / 2f * 0.85f
        paperBounds.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        paperRegion = Region(0, 0, newWidth, newHeight)

        mainPath.transform(scaleMatrix)
        drawingPath.transform(scaleMatrix)
        preFoldPaperPath = preFoldPaperPath?.scaled(scaleMatrix)
        foldedBasePath = foldedBasePath?.scaled(scaleMatrix)
        preFoldSketchBitmap = preFoldSketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY)
        foldedBaseSketchBitmap = foldedBaseSketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY)
        manualFoldedPath = manualFoldedPath?.scaled(scaleMatrix)
        manualUnfoldedPath = manualUnfoldedPath?.scaled(scaleMatrix)
        manualUnfoldedSketchBitmap = manualUnfoldedSketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY)
        manualCrease = manualCrease?.let { crease ->
            crease.copy(
                center = crease.center.transformedBy(scale, translateX, translateY),
                length = crease.length * scale
            )
        }
        manualFoldStack = manualFoldStack.map { record ->
            record.copy(
                foldedPath = record.foldedPath.scaled(scaleMatrix),
                unfoldedPath = record.unfoldedPath.scaled(scaleMatrix),
                unfoldedSketchBitmap = record.unfoldedSketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY),
                foldedSketchBitmap = record.foldedSketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY),
                crease = record.crease.copy(
                    center = record.crease.center.transformedBy(scale, translateX, translateY),
                    length = record.crease.length * scale
                ),
                foldedCompositeBitmap = record.foldedCompositeBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY)
            )
        }.toMutableList()
        syncManualFoldTopFields()
        sketchBitmap = sketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY)
            ?: Bitmap.createBitmap(newWidth, newHeight, Bitmap.Config.ARGB_8888)
        sketchCanvas = Canvas(sketchBitmap!!)

        resizeHistoryStack(undoStack, scaleMatrix, newWidth, newHeight, scale, translateX, translateY)
        resizeHistoryStack(redoStack, scaleMatrix, newWidth, newHeight, scale, translateX, translateY)

        strokeActive = false
        strokePendingEntry = false
        resetTransform()
        updatePaperRegion()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        bumpRenderVersion()
    }

    private fun updatePaperShapePreservingContent(
        previousShape: PaperShape,
        recordHistory: Boolean
    ) {
        if (canvasWidth == 0 || canvasHeight == 0) return

        val newBasePath = if (isFolded && currentCanvasSpec.canvasMode == CanvasMode.SPECIAL_SHAPE) {
            buildUnfoldBasePath(currentCanvasSpec)
        } else {
            createBasePaperPath(selectedShape)
        }
        val currentRemovedArea = when {
            isFolded && foldedBasePath != null -> {
                Path(foldedBasePath!!).apply { op(mainPath, Path.Op.DIFFERENCE) }
            }

            else -> {
                createBasePaperPath(previousShape).apply { op(mainPath, Path.Op.DIFFERENCE) }
            }
        }

        if (isFolded && foldMode != FoldMode.NONE) {
            val newFoldedBasePath = createCanvasBoundaryPath(currentCanvasSpec)
            mainPath = Path(newFoldedBasePath).apply {
                op(currentRemovedArea, Path.Op.DIFFERENCE)
            }
            preFoldPaperPath = Path(newBasePath)
            preFoldSketchBitmap = clipBitmapToPath(
                sourceBitmap = preFoldSketchBitmap,
                clipPath = newBasePath
            ) ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
            foldedBasePath = Path(newFoldedBasePath)
            foldedBaseSketchBitmap = clipBitmapToPath(
                sourceBitmap = preFoldSketchBitmap,
                clipPath = newFoldedBasePath
            )
        } else {
            mainPath = Path(newBasePath).apply {
                op(currentRemovedArea, Path.Op.DIFFERENCE)
            }
        }

        sketchBitmap = clipBitmapToPath(
            sourceBitmap = sketchBitmap,
            clipPath = mainPath
        ) ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        sketchCanvas = Canvas(sketchBitmap!!)
        strokeActive = false
        strokePendingEntry = false
        drawingPath.reset()
        updatePaperRegion()
        clipSketchToPaper()
        invalidateDisplayMatrices(baseMatrixChanged = true)
        if (recordHistory) {
            saveSnapshot()
        }
        bumpRenderVersion()
    }

    private fun createBasePaperPath(shape: PaperShape): Path {
        return Path().apply {
            if (shape == PaperShape.CIRCLE) {
                addCircle(centerX, centerY, radius, Path.Direction.CW)
            } else {
                addRect(paperBounds, Path.Direction.CW)
            }
        }
    }

    private fun buildUnfoldBasePath(spec: FoldCanvasSpec): Path {
        return when (spec.canvasMode) {
            CanvasMode.SPECIAL_SHAPE -> Path().apply {
                if (spec.foldType == FoldType.CONTINUOUS_HALF_FOLD) {
                    addRect(continuousHalfFoldUnfoldBounds(spec), Path.Direction.CW)
                } else {
                    addRect(paperBounds, Path.Direction.CW)
                }
            }

            CanvasMode.SECTOR -> createBasePaperPath(selectedShape)
        }
    }

    private fun continuousHalfFoldUnfoldBounds(spec: FoldCanvasSpec): RectF {
        val layerCount = (
            spec.symmetryInfo.rotationCopies *
                if (spec.symmetryInfo.mirrorEnabled) 2 else 1
            ).coerceAtLeast(1)
        val foldedBounds = RectF().also { createCanvasBoundaryPath(spec).computeBounds(it, true) }
        val unfoldedWidth = foldedBounds.width() * layerCount
        return RectF(
            centerX - unfoldedWidth / 2f,
            foldedBounds.top,
            centerX + unfoldedWidth / 2f,
            foldedBounds.bottom
        )
    }

    private fun createCanvasBoundaryPath(spec: FoldCanvasSpec): Path {
        return when (spec.shapeType) {
            CanvasShapeType.SECTOR -> Path().apply {
                val sector = requireNotNull(spec.sectorParameters) {
                    "Sector parameters are required for sector canvas specs."
                }
                moveTo(centerX, centerY)
                arcTo(paperBounds, sector.startAngle, sector.sweepAngle)
                close()
            }

            CanvasShapeType.RECTANGLE,
            CanvasShapeType.SQUARE,
            CanvasShapeType.TRIANGLE -> createPolygonPath(spec)
        }
    }

    private fun createPolygonPath(spec: FoldCanvasSpec): Path {
        val points = spec.resolvePolygonPoints(
            left = paperBounds.left,
            top = paperBounds.top,
            right = paperBounds.right,
            bottom = paperBounds.bottom
        )
        return Path().apply {
            points.firstOrNull()?.let { first ->
                moveTo(first.x, first.y)
                points.drop(1).forEach { point ->
                    lineTo(point.x, point.y)
                }
                close()
            }
        }
    }

    private fun currentPaperBounds(): RectF {
        return RectF().also { bounds ->
            mainPath.computeBounds(bounds, true)
        }
    }

    private fun currentPaperDisplayBounds(): RectF {
        return RectF().also { bounds ->
            Path(mainPath).apply {
                transform(currentDisplayMatrix())
                computeBounds(bounds, true)
            }
        }
    }

    private fun computeFoldedDisplayScale(displayBounds: RectF): Float {
        val width = displayBounds.width().takeIf { it > 0f } ?: return 1f
        val height = displayBounds.height().takeIf { it > 0f } ?: return 1f
        val horizontalMargin = paperCanvasMarginPx.coerceAtMost(canvasWidth / 2f)
        val verticalMargin = paperCanvasMarginPx.coerceAtMost(canvasHeight / 2f)
        val availableWidth = (canvasWidth - horizontalMargin * 2f).coerceAtLeast(1f)
        val availableHeight = (canvasHeight - verticalMargin * 2f).coerceAtLeast(1f)
        return minOf(availableWidth / width, availableHeight / height)
    }

    private fun captureRemovedAreaFromCurrentUnfoldedState(): Path {
        return captureRemovedArea(
            basePath = buildUnfoldBasePath(currentCanvasSpec),
            contentPath = mainPath
        )
    }

    private fun captureRemovedArea(basePath: Path, contentPath: Path): Path {
        return Path(basePath).apply {
            op(contentPath, Path.Op.DIFFERENCE)
        }
    }

    private fun resizeHistoryStack(
        stack: MutableList<HistorySnapshot>,
        scaleMatrix: Matrix,
        newWidth: Int,
        newHeight: Int,
        scale: Float,
        translateX: Float,
        translateY: Float
    ) {
        if (stack.isEmpty()) return

        val resizedSnapshots = stack.map { snapshot ->
            snapshot.copy(
                paperPath = snapshot.paperPath.scaled(scaleMatrix),
                sketchBitmap = snapshot.sketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY),
                preFoldPaperPath = snapshot.preFoldPaperPath?.scaled(scaleMatrix),
                preFoldSketchBitmap = snapshot.preFoldSketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY),
                foldedBasePath = snapshot.foldedBasePath?.scaled(scaleMatrix),
                foldedBaseSketchBitmap = snapshot.foldedBaseSketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY),
                manualFoldedPath = snapshot.manualFoldedPath?.scaled(scaleMatrix),
                manualUnfoldedPath = snapshot.manualUnfoldedPath?.scaled(scaleMatrix),
                manualUnfoldedSketchBitmap = snapshot.manualUnfoldedSketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY),
                manualFoldedCompositeBitmap = snapshot.manualFoldedCompositeBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY),
                manualFoldStack = snapshot.manualFoldStack.map { record ->
                    record.copy(
                        foldedPath = record.foldedPath.scaled(scaleMatrix),
                        unfoldedPath = record.unfoldedPath.scaled(scaleMatrix),
                        unfoldedSketchBitmap = record.unfoldedSketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY),
                        foldedSketchBitmap = record.foldedSketchBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY),
                        crease = record.crease.copy(
                            center = record.crease.center.transformedBy(scale, translateX, translateY),
                            length = record.crease.length * scale
                        ),
                        foldedCompositeBitmap = record.foldedCompositeBitmap.scaledToCanvas(newWidth, newHeight, scale, translateX, translateY)
                    )
                },
                manualCrease = snapshot.manualCrease?.let { crease ->
                    crease.copy(
                        center = crease.center.transformedBy(scale, translateX, translateY),
                        length = crease.length * scale
                    )
                }
            )
        }

        stack.clear()
        stack += resizedSnapshots
    }

    private fun applyPaperColor(color: Int) {
        paperPaint.color = color
        paperShadowPaint.color = color
    }

    private fun syncManualFoldTopFields() {
        val top = manualFoldStack.getOrNull(manualFoldActiveCount - 1)
        manualFoldedPath = top?.foldedPath?.let(::Path)
        manualUnfoldedPath = top?.unfoldedPath?.let(::Path)
        manualUnfoldedSketchBitmap = top?.unfoldedSketchBitmap.deepCopy()
        manualCrease = top?.crease
        manualFoldedCompositeBitmap = top?.foldedCompositeBitmap.deepCopy()
        if (top != null) {
            isFolded = true
        } else {
            manualFoldedPath = null
            manualUnfoldedPath = null
            manualUnfoldedSketchBitmap = null
            manualCrease = null
            manualFoldedCompositeBitmap = null
        }
    }

    private fun copyManualFoldRecord(record: ManualCreaseFoldRecord): ManualCreaseFoldRecord {
        return ManualCreaseFoldRecord(
            foldedPath = Path(record.foldedPath),
            unfoldedPath = Path(record.unfoldedPath),
            unfoldedSketchBitmap = record.unfoldedSketchBitmap.deepCopy(),
            foldedSketchBitmap = record.foldedSketchBitmap.deepCopy(),
            crease = record.crease,
            direction = record.direction,
            foldedCompositeBitmap = record.foldedCompositeBitmap.deepCopy()
        )
    }

    private fun copyHistorySnapshot(snapshot: HistorySnapshot): HistorySnapshot {
        return HistorySnapshot(
            paperPath = Path(snapshot.paperPath),
            sketchBitmap = snapshot.sketchBitmap.deepCopy(),
            paperColor = snapshot.paperColor,
            shape = snapshot.shape,
            foldMode = snapshot.foldMode,
            selectedCanvasMode = snapshot.selectedCanvasMode,
            isFolded = snapshot.isFolded,
            preFoldPaperPath = snapshot.preFoldPaperPath?.let(::Path),
            preFoldSketchBitmap = snapshot.preFoldSketchBitmap.deepCopy(),
            foldedBasePath = snapshot.foldedBasePath?.let(::Path),
            foldedBaseSketchBitmap = snapshot.foldedBaseSketchBitmap.deepCopy(),
            manualFoldedPath = snapshot.manualFoldedPath?.let(::Path),
            manualUnfoldedPath = snapshot.manualUnfoldedPath?.let(::Path),
            manualUnfoldedSketchBitmap = snapshot.manualUnfoldedSketchBitmap.deepCopy(),
            manualCrease = snapshot.manualCrease,
            manualFoldedCompositeBitmap = snapshot.manualFoldedCompositeBitmap.deepCopy(),
            manualFoldStack = snapshot.manualFoldStack.map(::copyManualFoldRecord),
            manualFoldActiveCount = snapshot.manualFoldActiveCount
        )
    }

    private fun recolorHistorySnapshots(color: Int) {
        undoStack.replaceAll { snapshot -> snapshot.copy(paperColor = color) }
        redoStack.replaceAll { snapshot -> snapshot.copy(paperColor = color) }
    }

    private fun invalidateDisplayMatrices(baseMatrixChanged: Boolean = false) {
        if (baseMatrixChanged) {
            foldedDisplayBaseDirty = true
        }
        currentDisplayMatrixDirty = true
    }

    private fun bumpRenderVersion() {
        renderVersionInternal += 1
    }
}

private fun Bitmap?.deepCopy(): Bitmap? {
    if (this == null) return null
    return copy(Bitmap.Config.ARGB_8888, true)
}

private fun Bitmap?.scaledToCanvas(
    width: Int,
    height: Int,
    scale: Float,
    translateX: Float,
    translateY: Float
): Bitmap? {
    if (this == null) return null
    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    Canvas(output).drawBitmap(
        this,
        null,
        RectF(
            translateX,
            translateY,
            translateX + this.width * scale,
            translateY + this.height * scale
        ),
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            isDither = true
        }
    )
    return output
}

private fun Path.scaled(matrix: Matrix): Path {
    return Path(this).apply { transform(matrix) }
}

private fun Offset.transformedBy(
    scale: Float,
    translateX: Float,
    translateY: Float
): Offset {
    return Offset(
        x = x * scale + translateX,
        y = y * scale + translateY
    )
}
