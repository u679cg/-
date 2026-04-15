// 该文件用于承载创作页的状态与业务逻辑，负责处理画布编辑、撤销重做和工具切换。
package com.example.kpappercutting.ui.features.creation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.kpappercutting.ui.features.creation.engine.PaperCutEngine

class CreateViewModel : ViewModel() {
    val engine = PaperCutEngine()
    private val creaseToolController = FoldCreaseToolController()
    private val paperGeometryEngine = PaperGeometryEngine()

    private var traditionalSelectedFoldTechnique: FoldTechniqueOption =
        FoldTechniqueOption.fromFoldMode(engine.foldMode)
    private var traditionalSelectedCanvasMode: CanvasMode = CanvasMode.SECTOR
    private var traditionalCanvasModeSelections: Map<FoldType, CanvasMode> = emptyMap()
    private var traditionalContinuousFoldLayerCount: Int = ContinuousFoldLayerOptions.first()
    private var customPatterns: List<CustomPattern> = emptyList()
    private var activePattern: EditablePatternState? = null
    private var crease: FoldCrease? = null
    private var creaseDirection: FoldDirection = FoldDirection.POSITIVE_NORMAL
    private var foldInteractionState: FoldInteractionState = FoldInteractionState.Idle

    var uiState by mutableStateOf(CreateUiState())
        private set

    init {
        CreateSessionMemoryStore.engineSessionState?.let(engine::restoreSessionState)
        CreateSessionMemoryStore.uiSessionState?.let { session ->
            traditionalSelectedFoldTechnique = session.traditionalSelectedFoldTechnique
            traditionalSelectedCanvasMode = session.traditionalSelectedCanvasMode
            traditionalCanvasModeSelections = session.traditionalCanvasModeSelections
            traditionalContinuousFoldLayerCount = session.traditionalContinuousFoldLayerCount
            customPatterns = session.customPatterns
            activePattern = session.activePattern
        } ?: run {
            traditionalSelectedFoldTechnique = FoldTechniqueOption.fromFoldMode(engine.foldMode)
            traditionalSelectedCanvasMode = defaultCanvasModeFor(traditionalSelectedFoldTechnique)
        }
        applyTraditionalCanvasSpecToEngine()
        syncUiState()
    }

    fun onAction(action: CreateUiAction) {
        when (action) {
            is CreateUiAction.SelectShape -> updatePaperShape(action.shape)
            is CreateUiAction.SelectCreationMode -> updatePaperShape(action.mode.defaultShape)
            is CreateUiAction.SelectTool -> engine.setTool(action.tool)
            is CreateUiAction.SelectEraserSize -> engine.setEraserSize(action.size)
            is CreateUiAction.SelectPaperColor -> engine.setPaperColor(action.color)
            is CreateUiAction.SelectTraditionalFoldTechnique -> selectTraditionalFoldTechnique(action.technique)
            CreateUiAction.ToggleTraditionalCanvasMode -> toggleTraditionalCanvasMode()
            is CreateUiAction.SetTraditionalContinuousFoldLayerCount ->
                updateTraditionalContinuousFoldLayerCount(action.layerCount)
            is CreateUiAction.StartStroke -> engine.startStroke(action.point)
            is CreateUiAction.AppendStrokePoint -> engine.appendStroke(action.point)
            is CreateUiAction.TransformCanvas -> engine.transform(
                centroid = action.centroid,
                pan = action.pan,
                zoom = action.zoom
            )
            is CreateUiAction.StartPatternPlacement -> startPatternPlacement(action.source)
            is CreateUiAction.UpdateActivePattern -> activePattern = action.pattern.fitsWithin()
            is CreateUiAction.AddCustomPattern -> customPatterns = customPatterns + action.pattern
            CreateUiAction.ToggleCreaseMode -> toggleCreaseMode()
            is CreateUiAction.StartCreaseEdit -> beginCreaseEditing(action.handle)
            is CreateUiAction.UpdateCreaseCenter -> updateCreaseCenter(action.point)
            is CreateUiAction.UpdateCreaseAngle -> updateCreaseAngle(action.point)
            CreateUiAction.EndCreaseEdit -> endCreaseEditing()
            CreateUiAction.ToggleCreaseDirection -> toggleCreaseDirection()
            is CreateUiAction.UpdateSensorFoldProgress -> updateSensorFoldProgress(
                progress = action.progress,
                returnedToNeutral = action.returnedToNeutral
            )
            is CreateUiAction.SyncFoldingAnimation -> syncFoldingAnimation(action.progress)
            CreateUiAction.CompleteCreaseFold -> completeCreaseFold()
            CreateUiAction.ExpandCreaseFold -> expandCreaseFold()

            CreateUiAction.EndStroke -> engine.endStroke()
            CreateUiAction.ToggleFold -> {
                if (engine.isManualCreaseFolded()) {
                    expandCreaseFold()
                } else {
                    engine.toggleFold()
                }
            }
            CreateUiAction.ClearCanvas -> engine.clearCanvasPreservingFoldSelection()
            CreateUiAction.DeleteActivePattern -> activePattern = null
            CreateUiAction.ConfirmActivePattern -> confirmActivePattern()
            CreateUiAction.Undo -> engine.undo()
            CreateUiAction.Redo -> engine.redo()
        }
        syncUiState()
    }

