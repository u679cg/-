// 该文件用于承载创作页的状态与业务逻辑，负责处理画布编辑、撤销重做和工具切换。
package com.example.kpappercutting.ui.features.creation

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.CreatePostRequest
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.ui.features.creation.engine.PaperCutEngine
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private data class ManualCreaseStep(
    val crease: FoldCrease,
    val direction: FoldDirection
)

class CreateViewModel : ViewModel() {
    val engine = PaperCutEngine()
    private val apiService = ApiService.create()
    private val gson = Gson()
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
    private var creaseFoldSequence: List<ManualCreaseStep> = emptyList()
    private var appliedCreaseFoldSteps: Int = 0
    private var activeLocalDraftId: String? = null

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
            is CreateUiAction.UpdateCreaseCenter -> updateCreaseCenter(
                point = action.point,
                snapDistance = action.snapDistance
            )
            is CreateUiAction.UpdateCreaseAngle -> updateCreaseAngle(action.point)
            CreateUiAction.EndCreaseEdit -> endCreaseEditing()
            CreateUiAction.ToggleCreaseDirection -> toggleCreaseDirection()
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
            CreateUiAction.ClearCanvas -> {
                clearCreaseFoldSequence()
                activePattern = null
                engine.clearCanvasPreservingFoldSelection()
            }
            CreateUiAction.DeleteActivePattern -> activePattern = null
            CreateUiAction.ConfirmActivePattern -> confirmActivePattern()
            CreateUiAction.Undo -> engine.undo()
            CreateUiAction.Redo -> engine.redo()
        }
        syncUiState()
    }

    fun resetCanvas() {
        engine.resetAll()
        activeLocalDraftId = null
        creaseFoldSequence = emptyList()
        appliedCreaseFoldSteps = 0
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
        applyCanvasSpecToEngineForMode(forceRebuild = true)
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

    suspend fun saveLocalDraft(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val draft = engine.exportPersistentDraft()
                ?: error("当前画布还没有可保存的内容")
            val previewBase64 = engine.renderSharePreviewBitmap().toPngBase64()
            val savedDraft = CreationDraftStore.saveDraft(
                context = context,
                draft = draft,
                previewImageBase64 = previewBase64,
                existingDraftId = activeLocalDraftId
            )
            activeLocalDraftId = savedDraft.id
            Unit
        }
    }

    suspend fun loadLocalDraftIfAvailable(context: Context): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            if (CreateSessionMemoryStore.engineSessionState != null) return@runCatching false
            val draftId = CreationDraftStore.latestDraftId(context) ?: return@runCatching false
            val savedDraft = CreationDraftStore.readDraft(context, draftId) ?: return@runCatching false
            engine.restorePersistentDraft(savedDraft.draft)
            activeLocalDraftId = savedDraft.id
            syncSelectionStateAfterDraftRestore()
            CreateSessionMemoryStore.engineSessionState = null
            CreateSessionMemoryStore.uiSessionState = null
            true
        }
    }.also {
        if (it.getOrDefault(false)) {
            syncUiState()
            persistSession()
        }
    }

    suspend fun loadLocalDraft(context: Context, draftId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val savedDraft = CreationDraftStore.readDraft(context, draftId)
                ?: error("草稿不存在或已被删除")
            engine.restorePersistentDraft(savedDraft.draft)
            activeLocalDraftId = savedDraft.id
            syncSelectionStateAfterDraftRestore()
        }
    }.also {
        if (it.isSuccess) {
            CreateSessionMemoryStore.engineSessionState = null
            CreateSessionMemoryStore.uiSessionState = null
            syncUiState()
            persistSession()
        }
    }

    suspend fun loadSharedDraft(context: Context, draftUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resolvedUrl = ApiService.getFullImageUrl(draftUrl) ?: draftUrl
            val response = apiService.downloadFile(resolvedUrl)
            if (!response.isSuccessful) {
                error("草稿下载失败：${response.code()}")
            }
            val body = response.body()?.string().orEmpty()
            val draft = gson.fromJson(body, PersistentCreationDraft::class.java)
            engine.restorePersistentDraft(draft)
            val savedDraft = CreationDraftStore.saveDraft(
                context = context,
                draft = draft,
                previewImageBase64 = engine.renderSharePreviewBitmap().toPngBase64(),
                existingDraftId = null
            )
            activeLocalDraftId = savedDraft.id
            syncSelectionStateAfterDraftRestore()
            Unit
        }
    }.also {
        if (it.isSuccess) {
            CreateSessionMemoryStore.engineSessionState = null
            CreateSessionMemoryStore.uiSessionState = null
            syncUiState()
            persistSession()
        }
    }

    suspend fun shareResultToCommunity(
        context: Context,
        content: String,
        category: String
    ): Result<Unit> = shareToCommunity(
        context = context,
        content = content,
        category = category,
        includeDraft = false
    )

    suspend fun shareDraftToCommunity(
        context: Context,
        content: String,
        category: String
    ): Result<Unit> = shareToCommunity(
        context = context,
        content = content,
        category = category,
        includeDraft = true
    )

    private suspend fun shareToCommunity(
        context: Context,
        content: String,
        category: String,
        includeDraft: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = UserSession.currentUser?.id ?: error("请先登录后再发布")
            val previewBitmap = engine.renderSharePreviewBitmap()
                ?: error("当前没有可分享的剪纸内容")
            val previewFile = bitmapToTempJpeg(context, previewBitmap)
            val previewPart = MultipartBody.Part.createFormData(
                "image",
                previewFile.name,
                previewFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
            )
            val uploadImageResponse = apiService.uploadPostImage(previewPart)
            if (!uploadImageResponse.isSuccessful) {
                error("封面上传失败：${uploadImageResponse.code()}")
            }
            val imageUrl = uploadImageResponse.body()?.get("url")
                ?: error("封面上传失败：服务器没有返回图片地址")

            val draftUrl = if (includeDraft) {
                val draft = engine.exportPersistentDraft()
                    ?: error("当前画布还没有可分享的草稿内容")
                val savedDraft = CreationDraftStore.saveDraft(
                    context = context,
                    draft = draft,
                    previewImageBase64 = previewBitmap.toPngBase64(),
                    existingDraftId = activeLocalDraftId
                )
                activeLocalDraftId = savedDraft.id
                val draftFile = File(context.cacheDir, "creation_draft_${UUID.randomUUID()}.json").apply {
                    writeText(gson.toJson(draft))
                }
                val draftPart = MultipartBody.Part.createFormData(
                    "draft",
                    draftFile.name,
                    draftFile.asRequestBody("application/json".toMediaTypeOrNull())
                )
                val uploadDraftResponse = apiService.uploadPostDraft(draftPart)
                if (!uploadDraftResponse.isSuccessful) {
                    error("草稿上传失败：${uploadDraftResponse.code()}")
                }
                uploadDraftResponse.body()?.get("url")
                    ?: error("草稿上传失败：服务器没有返回草稿地址")
            } else {
                null
            }

            val createResponse = apiService.createPost(
                CreatePostRequest(
                    userId = userId,
                    content = content.ifBlank {
                        if (includeDraft) "分享了一个可继续剪刻的剪纸草稿" else "分享了剪纸作品"
                    },
                    category = category,
                    imageUrl = imageUrl,
                    imageUrls = imageUrl,
                    showLocation = false,
                    locationName = "",
                    shareType = if (includeDraft) "DRAFT" else "RESULT",
                    draftUrl = draftUrl
                )
            )
            if (!createResponse.isSuccessful) {
                error("发布失败：${createResponse.code()}")
            }
        }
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
            canApplyNextCreaseFoldStep = appliedCreaseFoldSteps < creaseFoldSequence.size,
            canExpandCreaseFoldStep = appliedCreaseFoldSteps > 0,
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

    private fun updatePaperShape(shape: com.example.kpappercutting.data.model.PaperShape) {
        clearCreaseFoldSequence()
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
            }

            FoldInteractionState.Idle -> {
                crease = createOrRefreshDefaultCrease()
                foldInteractionState = FoldInteractionState.EditingCrease()
            }

            is FoldInteractionState.EditingCrease,
            FoldInteractionState.ReadyToFold,
            is FoldInteractionState.Previewing,
            is FoldInteractionState.Folding -> {
                crease = null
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
        foldInteractionState = FoldInteractionState.Folded
    }

    private fun applyNextCreaseFoldStep() {
        if (appliedCreaseFoldSteps >= creaseFoldSequence.size) return
        if (engine.reapplyStoredManualCreaseFold()) {
            appliedCreaseFoldSteps += 1
            crease = null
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
        foldInteractionState = if (engine.isManualCreaseFolded()) {
            FoldInteractionState.Folded
        } else {
            FoldInteractionState.Idle
        }
    }

    private fun expandCreaseFold() {
        if (appliedCreaseFoldSteps <= 0 || !engine.isManualCreaseFolded()) {
            crease = null
            foldInteractionState = FoldInteractionState.Idle
            return
        }
        engine.expandManualCreaseFold()
        appliedCreaseFoldSteps = (appliedCreaseFoldSteps - 1).coerceAtLeast(0)
        crease = null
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
    }

    private fun syncSelectionStateAfterDraftRestore() {
        traditionalSelectedFoldTechnique = FoldTechniqueOption.fromFoldMode(engine.foldMode)
        traditionalSelectedCanvasMode = defaultCanvasModeFor(traditionalSelectedFoldTechnique)
        traditionalCanvasModeSelections = emptyMap()
        activePattern = null
        crease = null
        foldInteractionState = if (engine.isManualCreaseFolded()) {
            FoldInteractionState.Folded
        } else {
            FoldInteractionState.Idle
        }
        creaseFoldSequence = emptyList()
        appliedCreaseFoldSteps = 0
    }

    private fun bitmapToTempJpeg(context: Context, bitmap: Bitmap): File {
        val file = File(context.cacheDir, "creation_share_${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)
        }
        return file
    }
}
