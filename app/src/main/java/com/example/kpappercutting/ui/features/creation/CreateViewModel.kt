// 该文件用于承载创作页的状态与业务逻辑，负责处理画布编辑、撤销重做和工具切换。
package com.example.kpappercutting.ui.features.creation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.kpappercutting.data.draft.PaperDraftStateDto
import com.example.kpappercutting.data.model.PaperShape
import com.example.kpappercutting.ui.features.creation.engine.PaperCutEngine

private data class ManualCreaseStep(
    val crease: FoldCrease,
    val direction: FoldDirection
)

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
    private var creaseFoldSideSelected: Boolean = false
    private var foldInteractionState: FoldInteractionState = FoldInteractionState.Idle
    private var creaseFoldSequence: List<ManualCreaseStep> = emptyList()
    private var appliedCreaseFoldSteps: Int = 0
    private var hasManualCanvasChanges: Boolean = false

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
        val editRevisionBefore = engine.editRevision
        when (action) {
            is CreateUiAction.SelectShape -> updatePaperShape(action.shape)
            is CreateUiAction.SelectCreationMode -> updatePaperShape(
                shape = action.mode.defaultShape,
                recordHistory = false
            )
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
            is CreateUiAction.DeleteCustomPattern -> deleteCustomPattern(action.patternId)
            CreateUiAction.ToggleCreaseMode -> toggleCreaseMode()
            is CreateUiAction.StartCreaseEdit -> beginCreaseEditing(action.handle)
            is CreateUiAction.UpdateCreaseCenter -> updateCreaseCenter(
                point = action.point,
                snapDistance = action.snapDistance
            )
            is CreateUiAction.UpdateCreaseAngle -> updateCreaseAngle(action.point)
            CreateUiAction.EndCreaseEdit -> endCreaseEditing()
            is CreateUiAction.SelectCreaseFoldSide -> selectCreaseFoldSide(action.direction)
            is CreateUiAction.UpdateSensorFoldProgress -> updateSensorFoldProgress(
                progress = action.progress,
                returnedToNeutral = action.returnedToNeutral
            )
            is CreateUiAction.SyncFoldingAnimation -> syncFoldingAnimation(action.progress)
            CreateUiAction.CompleteCreaseFold -> completeCreaseFold()
            CreateUiAction.ApplyNextCreaseFoldStep -> applyNextCreaseFoldStep()
            CreateUiAction.ExpandCreaseFold -> expandCreaseFold()

            CreateUiAction.EndStroke -> engine.endStroke()
            CreateUiAction.ToggleFold -> {
                if (engine.isManualCreaseFolded()) {
                    expandCreaseFold()
                } else {
                    engine.toggleFold()
                }
            }
            is CreateUiAction.ClearCanvas -> {
                if (action.clearSketchOnly) {
                    engine.clearSketchLayer()
                } else {
                    clearCreaseFoldSequence()
                    activePattern = null
                    engine.clearCanvasPreservingFoldSelection()
                }
            }
            CreateUiAction.DeleteActivePattern -> activePattern = null
            CreateUiAction.ConfirmActivePattern -> confirmActivePattern()
            CreateUiAction.Undo -> engine.undo()
            CreateUiAction.Redo -> engine.redo()
        }
        val actionChangedCanvas = when (action) {
            CreateUiAction.ConfirmActivePattern,
            CreateUiAction.EndStroke -> editRevisionBefore != engine.editRevision
            else -> false
        }
        if (actionChangedCanvas) {
            markCanvasChanged()
        }
        syncUiState()
    }

    fun resetCanvas() {
        engine.resetAll()
        creaseFoldSequence = emptyList()
        appliedCreaseFoldSteps = 0
        crease = null
        foldInteractionState = FoldInteractionState.Idle
        creaseDirection = FoldDirection.POSITIVE_NORMAL
        creaseFoldSideSelected = false
        if (traditionalSelectedFoldTechnique == FoldTechniqueOption.CONTINUOUS) {
            engine.selectFoldMode(
                FoldTechniqueOption.CONTINUOUS.effectiveFoldMode(traditionalContinuousFoldLayerCount)
            )
        } else {
            traditionalSelectedFoldTechnique = FoldTechniqueOption.fromFoldMode(engine.foldMode)
        }
        applyCanvasSpecToEngineForMode(forceRebuild = true)
        persistSession()
        syncUiState()
    }

    fun resetForFreshEntry() {
        CreateSessionMemoryStore.clearSavedSession()
        engine.resetAll()
        engine.setShape(PaperShape.CIRCLE, recordHistory = false)
        traditionalSelectedFoldTechnique = FoldTechniqueOption.fromFoldMode(engine.foldMode)
        traditionalSelectedCanvasMode = defaultCanvasModeFor(traditionalSelectedFoldTechnique)
        traditionalCanvasModeSelections = emptyMap()
        traditionalContinuousFoldLayerCount = ContinuousFoldLayerOptions.first()
        customPatterns = emptyList()
        activePattern = null
        crease = null
        foldInteractionState = FoldInteractionState.Idle
        creaseDirection = FoldDirection.POSITIVE_NORMAL
        creaseFoldSideSelected = false
        creaseFoldSequence = emptyList()
        appliedCreaseFoldSteps = 0
        applyTraditionalCanvasSpecToEngine()
        markCanvasClean(sync = false)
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

    fun replaceCustomPatterns(patterns: List<CustomPattern>) {
        customPatterns = patterns
        if (activePattern?.source is CustomPattern &&
            patterns.none { it.id == activePattern?.source?.id }
        ) {
            activePattern = null
        }
        persistSession()
        syncUiState()
    }

    fun addAndPlaceCustomPattern(pattern: CustomPattern) {
        customPatterns = (customPatterns.filterNot { it.id == pattern.id } + pattern)
        startPatternPlacement(pattern)
        persistSession()
        syncUiState()
    }

    private fun deleteCustomPattern(patternId: String) {
        customPatterns = customPatterns.filterNot { it.id == patternId }
        if (activePattern?.source?.id == patternId) {
            activePattern = null
        }
    }

    fun importDraftState(dto: PaperDraftStateDto) {
        engine.importDraftState(dto)
        traditionalSelectedFoldTechnique = FoldTechniqueOption.fromFoldMode(engine.foldMode)
        traditionalSelectedCanvasMode = dto.selectedCanvasMode
        rememberTraditionalCanvasMode(traditionalSelectedFoldTechnique, dto.selectedCanvasMode)
        creaseFoldSequence = dto.manualFoldStack.map { record ->
            ManualCreaseStep(
                crease = record.crease.toFoldCrease(),
                direction = record.direction
            )
        }
        appliedCreaseFoldSteps = dto.manualFoldActiveCount.coerceIn(0, creaseFoldSequence.size)
        crease = dto.manualCrease?.toFoldCrease()
        creaseFoldSideSelected = false
        foldInteractionState = if (appliedCreaseFoldSteps > 0 && engine.isManualCreaseFolded()) {
            FoldInteractionState.Folded
        } else {
            FoldInteractionState.Idle
        }
        activePattern = null
        markCanvasClean(sync = false)
        persistSession()
        syncUiState()
    }

    fun markCanvasClean(sync: Boolean = true) {
        hasManualCanvasChanges = false
        if (sync) {
            syncUiState()
        }
    }

    fun markCanvasChanged() {
        hasManualCanvasChanges = true
        syncUiState()
    }

    private fun hasUnsavedCanvasChanges(): Boolean {
        return hasManualCanvasChanges
    }

    private fun selectTraditionalFoldTechnique(technique: FoldTechniqueOption) {
        traditionalSelectedFoldTechnique = technique
        restoreTraditionalCanvasModeFor(technique)
        applyTraditionalCanvasSpecToEngine()
        foldContinuousTechniqueIfNeeded()
    }

    private fun updateTraditionalContinuousFoldLayerCount(layerCount: Int) {
        traditionalContinuousFoldLayerCount = layerCount
        if (traditionalSelectedFoldTechnique == FoldTechniqueOption.CONTINUOUS) {
            applyTraditionalCanvasSpecToEngine()
            foldContinuousTechniqueIfNeeded()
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
        val path = PatternCatalog.transformedPathFor(pattern)?.let(engine::displayPathToCanvas) ?: run {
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
        val listensSensor = creaseFoldSideSelected && (
            foldInteractionState is FoldInteractionState.ReadyToFold ||
            foldInteractionState is FoldInteractionState.Previewing ||
            foldInteractionState is FoldInteractionState.Folding
        )
        val canFoldCurrentCrease = crease != null &&
            creaseFoldSideSelected &&
            foldInteractionState != FoldInteractionState.Folded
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
            creaseFoldSideSelected = creaseFoldSideSelected,
            foldInteractionState = foldInteractionState,
            shouldBlockCanvasGestures = blocksCanvasGestures,
            shouldListenFoldSensor = listensSensor,
            isCreaseFeatureAvailable = isCreaseFeatureAvailable,
            canUndo = engine.canUndo,
            canRedo = engine.canRedo,
            canApplyNextCreaseFoldStep = appliedCreaseFoldSteps < creaseFoldSequence.size || canFoldCurrentCrease,
            canExpandCreaseFoldStep = appliedCreaseFoldSteps > 0,
            canExpand = engine.canExpand || engine.isManualCreaseFolded(),
            hasUnsavedCanvasChanges = hasUnsavedCanvasChanges(),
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
        return if (technique == FoldTechniqueOption.CONTINUOUS) {
            CanvasMode.SPECIAL_SHAPE
        } else if (supportsSpecialCanvasMode(technique)) {
            canvasMode
        } else {
            CanvasMode.SECTOR
        }
    }

    private fun defaultCanvasModeFor(technique: FoldTechniqueOption): CanvasMode {
        return if (technique == FoldTechniqueOption.CONTINUOUS) {
            CanvasMode.SPECIAL_SHAPE
        } else if (supportsSpecialCanvasMode(technique)) {
            CanvasMode.SECTOR
        } else {
            CanvasMode.SECTOR
        }
    }

    private fun applyTraditionalCanvasSpecToEngine() {
        val spec = traditionalSelectedFoldTechnique.toCanvasSpec()
        engine.setFoldCanvasSpec(spec)
    }

    private fun foldContinuousTechniqueIfNeeded() {
        if (traditionalSelectedFoldTechnique == FoldTechniqueOption.CONTINUOUS && !engine.isFolded) {
            engine.toggleFold()
        }
    }

    private fun updatePaperShape(
        shape: com.example.kpappercutting.data.model.PaperShape,
        recordHistory: Boolean = true
    ) {
        clearCreaseFoldSequence()
        engine.setShape(shape, recordHistory = recordHistory)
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
            traditionalSelectedFoldTechnique.toCanvasSpec()
        } else {
            FoldCanvasRegistry.getFreeCreateCanvasSpec()
        }
        engine.setFoldCanvasSpec(spec, forceRebuild = forceRebuild)
    }

    private fun FoldTechniqueOption.toCanvasSpec(): FoldCanvasSpec {
        return if (this == FoldTechniqueOption.CONTINUOUS) {
            FoldCanvasRegistry.getContinuousHalfFoldSpec(traditionalContinuousFoldLayerCount)
        } else {
            FoldCanvasRegistry.getCanvasSpec(
                foldType = foldType,
                canvasMode = traditionalSelectedCanvasMode
            )
        }
    }

    private fun toggleCreaseMode() {
        if (CreationMode.fromShape(engine.selectedShape) != CreationMode.FREE) return
        when (foldInteractionState) {
            FoldInteractionState.Folded -> {
                crease = createOrRefreshDefaultCrease()
                foldInteractionState = FoldInteractionState.EditingCrease()
                creaseFoldSideSelected = false
            }

            FoldInteractionState.Idle -> {
                crease = createOrRefreshDefaultCrease()
                foldInteractionState = FoldInteractionState.EditingCrease()
                creaseFoldSideSelected = false
            }

            is FoldInteractionState.EditingCrease,
            FoldInteractionState.ReadyToFold,
            is FoldInteractionState.Previewing,
            is FoldInteractionState.Folding -> {
                crease = null
                foldInteractionState = FoldInteractionState.Idle
                creaseFoldSideSelected = false
            }
        }
    }

    private fun beginCreaseEditing(handle: CreaseHandle) {
        if (crease == null) {
            crease = createOrRefreshDefaultCrease()
        }
        foldInteractionState = FoldInteractionState.EditingCrease(activeHandle = handle)
    }

    private fun updateCreaseCenter(
        point: androidx.compose.ui.geometry.Offset,
        snapDistance: Float
    ) {
        val currentCrease = crease ?: return
        val snapshot = engine.paperCanvasSnapshot() ?: return
        crease = creaseToolController.moveCrease(
            crease = currentCrease,
            snapshot = snapshot,
            newCenter = point,
            snapDistance = snapDistance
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

    private fun selectCreaseFoldSide(direction: FoldDirection) {
        if (crease == null) return
        creaseDirection = direction
        creaseFoldSideSelected = true
        if (foldInteractionState !is FoldInteractionState.Folding &&
            foldInteractionState != FoldInteractionState.Folded
        ) {
            foldInteractionState = FoldInteractionState.ReadyToFold
        }
    }

    private fun updateSensorFoldProgress(progress: Float, returnedToNeutral: Boolean) {
        if (crease == null) return
        if (!creaseFoldSideSelected) return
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
        if (!creaseFoldSideSelected) return
        if (appliedCreaseFoldSteps < creaseFoldSequence.size) {
            creaseFoldSequence = creaseFoldSequence.take(appliedCreaseFoldSteps)
        }
        applyCreaseFold(
            creaseToApply = currentCrease,
            direction = creaseDirection
        )
        creaseFoldSequence = creaseFoldSequence + ManualCreaseStep(
            crease = currentCrease,
            direction = creaseDirection
        )
        appliedCreaseFoldSteps = creaseFoldSequence.size
        creaseFoldSideSelected = false
        foldInteractionState = FoldInteractionState.Folded
    }

    private fun applyNextCreaseFoldStep() {
        if (appliedCreaseFoldSteps >= creaseFoldSequence.size) {
            val currentCrease = crease ?: return
            if (!creaseFoldSideSelected) return
            applyCreaseFold(
                creaseToApply = currentCrease,
                direction = creaseDirection
            )
            creaseFoldSequence = creaseFoldSequence + ManualCreaseStep(
                crease = currentCrease,
                direction = creaseDirection
            )
            appliedCreaseFoldSteps = creaseFoldSequence.size
            creaseFoldSideSelected = false
            foldInteractionState = FoldInteractionState.Folded
            return
        }
        if (engine.reapplyStoredManualCreaseFold()) {
            appliedCreaseFoldSteps += 1
            crease = null
            creaseFoldSideSelected = false
            foldInteractionState = if (engine.isManualCreaseFolded()) {
                FoldInteractionState.Folded
            } else {
                FoldInteractionState.Idle
            }
            return
        }
        val step = creaseFoldSequence[appliedCreaseFoldSteps]
        applyCreaseFold(
            creaseToApply = step.crease,
            direction = step.direction
        )
        appliedCreaseFoldSteps += 1
        crease = null
        creaseFoldSideSelected = false
        foldInteractionState = if (engine.isManualCreaseFolded()) {
            FoldInteractionState.Folded
        } else {
            FoldInteractionState.Idle
        }
    }

    private fun expandCreaseFold() {
        if (appliedCreaseFoldSteps <= 0 || !engine.isManualCreaseFolded()) {
            crease = null
            creaseFoldSideSelected = false
            foldInteractionState = FoldInteractionState.Idle
            return
        }
        engine.expandManualCreaseFold()
        appliedCreaseFoldSteps = (appliedCreaseFoldSteps - 1).coerceAtLeast(0)
        crease = null
        creaseFoldSideSelected = false
        foldInteractionState = if (engine.isManualCreaseFolded()) {
            FoldInteractionState.Folded
        } else {
            FoldInteractionState.Idle
        }
    }

    private fun applyCreaseFold(
        creaseToApply: FoldCrease,
        direction: FoldDirection
    ) {
        val geometryPolygon = engine.currentPaperPolygon().takeIf { it.size >= 3 }
            ?: engine.paperCanvasSnapshot()?.let(paperGeometryEngine::buildPaperPolygon)
            ?: return
        val geometry = paperGeometryEngine.resolveFoldGeometry(
            polygon = geometryPolygon,
            crease = creaseToApply,
            direction = direction
        )
        val foldedCompositeBitmap = engine.buildManualCreaseFoldCompositeBitmap(
            staticPolygon = geometry.staticPolygon,
            movingPolygon = geometry.movingPolygon,
            mirroredMovingPolygon = geometry.mirroredMovingPolygon,
            crease = creaseToApply,
            direction = direction
        )
        engine.commitManualCreaseFold(
            foldedPolygons = listOf(
                geometry.staticPolygon,
                geometry.mirroredMovingPolygon
            ),
            crease = creaseToApply,
            direction = direction,
            foldedCompositeBitmap = foldedCompositeBitmap
        )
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

    private fun clearCreaseFoldSequence() {
        creaseFoldSequence = emptyList()
        appliedCreaseFoldSteps = 0
        creaseFoldSideSelected = false
    }
}
