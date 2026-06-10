// 该文件用于承接创作页的 ViewModel 与导航入口，把状态驱动的 Route 与纯渲染 Screen 分离开。
package com.example.kpappercutting.ui.features.creation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.ImageDecoder
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.kpappercutting.data.draft.DraftRepository
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.ui.theme.BackgroundCream
import com.example.kpappercutting.ui.theme.PaperRed
import com.example.kpappercutting.util.createDraftShareUri
import com.example.kpappercutting.util.GalleryExporter
import com.example.kpappercutting.util.toCenteredScreenSquare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private enum class CreateSubRoute {
    MAIN,
    ADD_PATTERN,
    AI_IMAGE
}

@Composable
fun CreateRoute(
    onBack: () -> Unit = {},
    onMenuAction: (CreationMenuAction) -> Unit = {},
    onShareEditableDraft: (draftUri: Uri, coverUri: Uri) -> Unit = { _, _ -> },
    initialSharedDraftUrl: String? = null,
    initialDraftId: String? = null,
    freshEntryKey: Int = 0,
    viewModel: CreateViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val draftRepository = remember(context) { DraftRepository.getInstance(context) }
    val customPatternRepository = remember(context) { CustomPatternRepository(context) }
    val foldSensorController = remember(context, viewModel) {
        FoldSensorController(context) { progress, returnedToNeutral ->
            viewModel.onAction(
                CreateUiAction.UpdateSensorFoldProgress(
                    progress = progress,
                    returnedToNeutral = returnedToNeutral
                )
            )
        }
    }
    var currentSubRoute by rememberSaveable { mutableStateOf(CreateSubRoute.MAIN) }
    var isPatternSheetVisible by rememberSaveable { mutableStateOf(false) }
    var isExitDraftDialogVisible by rememberSaveable { mutableStateOf(false) }
    var isDraftSaveChoiceDialogVisible by rememberSaveable { mutableStateOf(false) }
    var isDraftNameDialogVisible by rememberSaveable { mutableStateOf(false) }
    var pendingExitAfterDraftSave by rememberSaveable { mutableStateOf(false) }
    var pendingSaveAsCopy by rememberSaveable { mutableStateOf(true) }
    var loadedInitialDraftId by rememberSaveable { mutableStateOf<String?>(null) }
    var loadedSharedDraftUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var currentDraftId by rememberSaveable { mutableStateOf(initialDraftId) }
    var isSavingDraft by rememberSaveable { mutableStateOf(false) }
    val shouldListenFoldSensor by rememberUpdatedState(
        newValue = currentSubRoute == CreateSubRoute.MAIN && viewModel.uiState.shouldListenFoldSensor
    )
    var isMainCanvasHiddenForEntryLoad by remember {
        mutableStateOf(
            initialDraftId != null ||
                initialSharedDraftUrl != null ||
                CreateSessionMemoryStore.pendingAiPatternImage != null
        )
    }

    LaunchedEffect(isSavingDraft) {
        CreateSessionMemoryStore.isSavingDraft = isSavingDraft
    }

    LaunchedEffect(UserSession.currentUser?.id) {
        val localPatterns = withContext(Dispatchers.IO) {
            customPatternRepository.loadLocalPatterns()
        }
        if (localPatterns.isNotEmpty() || UserSession.currentUser == null) {
            viewModel.replaceCustomPatterns(localPatterns)
        }

        val remotePatterns = withContext(Dispatchers.IO) {
            customPatternRepository.refreshFromRemoteForCurrentUser(
                force = localPatterns.isEmpty()
            )
        }
        if (remotePatterns != null) {
            viewModel.replaceCustomPatterns(remotePatterns)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            CreateSessionMemoryStore.isSavingDraft = false
            CreateSessionMemoryStore.blockingOverlayMessage = null
            CreateSessionMemoryStore.blockingOverlayProgress = null
        }
    }

    fun showDraftOpeningOverlay(message: String) {
        CreateSessionMemoryStore.blockingOverlayMessage = message
        CreateSessionMemoryStore.blockingOverlayProgress = 0f
    }

    fun hideDraftOpeningOverlay() {
        CreateSessionMemoryStore.blockingOverlayMessage = null
        CreateSessionMemoryStore.blockingOverlayProgress = null
    }

    suspend fun advanceDraftOpeningProgress() {
        var progress = CreateSessionMemoryStore.blockingOverlayProgress ?: 0f
        while (progress < 0.99f) {
            delay(200)
            val step = when {
                progress < 0.32f -> 0.08f
                progress < 0.72f -> 0.045f
                else -> 0.018f
            }
            progress = (progress + step).coerceAtMost(0.99f)
            CreateSessionMemoryStore.blockingOverlayProgress = progress
        }
    }

    suspend fun completeDraftOpeningOverlay() {
        CreateSessionMemoryStore.blockingOverlayProgress = 1f
        delay(240)
        hideDraftOpeningOverlay()
    }

    fun requestSaveDraft(exitAfterSave: Boolean) {
        pendingExitAfterDraftSave = exitAfterSave
        if (currentDraftId == null) {
            pendingSaveAsCopy = true
            isDraftNameDialogVisible = true
        } else {
            isDraftSaveChoiceDialogVisible = true
        }
    }

    fun requestBackFromMainCanvas() {
        if (viewModel.uiState.hasUnsavedCanvasChanges) {
            isExitDraftDialogVisible = true
        } else {
            onBack()
        }
    }

    suspend fun importAiPattern(image: GeneratedAiImage): Result<CustomPattern> {
        val displayName = "AI${image.technique.displayName}图案 ${viewModel.uiState.customPatterns.size + 1}"
        return withContext(Dispatchers.IO) {
            PatternImportUtils.importWhiteCutPattern(
                bitmap = image.bitmap,
                uriString = image.cacheUriString,
                displayName = displayName
            ).map { pattern ->
                customPatternRepository.saveBitmapForCurrentUser(image.bitmap, pattern)
            }
        }
    }

    fun placeAiPatternOnCanvas(
        image: GeneratedAiImage,
        onSuccess: () -> Unit = {},
        onFinished: () -> Unit = {}
    ) {
        coroutineScope.launch {
            CreateSessionMemoryStore.blockingOverlayMessage = "载入画布中"
            CreateSessionMemoryStore.blockingOverlayProgress = null
            try {
                importAiPattern(image).fold(
                    onSuccess = { pattern ->
                        viewModel.addAndPlaceCustomPattern(pattern)
                        Toast.makeText(context, "AI 图案已加入形状镂刻面板", Toast.LENGTH_SHORT).show()
                        onSuccess()
                    },
                    onFailure = { throwable ->
                        Toast.makeText(
                            context,
                            throwable.message ?: "AI 图案提取失败",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            } finally {
                CreateSessionMemoryStore.blockingOverlayMessage = null
                onFinished()
            }
        }
    }

    fun saveCurrentDraft(title: String?, exitAfterSave: Boolean, saveAsCopy: Boolean) {
        if (isSavingDraft) return
        isSavingDraft = true
        coroutineScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val state = viewModel.engine.exportDraftState()
                    val thumbnail = viewModel.engine.getExpandedBitmap()
                        ?.toCenteredScreenSquare(context)
                    val draftId = currentDraftId
                    if (!saveAsCopy && draftId != null) {
                        draftRepository.updateDraft(
                            draftId = draftId,
                            state = state,
                            thumbnail = thumbnail
                        )
                    } else {
                        draftRepository.saveDraft(
                            state = state,
                            title = title,
                            thumbnail = thumbnail
                        )
                    }
                }
            }
            result.fold(
                onSuccess = { entity ->
                    currentDraftId = entity.draftId
                    loadedInitialDraftId = entity.draftId
                    viewModel.markCanvasClean()
                    viewModel.persistSession()
                    Toast.makeText(context, "草稿已保存", Toast.LENGTH_SHORT).show()
                    if (exitAfterSave) {
                        onBack()
                    } else {
                        isSavingDraft = false
                    }
                },
                onFailure = { throwable ->
                    isSavingDraft = false
                    Toast.makeText(
                        context,
                        throwable.message ?: "草稿保存失败",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }

    fun shareEditableDraft() {
        if (isSavingDraft) return
        isSavingDraft = true
        coroutineScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val state = viewModel.engine.exportDraftState()
                    val thumbnail = viewModel.engine.getExpandedBitmap()
                        ?.toCenteredScreenSquare(context)
                    val draftId = currentDraftId
                    val entity = if (draftId != null) {
                        draftRepository.updateDraft(
                            draftId = draftId,
                            state = state,
                            thumbnail = thumbnail
                        )
                    } else {
                        draftRepository.saveDraft(
                            state = state,
                            thumbnail = thumbnail
                        )
                    }
                    entity to draftRepository.prepareDraftForSharing(entity.draftId)
                }
            }
            result.fold(
                onSuccess = { (entity, sharePackage) ->
                    currentDraftId = entity.draftId
                    loadedInitialDraftId = entity.draftId
                    viewModel.markCanvasClean()
                    viewModel.persistSession()
                    isSavingDraft = false
                    onShareEditableDraft(
                        createDraftShareUri(context, sharePackage.draftFile),
                        createDraftShareUri(context, sharePackage.thumbnailFile)
                    )
                },
                onFailure = { throwable ->
                    isSavingDraft = false
                    Toast.makeText(
                        context,
                        throwable.message ?: "分享失败，请稍后重试",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }

    BackHandler {
        if (isSavingDraft) {
            return@BackHandler
        }
        if (currentSubRoute == CreateSubRoute.MAIN) {
            requestBackFromMainCanvas()
        } else {
            currentSubRoute = CreateSubRoute.MAIN
        }
    }

    DisposableEffect(lifecycleOwner, viewModel, shouldListenFoldSensor) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (shouldListenFoldSensor) {
                        foldSensorController.start()
                    }
                }

                Lifecycle.Event.ON_STOP -> {
                    foldSensorController.stop()
                    viewModel.persistSession()
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) && shouldListenFoldSensor) {
            foldSensorController.start()
        } else {
            foldSensorController.stop()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            foldSensorController.stop()
            viewModel.persistSession()
        }
    }

    LaunchedEffect(freshEntryKey, initialDraftId) {
        if (
            initialDraftId == null &&
            initialSharedDraftUrl == null &&
            freshEntryKey > 0 &&
            CreateSessionMemoryStore.handledFreshEntryKey != freshEntryKey
        ) {
            CreateSessionMemoryStore.handledFreshEntryKey = freshEntryKey
            viewModel.resetForFreshEntry()
            loadedInitialDraftId = null
            currentDraftId = null
        }
    }

    LaunchedEffect(currentSubRoute, CreateSessionMemoryStore.pendingAiImportUriString) {
        val pendingUri = CreateSessionMemoryStore.pendingAiImportUriString
        if (currentSubRoute != CreateSubRoute.MAIN || pendingUri == null) return@LaunchedEffect

        val pendingBitmap = withContext(Dispatchers.IO) {
            decodeBitmapFromUriString(context, pendingUri)
        } ?: run {
            CreateSessionMemoryStore.pendingAiImportUriString = null
            Toast.makeText(context, "AI 图片读取失败", Toast.LENGTH_SHORT).show()
            return@LaunchedEffect
        }

        repeat(12) {
            val applied = viewModel.engine.importSketchBitmap(
                bitmap = pendingBitmap,
                clearExistingSketch = true
            )
            if (applied) {
                CreateSessionMemoryStore.pendingAiImportUriString = null
                viewModel.markCanvasChanged()
                viewModel.persistSession()
                Toast.makeText(context, "AI 结果已附着到创作画布", Toast.LENGTH_SHORT).show()
                return@LaunchedEffect
            }
            delay(120)
        }
        Toast.makeText(context, "画布尚未准备好，请稍后再试", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(
        initialDraftId,
        initialSharedDraftUrl,
        CreateSessionMemoryStore.pendingAiPatternImage
    ) {
        val isOpeningDraft = initialDraftId != null && loadedInitialDraftId != initialDraftId
        val isOpeningSharedDraft = initialSharedDraftUrl != null && loadedSharedDraftUrl != initialSharedDraftUrl
        val isOpeningAiPattern = CreateSessionMemoryStore.pendingAiPatternImage != null
        if (isOpeningDraft || isOpeningSharedDraft || isOpeningAiPattern) {
            isMainCanvasHiddenForEntryLoad = true
        }
    }

    LaunchedEffect(currentSubRoute, CreateSessionMemoryStore.pendingAiPatternImage) {
        val pendingImage = CreateSessionMemoryStore.pendingAiPatternImage
        if (currentSubRoute != CreateSubRoute.MAIN || pendingImage == null) return@LaunchedEffect
        CreateSessionMemoryStore.pendingAiPatternImage = null
        placeAiPatternOnCanvas(
            image = pendingImage.image,
            onSuccess = {
                AiImageGenerationSessionStore.markUsedForPaperCut(pendingImage.sessionKey)
            },
            onFinished = {
                isMainCanvasHiddenForEntryLoad = false
            }
        )
    }

    LaunchedEffect(initialDraftId) {
        val draftId = initialDraftId ?: return@LaunchedEffect
        if (loadedInitialDraftId == draftId) {
            hideDraftOpeningOverlay()
            isMainCanvasHiddenForEntryLoad = false
            return@LaunchedEffect
        }
        isMainCanvasHiddenForEntryLoad = true
        showDraftOpeningOverlay("打开草稿中")
        val progressJob = launch {
            advanceDraftOpeningProgress()
        }
        var didOpenDraft = false
        try {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    draftRepository.openDraft(draftId)
                }
            }
            result.fold(
                onSuccess = { dto ->
                    viewModel.importDraftState(dto)
                    loadedInitialDraftId = draftId
                    currentDraftId = draftId
                    didOpenDraft = true
                    Toast.makeText(context, "草稿已打开", Toast.LENGTH_SHORT).show()
                },
                onFailure = { throwable ->
                    Toast.makeText(
                        context,
                        throwable.message ?: "草稿打开失败",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        } finally {
            progressJob.cancel()
            if (didOpenDraft) {
                completeDraftOpeningOverlay()
            } else {
                hideDraftOpeningOverlay()
            }
            isMainCanvasHiddenForEntryLoad = false
        }
    }

    LaunchedEffect(initialSharedDraftUrl) {
        val draftUrl = initialSharedDraftUrl ?: return@LaunchedEffect
        if (loadedSharedDraftUrl == draftUrl) {
            hideDraftOpeningOverlay()
            isMainCanvasHiddenForEntryLoad = false
            return@LaunchedEffect
        }
        isMainCanvasHiddenForEntryLoad = true
        showDraftOpeningOverlay("打开草稿中")
        val progressJob = launch {
            advanceDraftOpeningProgress()
        }
        var didOpenDraft = false
        try {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    draftRepository.openSharedDraft(draftUrl)
                }
            }
            result.fold(
                onSuccess = { dto ->
                    viewModel.importDraftState(dto)
                    loadedSharedDraftUrl = draftUrl
                    loadedInitialDraftId = null
                    currentDraftId = null
                    didOpenDraft = true
                    Toast.makeText(context, "分享草稿已打开", Toast.LENGTH_SHORT).show()
                },
                onFailure = { throwable ->
                    Toast.makeText(
                        context,
                        throwable.message ?: "分享草稿打开失败",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        } finally {
            progressJob.cancel()
            if (didOpenDraft) {
                completeDraftOpeningOverlay()
            } else {
                hideDraftOpeningOverlay()
            }
            isMainCanvasHiddenForEntryLoad = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (isSavingDraft) {
            DraftSavingSystemBarsEffect()
        }

        when (currentSubRoute) {
            CreateSubRoute.MAIN -> {
                if (isMainCanvasHiddenForEntryLoad) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BackgroundCream)
                    )
                } else {
                    CreateScreen(
                        uiState = viewModel.uiState,
                        engine = viewModel.engine,
                        onAction = viewModel::onAction,
                        isPatternSheetVisible = isPatternSheetVisible,
                        onPatternSheetVisibilityChange = { isPatternSheetVisible = it },
                        onOpenAddPattern = { currentSubRoute = CreateSubRoute.ADD_PATTERN },
                        onOpenAiGenerate = {
                            if (viewModel.uiState.isFolded ||
                                viewModel.uiState.foldInteractionState != FoldInteractionState.Idle
                            ) {
                                Toast.makeText(
                                    context,
                                    "请先保持画布展开且退出折痕模式，再进入 AI 生成功能。",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                currentSubRoute = CreateSubRoute.AI_IMAGE
                            }
                        },
                        onDeleteCustomPattern = { pattern ->
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) {
                                    customPatternRepository.deleteForCurrentUser(pattern.id)
                                }
                                viewModel.onAction(CreateUiAction.DeleteCustomPattern(pattern.id))
                                Toast.makeText(context, "图案已删除", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onMenuAction = { action ->
                            if (action == CreationMenuAction.INITIALIZE_CANVAS) {
                                viewModel.resetCanvas()
                            } else if (action == CreationMenuAction.SAVE_DRAFT) {
                                requestSaveDraft(exitAfterSave = false)
                            } else if (action == CreationMenuAction.EXPORT_TO_GALLERY) {
                                coroutineScope.launch {
                                    val exportResult = withContext(Dispatchers.IO) {
                                        val bitmap = viewModel.engine.getExpandedBitmap()
                                            ?: return@withContext Result.failure<String>(
                                                IllegalStateException("当前没有可导出的图形")
                                            )
                                        GalleryExporter.exportBitmapToGallery(
                                            context = context,
                                            bitmap = bitmap,
                                            displayNamePrefix = "kpappercutting"
                                        )
                                    }

                                    val message = exportResult.fold(
                                        onSuccess = { fileName -> "已导出到相册：$fileName" },
                                        onFailure = { throwable ->
                                            throwable.message ?: "导出失败，请稍后重试"
                                        }
                                    )
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            } else if (action == CreationMenuAction.PUBLISH_TO_COMMUNITY) {
                                shareEditableDraft()
                            } else {
                                onMenuAction(action)
                            }
                        },
                        onBack = ::requestBackFromMainCanvas
                    )
                }

                if (isExitDraftDialogVisible) {
                    DraftExitConfirmDialog(
                        onDismiss = { isExitDraftDialogVisible = false },
                        onExitWithoutSaving = {
                            isExitDraftDialogVisible = false
                            onBack()
                        },
                        onSaveAndExit = {
                            isExitDraftDialogVisible = false
                            requestSaveDraft(exitAfterSave = true)
                        }
                    )
                }

                if (isDraftNameDialogVisible) {
                    DraftNameDialog(
                        onDismiss = { isDraftNameDialogVisible = false },
                        onConfirm = { title ->
                            isDraftNameDialogVisible = false
                            saveCurrentDraft(
                                title = title,
                                exitAfterSave = pendingExitAfterDraftSave,
                                saveAsCopy = pendingSaveAsCopy
                            )
                        }
                    )
                }

                if (isDraftSaveChoiceDialogVisible) {
                    DraftSaveChoiceDialog(
                        onDismiss = { isDraftSaveChoiceDialogVisible = false },
                        onSaveOriginal = {
                            isDraftSaveChoiceDialogVisible = false
                            saveCurrentDraft(
                                title = null,
                                exitAfterSave = pendingExitAfterDraftSave,
                                saveAsCopy = false
                            )
                        },
                        onSaveAsCopy = {
                            isDraftSaveChoiceDialogVisible = false
                            pendingSaveAsCopy = true
                            isDraftNameDialogVisible = true
                        }
                    )
                }
            }

            CreateSubRoute.AI_IMAGE -> {
                AiImageGenerationRoute(
                    sessionKey = AiImageGenerationSessionKey.AI_CREATION,
                    title = "AI 创作",
                    onBack = { currentSubRoute = CreateSubRoute.MAIN },
                    onUseForPaperCut = { image ->
                        placeAiPatternOnCanvas(
                            image = image,
                            onSuccess = {
                                AiImageGenerationSessionStore.markUsedForPaperCut(
                                    AiImageGenerationSessionKey.AI_CREATION
                                )
                                currentSubRoute = CreateSubRoute.MAIN
                            }
                        )
                    }
                )
            }

            CreateSubRoute.ADD_PATTERN -> {
                AddPatternScreen(
                    customPatterns = viewModel.uiState.customPatterns,
                    onBack = { currentSubRoute = CreateSubRoute.MAIN },
                    onPatternImported = { uri, extractWhiteArea ->
                        coroutineScope.launch {
                            val importResult = withContext(Dispatchers.IO) {
                                if (extractWhiteArea) {
                                    val bitmap = decodeBitmapFromUriString(context, uri.toString())
                                        ?: error("图片读取失败")
                                    PatternImportUtils.importWhiteCutPattern(
                                        bitmap = bitmap,
                                        uriString = uri.toString(),
                                        displayName = "白区图案 ${viewModel.uiState.customPatterns.size + 1}"
                                    )
                                } else {
                                    PatternImportUtils.importCustomPattern(
                                        context = context,
                                        uri = uri,
                                        displayName = "自定义图案 ${viewModel.uiState.customPatterns.size + 1}"
                                    )
                                }
                            }
                            importResult.fold(
                                onSuccess = { pattern ->
                                    val savedPattern = withContext(Dispatchers.IO) {
                                        customPatternRepository.saveForCurrentUser(pattern)
                                    }
                                    viewModel.onAction(CreateUiAction.AddCustomPattern(savedPattern))
                                    Toast.makeText(context, "图案已导入并提取轮廓", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { throwable ->
                                    Toast.makeText(
                                        context,
                                        throwable.message ?: "图案导入失败",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DraftSavingSystemBarsEffect() {
    val view = LocalView.current
    val scrimColor = Color.Black.copy(alpha = 0.42f).toArgb()

    DisposableEffect(view) {
        val activity = view.context.findActivity()
        val window = activity?.window
        if (window == null) {
            onDispose { }
        } else {
            val previousStatusBarColor = window.statusBarColor
            val insetsController = WindowCompat.getInsetsController(window, view)
            val previousLightStatusBars = insetsController.isAppearanceLightStatusBars

            window.statusBarColor = scrimColor
            insetsController.isAppearanceLightStatusBars = false

            onDispose {
                window.statusBarColor = previousStatusBarColor
                WindowCompat.getInsetsController(window, view)
                    .isAppearanceLightStatusBars = previousLightStatusBars
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun saveShareBitmapToCache(context: Context, bitmap: Bitmap): Uri {
    val dir = File(context.cacheDir, "shared_papercuts").apply { mkdirs() }
    val file = File(dir, "papercut_${UUID.randomUUID()}.png")
    val exportBitmap = bitmap.toCenteredScreenSquare(context)
    FileOutputStream(file).use { output ->
        if (!exportBitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
            throw IllegalStateException("展开图生成失败")
        }
    }
    return Uri.fromFile(file)
}

@Composable
private fun DraftExitConfirmDialog(
    onDismiss: () -> Unit,
    onExitWithoutSaving: () -> Unit,
    onSaveAndExit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundCream,
        title = { Text("是否保存草稿？") },
        text = { Text("退出创作页前，可以先保存当前剪纸草稿。") },
        confirmButton = {
            Column(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExitWithoutSaving,
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = PaperRed
                    )
                ) {
                    Text("不保存退出")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = PaperRed
                    )
                ) {
                    Text("取消")
                }
                Button(
                    onClick = onSaveAndExit,
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaperRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("保存")
                }
            }
        },
        dismissButton = {}
    )
}

@Composable
private fun DraftNameDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var draftName by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundCream,
        title = { Text("保存草稿") },
        text = {
            Column(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                Text("草稿名称")
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = { onConfirm(draftName.trim()) },
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaperRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("确定")
                }
            }
        },
        confirmButton = {},
        dismissButton = {}
    )
}

@Composable
private fun DraftSaveChoiceDialog(
    onDismiss: () -> Unit,
    onSaveOriginal: () -> Unit,
    onSaveAsCopy: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundCream,
        title = { Text("保存草稿") },
        text = { Text("是否另存一份新的草稿？") },
        confirmButton = {
            Column(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveOriginal,
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaperRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("直接保存")
                }
                OutlinedButton(
                    onClick = onSaveAsCopy,
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = PaperRed
                    )
                ) {
                    Text("另存一份")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = PaperRed
                    )
                ) {
                    Text("取消")
                }
            }
        },
        dismissButton = {}
    )
}

private fun decodeBitmapFromUriString(
    context: android.content.Context,
    uriString: String
): Bitmap? {
    return runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, Uri.parse(uriString))
        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }.getOrNull()
}