    fun resetCanvas() {
        engine.resetAll()
        crease = null
        foldInteractionState = FoldInteractionState.Idle
        creaseDirection = FoldDirection.POSITIVE_NORMAL
        if (traditionalSelectedFoldTechnique == FoldTechniqueOption.CONTINUOUS) {
            engine.selectFoldMode(
                FoldTechniqueOption.CONTINUOUS.effectiveFoldMode(traditionalContinuousFoldLayerCount)
            )
        } else {
            traditionalSelectedFoldTechnique = FoldTechniqueOption.fromFoldMode(engine.foldMode)
        }
        persistSession()
        syncUiState()
    }

    override fun onCleared() {
        persistSession()
        super.onCleared()
    }

    fun persistSession() {
        CreateSessionMemoryStore.engineSessionState = engine.saveSessionState()
        CreateSessionMemoryStore.uiSessionState = CreateUiSessionState(
            traditionalSelectedFoldTechnique = traditionalSelectedFoldTechnique,
            traditionalSelectedCanvasMode = traditionalSelectedCanvasMode,
            traditionalCanvasModeSelections = traditionalCanvasModeSelections,
            traditionalContinuousFoldLayerCount = traditionalContinuousFoldLayerCount,
            customPatterns = customPatterns,
            activePattern = activePattern
        )
    }

    private fun selectTraditionalFoldTechnique(technique: FoldTechniqueOption) {
        traditionalSelectedFoldTechnique = technique
        restoreTraditionalCanvasModeFor(technique)
        applyTraditionalCanvasSpecToEngine()
    }

    private fun updateTraditionalContinuousFoldLayerCount(layerCount: Int) {
        traditionalContinuousFoldLayerCount = layerCount
        if (traditionalSelectedFoldTechnique == FoldTechniqueOption.CONTINUOUS) {
            // TODO: When PaperCutEngine supports real continuous binary folding geometry,
            // replace this temporary TWO_PART fallback with the selected layer count.
            applyTraditionalCanvasSpecToEngine()
        }
    }

    private fun startPatternPlacement(source: PatternSource) {
        val center = engine.patternPlacementCenter()
        val maxSize = engine.patternPlacementMaxSize()
        activePattern = PatternCatalog.createEditablePattern(
            source = source,
            canvasCenter = center,
            maxSize = maxSize,
            previewColor = PatternDefaults.PREVIEW_COLOR
        )
    }

    private fun confirmActivePattern() {
        val pattern = activePattern ?: return
        val path = PatternCatalog.transformedPathFor(pattern) ?: run {
            // TODO: Convert imported PNG custom patterns into cuttable contours before enabling confirm.
            return
        }
        engine.applyPatternCut(path)
        activePattern = null
    }

