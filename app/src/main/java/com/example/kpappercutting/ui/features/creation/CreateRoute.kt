// 该文件用于承接创作页的 ViewModel 与导航入口，把状态驱动的 Route 与纯渲染 Screen 分离开。
package com.example.kpappercutting.ui.features.creation

import android.graphics.ImageDecoder
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.util.GalleryExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class CreateSubRoute {
    MAIN,
    ADD_PATTERN,
    AI_PORTRAIT
}

private enum class CreatePublishType(
    val title: String,
    val successMessage: String
) {
    RESULT(title = "分享结果图", successMessage = "结果图已提交，审核通过后将在动态圈展示"),
    DRAFT(title = "分享草稿", successMessage = "草稿已提交，审核通过后其他人可继续剪刻")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRoute(
    onBack: () -> Unit = {},
    onMenuAction: (CreationMenuAction) -> Unit = {},
    initialDraftUrl: String? = null,
    initialLocalDraftId: String? = null,
    onSharedDraftConsumed: () -> Unit = {},
    onLocalDraftConsumed: () -> Unit = {},
    onCommunityPostCreated: () -> Unit = {},
    viewModel: CreateViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val generationRepository = remember(context) { StubAiPortraitGenerationRepository(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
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
    var portraitPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var portraitPreviewUriString by rememberSaveable {
        mutableStateOf(CreateSessionMemoryStore.routeSessionState?.portraitPreviewUriString)
    }
    var portraitStatusMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isPortraitProcessing by rememberSaveable { mutableStateOf(false) }
    var isShareSheetVisible by rememberSaveable { mutableStateOf(false) }
    var publishType by rememberSaveable { mutableStateOf<CreatePublishType?>(null) }
    var isPublishing by rememberSaveable { mutableStateOf(false) }
    var isExitConfirmVisible by rememberSaveable { mutableStateOf(false) }
    var isSavingBeforeExit by rememberSaveable { mutableStateOf(false) }
    var shouldPersistSession by remember { mutableStateOf(true) }
    var didInitializeEntrySession by rememberSaveable { mutableStateOf(false) }
    val currentShouldPersistSession = rememberUpdatedState(shouldPersistSession)
    val shouldListenFoldSensor by rememberUpdatedState(
        newValue = currentSubRoute == CreateSubRoute.MAIN && viewModel.uiState.shouldListenFoldSensor
    )

    fun leaveCreateWithoutSaving() {
        shouldPersistSession = false
        viewModel.discardSession()
        onBack()
    }

    fun leaveCreateAfterSaving() {
        shouldPersistSession = false
        viewModel.markCleanAndClearSession()
        onBack()
    }

    fun requestExitCreate() {
        if (currentSubRoute != CreateSubRoute.MAIN) {
            currentSubRoute = CreateSubRoute.MAIN
        } else if (viewModel.hasPendingDraftWork()) {
            isExitConfirmVisible = true
        } else {
            leaveCreateWithoutSaving()
        }
    }

    BackHandler {
        requestExitCreate()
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
                    if (currentShouldPersistSession.value) {
                        viewModel.persistSession()
                    }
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
            if (currentShouldPersistSession.value) {
                viewModel.persistSession()
            }
        }
    }

    LaunchedEffect(context, portraitPreviewUriString) {
        portraitPreviewBitmap = portraitPreviewUriString
            ?.let(Uri::parse)
            ?.let { previewUri ->
                runCatching {
                    withContext(Dispatchers.IO) {
                        val source = ImageDecoder.createSource(context.contentResolver, previewUri)
                        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        }
                    }
                }.getOrNull()
            }
    }

    LaunchedEffect(Unit) {
        if (!didInitializeEntrySession && initialDraftUrl.isNullOrBlank() && initialLocalDraftId.isNullOrBlank()) {
            didInitializeEntrySession = true
            viewModel.startPlainCreationSession()
        }
    }

    LaunchedEffect(initialLocalDraftId) {
        val draftId = initialLocalDraftId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        didInitializeEntrySession = true
        val result = viewModel.loadLocalDraft(context, draftId)
        result.fold(
            onSuccess = {
                Toast.makeText(context, "草稿已载入，可以继续剪刻", Toast.LENGTH_SHORT).show()
                onLocalDraftConsumed()
            },
            onFailure = { throwable ->
                Toast.makeText(
                    context,
                    throwable.message ?: "草稿载入失败",
                    Toast.LENGTH_SHORT
                ).show()
                onLocalDraftConsumed()
            }
        )
    }

    LaunchedEffect(initialDraftUrl) {
        val url = initialDraftUrl?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        didInitializeEntrySession = true
        val result = viewModel.loadSharedDraft(context, url)
        result.fold(
            onSuccess = {
                Toast.makeText(context, "草稿已载入，可以继续剪刻", Toast.LENGTH_SHORT).show()
                onSharedDraftConsumed()
            },
            onFailure = { throwable ->
                Toast.makeText(
                    context,
                    throwable.message ?: "草稿载入失败",
                    Toast.LENGTH_SHORT
                ).show()
                onSharedDraftConsumed()
            }
        )
    }

    DisposableEffect(
        currentSubRoute,
        isPatternSheetVisible,
        portraitPreviewUriString,
        portraitStatusMessage
    ) {
        onDispose {
            CreateSessionMemoryStore.routeSessionState =
                (CreateSessionMemoryStore.routeSessionState ?: CreateRouteSessionState()).copy(
                    portraitPreviewUriString = portraitPreviewUriString,
                    portraitStatusMessage = portraitStatusMessage
                )
        }
    }

    when (currentSubRoute) {
        CreateSubRoute.MAIN -> {
            CreateScreen(
                uiState = viewModel.uiState,
                engine = viewModel.engine,
                onAction = viewModel::onAction,
                isPatternSheetVisible = isPatternSheetVisible,
                onPatternSheetVisibilityChange = { isPatternSheetVisible = it },
                onOpenAddPattern = { currentSubRoute = CreateSubRoute.ADD_PATTERN },
                onCanvasSizeChanged = viewModel::attachCanvasSize,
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
                        currentSubRoute = CreateSubRoute.AI_PORTRAIT
                    }
                },
                onMenuAction = { action ->
                    if (action == CreationMenuAction.INITIALIZE_CANVAS) {
                        viewModel.resetCanvas()
                    } else if (action == CreationMenuAction.SAVE_DRAFT) {
                        coroutineScope.launch {
                            val result = viewModel.saveLocalDraft(context)
                            Toast.makeText(
                                context,
                                result.exceptionOrNull()?.message ?: "草稿已保存",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else if (action == CreationMenuAction.PUBLISH_TO_COMMUNITY) {
                        isShareSheetVisible = true
                    } else if (action == CreationMenuAction.EXPORT_TO_GALLERY) {
                        coroutineScope.launch {
                            val bitmap = viewModel.engine.renderSquareShareBitmap()
                            val exportResult = if (bitmap == null) {
                                Result.failure(IllegalStateException("当前没有可导出的图形"))
                            } else {
                                withContext(Dispatchers.IO) {
                                    GalleryExporter.exportBitmapToGallery(
                                        context = context,
                                        bitmap = bitmap,
                                        displayNamePrefix = "kpappercutting"
                                    )
                                }
                            }

                            val message = exportResult.fold(
                                onSuccess = { fileName -> "已导出到相册：$fileName" },
                                onFailure = { throwable ->
                                    throwable.message ?: "导出失败，请稍后重试"
                                }
                            )
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        onMenuAction(action)
                    }
                },
                onBack = ::requestExitCreate
            )
        }

        CreateSubRoute.AI_PORTRAIT -> {
            AiPortraitGenerationScreen(
                previewBitmap = portraitPreviewBitmap,
                isProcessing = isPortraitProcessing,
                statusMessage = portraitStatusMessage,
                initialSessionState = CreateSessionMemoryStore.routeSessionState,
                onBack = { currentSubRoute = CreateSubRoute.MAIN },
                onSessionStateChange = { sessionState ->
                    CreateSessionMemoryStore.routeSessionState = sessionState.copy(
                        portraitPreviewUriString = portraitPreviewUriString,
                        portraitStatusMessage = portraitStatusMessage
                    )
                },
                onGenerate = { request ->
                    coroutineScope.launch {
                        isPortraitProcessing = true
                        portraitStatusMessage = "正在准备上传参考图并请求生成预览..."
                        val generationResult = withContext(Dispatchers.IO) {
                            generationRepository.generatePreview(request)
                        }
                        isPortraitProcessing = false
                        generationResult.fold(
                            onSuccess = { result ->
                                portraitPreviewBitmap = result.previewBitmap
                                portraitPreviewUriString = result.upload.localCacheUri.toString()
                                portraitStatusMessage = result.statusMessage
                                Toast.makeText(context, "预览结果已回填", Toast.LENGTH_SHORT).show()
                            },
                            onFailure = { throwable ->
                                portraitPreviewBitmap = null
                                portraitPreviewUriString = null
                                portraitStatusMessage = null
                                Toast.makeText(
                                    context,
                                    throwable.message ?: "AI 预览生成失败",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                },
                onApplyToCanvas = { clearExistingSketch ->
                    val preview = portraitPreviewBitmap
                    if (preview == null) {
                        Toast.makeText(context, "请先生成预览结果", Toast.LENGTH_SHORT).show()
                    } else {
                        val applied = viewModel.engine.importSketchBitmap(
                            bitmap = preview,
                            clearExistingSketch = clearExistingSketch
                        )
                        if (applied) {
                            Toast.makeText(context, "AI 结果已附着到创作画布", Toast.LENGTH_SHORT).show()
                            portraitPreviewUriString = null
                            CreateSessionMemoryStore.routeSessionState = null
                            currentSubRoute = CreateSubRoute.MAIN
                        } else {
                            Toast.makeText(
                                context,
                                "当前画布状态不支持导入，请先展开并退出折叠相关操作。",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            )
        }

        CreateSubRoute.ADD_PATTERN -> {
            AddPatternScreen(
                customPatterns = viewModel.uiState.customPatterns,
                onBack = { currentSubRoute = CreateSubRoute.MAIN },
                onPatternImported = { uri ->
                    coroutineScope.launch {
                        val importResult = withContext(Dispatchers.IO) {
                            PatternImportUtils.importCustomPattern(
                                context = context,
                                uri = uri,
                                displayName = "自定义图案 ${viewModel.uiState.customPatterns.size + 1}"
                            )
                        }
                        importResult.fold(
                            onSuccess = { pattern ->
                                viewModel.onAction(CreateUiAction.AddCustomPattern(pattern))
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

    if (isShareSheetVisible) {
        CreateShareSheet(
            onDismissRequest = { isShareSheetVisible = false },
            onSaveDraft = {
                isShareSheetVisible = false
                coroutineScope.launch {
                    val result = viewModel.saveLocalDraft(context)
                    Toast.makeText(
                        context,
                        result.exceptionOrNull()?.message ?: "草稿已保存",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onShareDraft = {
                isShareSheetVisible = false
                publishType = CreatePublishType.DRAFT
            },
            onShareResult = {
                isShareSheetVisible = false
                publishType = CreatePublishType.RESULT
            },
            onExportGallery = {
                isShareSheetVisible = false
                coroutineScope.launch {
                    val bitmap = viewModel.engine.renderSquareShareBitmap()
                    val exportResult = if (bitmap == null) {
                        Result.failure(IllegalStateException("当前没有可导出的图形"))
                    } else {
                        withContext(Dispatchers.IO) {
                            GalleryExporter.exportBitmapToGallery(
                                context = context,
                                bitmap = bitmap,
                                displayNamePrefix = "kpappercutting"
                            )
                        }
                    }
                    Toast.makeText(
                        context,
                        exportResult.exceptionOrNull()?.message ?: "已导出到相册：${exportResult.getOrNull()}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    publishType?.let { type ->
        CreatePublishSheet(
            type = type,
            defaultCategory = if (viewModel.uiState.creationMode == CreationMode.TRADITIONAL) {
                "传统纹样"
            } else {
                "自由创作"
            },
            isPublishing = isPublishing,
            onDismissRequest = {
                if (!isPublishing) {
                    publishType = null
                }
            },
            onPublish = { content, category ->
                coroutineScope.launch {
                    isPublishing = true
                    val result = if (type == CreatePublishType.DRAFT) {
                        viewModel.shareDraftToCommunity(context, content, category)
                    } else {
                        viewModel.shareResultToCommunity(context, content, category)
                    }
                    isPublishing = false
                    result.fold(
                        onSuccess = {
                            publishType = null
                            onCommunityPostCreated()
                            Toast.makeText(context, type.successMessage, Toast.LENGTH_SHORT).show()
                        },
                        onFailure = { throwable ->
                            Toast.makeText(
                                context,
                                throwable.message ?: "发布失败，请稍后重试",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            }
        )
    }

    if (isExitConfirmVisible) {
        AlertDialog(
            onDismissRequest = {
                if (!isSavingBeforeExit) {
                    isExitConfirmVisible = false
                }
            },
            title = { Text("保存当前草稿？") },
            text = { Text("离开创作页前，可以把当前剪纸保存到我的页草稿箱。") },
            confirmButton = {
                TextButton(
                    enabled = !isSavingBeforeExit,
                    onClick = {
                        coroutineScope.launch {
                            isSavingBeforeExit = true
                            val result = viewModel.saveLocalDraft(context)
                            isSavingBeforeExit = false
                            result.fold(
                                onSuccess = {
                                    isExitConfirmVisible = false
                                    Toast.makeText(context, "草稿已保存", Toast.LENGTH_SHORT).show()
                                    leaveCreateAfterSaving()
                                },
                                onFailure = { throwable ->
                                    Toast.makeText(
                                        context,
                                        throwable.message ?: "草稿保存失败",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    }
                ) {
                    Text(if (isSavingBeforeExit) "保存中..." else "保存并退出")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSavingBeforeExit,
                    onClick = {
                        isExitConfirmVisible = false
                        leaveCreateWithoutSaving()
                    }
                ) {
                    Text("不保存退出")
                }
                TextButton(
                    enabled = !isSavingBeforeExit,
                    onClick = { isExitConfirmVisible = false }
                ) {
                    Text("继续创作")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateShareSheet(
    onDismissRequest: () -> Unit,
    onSaveDraft: () -> Unit,
    onShareDraft: () -> Unit,
    onShareResult: () -> Unit,
    onExportGallery: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFFFFFBF7),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text("创作分享", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            ListItem(headlineContent = { Text("保存草稿") }, supportingContent = { Text("保存当前状态，下次继续剪刻") }, modifier = Modifier.fillMaxWidth(), trailingContent = { TextButton(onClick = onSaveDraft) { Text("保存") } })
            ListItem(headlineContent = { Text("分享草稿") }, supportingContent = { Text("其他人可从动态进入创作页继续剪刻") }, modifier = Modifier.fillMaxWidth(), trailingContent = { TextButton(onClick = onShareDraft) { Text("分享") } })
            ListItem(headlineContent = { Text("分享结果图") }, supportingContent = { Text("发布当前展开后的作品图片") }, modifier = Modifier.fillMaxWidth(), trailingContent = { TextButton(onClick = onShareResult) { Text("分享") } })
            ListItem(headlineContent = { Text("导出到相册") }, supportingContent = { Text("保存图片到本机相册") }, modifier = Modifier.fillMaxWidth(), trailingContent = { TextButton(onClick = onExportGallery) { Text("导出") } })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePublishSheet(
    type: CreatePublishType,
    defaultCategory: String,
    isPublishing: Boolean,
    onDismissRequest: () -> Unit,
    onPublish: (content: String, category: String) -> Unit
) {
    var content by rememberSaveable(type) { mutableStateOf("") }
    var category by rememberSaveable(type, defaultCategory) { mutableStateOf(defaultCategory) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFFFFFBF7),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(type.title, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                placeholder = { Text("分享你的剪纸心得...") },
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("作品分类") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = { onPublish(content, category.ifBlank { defaultCategory }) },
                enabled = !isPublishing,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB02621))
            ) {
                if (isPublishing) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("发布")
                }
            }
        }
    }
}