    private fun syncUiState() {
        val creationMode = CreationMode.fromShape(engine.selectedShape)
        val traditionalFoldUiState = if (creationMode == CreationMode.TRADITIONAL) {
            TraditionalFoldUiState(
                selectedFoldTechnique = traditionalSelectedFoldTechnique,
                selectedCanvasMode = traditionalSelectedCanvasMode,
                supportsSpecialCanvasMode = supportsSpecialCanvasMode(traditionalSelectedFoldTechnique),
                continuousFoldLayerCount = traditionalContinuousFoldLayerCount
            )
        } else {
            null
        }
        val isCreaseFeatureAvailable = creationMode == CreationMode.FREE
        val blocksCanvasGestures = activePattern != null || when (foldInteractionState) {
            FoldInteractionState.Idle,
            FoldInteractionState.Folded -> false

            FoldInteractionState.ReadyToFold,
            is FoldInteractionState.EditingCrease,
            is FoldInteractionState.Previewing,
            is FoldInteractionState.Folding -> true
        }
        val listensSensor = foldInteractionState is FoldInteractionState.ReadyToFold ||
            foldInteractionState is FoldInteractionState.Previewing ||
            foldInteractionState is FoldInteractionState.Folding
        uiState = CreateUiState(
            creationMode = creationMode,
            selectedShape = engine.selectedShape,
            selectedTool = engine.selectedTool,
            selectedEraserSize = engine.selectedEraserSize,
            selectedPaperColor = engine.selectedPaperColor,
            foldMode = engine.foldMode,
            traditionalFoldUiState = traditionalFoldUiState,
            builtinPatterns = PatternCatalog.builtinPatterns,
            customPatterns = customPatterns,
            activePattern = activePattern,
            isFolded = engine.isFolded,
            crease = crease,
            creaseDirection = creaseDirection,
            foldInteractionState = foldInteractionState,
            shouldBlockCanvasGestures = blocksCanvasGestures,
            shouldListenFoldSensor = listensSensor,
            isCreaseFeatureAvailable = isCreaseFeatureAvailable,
            canUndo = engine.canUndo,
            canRedo = engine.canRedo,
            canExpand = engine.canExpand || engine.isManualCreaseFolded(),
            renderVersion = engine.renderVersion
        )
    }

    private fun selectTraditionalCanvasMode(canvasMode: CanvasMode) {
        val resolvedMode = normalizeTraditionalCanvasMode(traditionalSelectedFoldTechnique, canvasMode)
        if (traditionalSelectedCanvasMode == resolvedMode) return
        traditionalSelectedCanvasMode = resolvedMode
        rememberTraditionalCanvasMode(traditionalSelectedFoldTechnique, resolvedMode)
        applyTraditionalCanvasSpecToEngine()
    }

    private fun toggleTraditionalCanvasMode() {
        selectTraditionalCanvasMode(
            traditionalSelectedCanvasMode.toggleFor(traditionalSelectedFoldTechnique.foldType)
        )
    }

    private fun restoreTraditionalCanvasModeFor(technique: FoldTechniqueOption) {
        traditionalSelectedCanvasMode = normalizeTraditionalCanvasMode(
            technique = technique,
            canvasMode = traditionalCanvasModeSelections[technique.foldType]
                ?: defaultCanvasModeFor(technique)
        )
        rememberTraditionalCanvasMode(technique, traditionalSelectedCanvasMode)
    }

    private fun rememberTraditionalCanvasMode(technique: FoldTechniqueOption, canvasMode: CanvasMode) {
        if (!supportsSpecialCanvasMode(technique)) return
        traditionalCanvasModeSelections = traditionalCanvasModeSelections + (technique.foldType to canvasMode)
    }

    private fun normalizeTraditionalCanvasMode(
        technique: FoldTechniqueOption,
        canvasMode: CanvasMode
    ): CanvasMode {
        return if (supportsSpecialCanvasMode(technique)) {
            canvasMode
        } else {
            CanvasMode.SECTOR
        }
    }

    private fun defaultCanvasModeFor(technique: FoldTechniqueOption): CanvasMode {
        return if (supportsSpecialCanvasMode(technique)) {
            CanvasMode.SECTOR
        } else {
            CanvasMode.SECTOR
        }
    }

    private fun applyTraditionalCanvasSpecToEngine() {
        val spec = FoldCanvasRegistry.getCanvasSpec(
            foldType = traditionalSelectedFoldTechnique.foldType,
            canvasMode = traditionalSelectedCanvasMode
        )
        engine.setFoldCanvasSpec(spec)
    }

    private fun updatePaperShape(shape: com.example.kpappercutting.data.model.PaperShape) {
        engine.setShape(shape)
        if (CreationMode.fromShape(shape) != CreationMode.FREE) {
            crease = null
            foldInteractionState = FoldInteractionState.Idle
        } else if (crease != null) {
            syncCreaseToCurrentPaper()
        }
        applyCanvasSpecToEngineForMode(forceRebuild = true)
    }

    private fun applyCanvasSpecToEngineForMode(forceRebuild: Boolean) {
        val spec = if (CreationMode.fromShape(engine.selectedShape) == CreationMode.TRADITIONAL) {
            FoldCanvasRegistry.getCanvasSpec(
                foldType = traditionalSelectedFoldTechnique.foldType,
                canvasMode = traditionalSelectedCanvasMode
            )
        } else {
            FoldCanvasRegistry.getCanvasSpec(
                foldType = FoldType.HALF_FOLD,
                canvasMode = CanvasMode.SECTOR
            )
        }
        engine.setFoldCanvasSpec(spec, forceRebuild = forceRebuild)
    }

    private fun toggleCreaseMode() {
        if (CreationMode.fromShape(engine.selectedShape) != CreationMode.FREE) return
        when (foldInteractionState) {
            FoldInteractionState.Folded -> {
                crease = createOrRefreshDefaultCrease()
                foldInteractionState = FoldInteractionState.EditingCrease()
            }

            FoldInteractionState.Idle -> {
                crease = createOrRefreshDefaultCrease()
                foldInteractionState = FoldInteractionState.EditingCrease()
            }

            is FoldInteractionState.EditingCrease,
            FoldInteractionState.ReadyToFold,
            is FoldInteractionState.Previewing,
            is FoldInteractionState.Folding -> {
                foldInteractionState = FoldInteractionState.Idle
            }
        }
    }

    private fun beginCreaseEditing(handle: CreaseHandle) {
        if (crease == null) {
            crease = createOrRefreshDefaultCrease()
        }
        foldInteractionState = FoldInteractionState.EditingCrease(activeHandle = handle)
    }

    private fun updateCreaseCenter(point: androidx.compose.ui.geometry.Offset) {
        val currentCrease = crease ?: return
        val snapshot = engine.paperCanvasSnapshot() ?: return
        crease = creaseToolController.moveCrease(
            crease = currentCrease,
            snapshot = snapshot,
            newCenter = point
        )
    }

    private fun updateCreaseAngle(point: androidx.compose.ui.geometry.Offset) {
        val currentCrease = crease ?: return
        crease = creaseToolController.rotateCrease(currentCrease, point)
    }

    private fun endCreaseEditing() {
        if (crease == null) return
        foldInteractionState = FoldInteractionState.ReadyToFold
    }

    private fun toggleCreaseDirection() {
        creaseDirection = creaseDirection.toggled()
    }

    private fun updateSensorFoldProgress(progress: Float, returnedToNeutral: Boolean) {
        if (crease == null) return
        when (val state = foldInteractionState) {
            FoldInteractionState.ReadyToFold,
            is FoldInteractionState.EditingCrease,
            is FoldInteractionState.Previewing -> {
                if (progress >= 0.999f) {
                    foldInteractionState = FoldInteractionState.Folding(progress = 0.82f)
                } else if (returnedToNeutral && progress <= FoldSensorConfig().settleProgressEpsilon) {
                    foldInteractionState = FoldInteractionState.ReadyToFold
                } else if (progress > 0f) {
                    foldInteractionState = FoldInteractionState.Previewing(progress)
                }
            }

            is FoldInteractionState.Folding -> {
                if (state.progress < 1f) {
                    foldInteractionState = FoldInteractionState.Folding(
                        progress = maxOf(state.progress, progress)
                    )
                }
            }

            FoldInteractionState.Idle,
            FoldInteractionState.Folded -> Unit
        }
    }

    private fun syncFoldingAnimation(progress: Float) {
        val current = foldInteractionState
        if (current is FoldInteractionState.Folding) {
            foldInteractionState = current.copy(progress = progress)
        }
    }

    private fun completeCreaseFold() {
        val currentCrease = crease ?: return
        val snapshot = engine.paperCanvasSnapshot() ?: return
        val geometry = paperGeometryEngine.resolveFoldGeometry(snapshot, currentCrease, creaseDirection)
        engine.commitManualCreaseFold(
            foldedPolygons = listOf(
                geometry.staticPolygon,
                geometry.mirroredMovingPolygon
            ),
            crease = currentCrease,
            foldedCompositeBitmap = null
        )
        foldInteractionState = FoldInteractionState.Folded
    }

    private fun expandCreaseFold() {
        if (!engine.isManualCreaseFolded()) {
            foldInteractionState = FoldInteractionState.Idle
            return
        }
        engine.expandManualCreaseFold()
        foldInteractionState = FoldInteractionState.Idle
    }

    private fun createOrRefreshDefaultCrease(): FoldCrease? {
        val snapshot = engine.paperCanvasSnapshot() ?: return null
        return creaseToolController.createDefaultCrease(snapshot)
    }

    private fun syncCreaseToCurrentPaper() {
        val snapshot = engine.paperCanvasSnapshot() ?: return
        crease = crease?.copy(
            center = snapshot.center,
            length = minOf(snapshot.paperWidth, snapshot.paperHeight) * 1.4f
        ) ?: creaseToolController.createDefaultCrease(snapshot)
    }
}
