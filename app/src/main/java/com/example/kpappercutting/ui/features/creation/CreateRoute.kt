// 该文件用于承接创作页的 ViewModel 与导航入口，把状态驱动的 Route 与纯渲染 Screen 分离开。
package com.example.kpappercutting.ui.features.creation

import android.graphics.ImageDecoder
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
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

@Composable
fun CreateRoute(
    onBack: () -> Unit = {},
    onMenuAction: (CreationMenuAction) -> Unit = {},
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
    val shouldListenFoldSensor by rememberUpdatedState(
        newValue = currentSubRoute == CreateSubRoute.MAIN && viewModel.uiState.shouldListenFoldSensor
    )

    BackHandler {
        if (currentSubRoute == CreateSubRoute.MAIN) {
            onBack()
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
                    } else {
                        onMenuAction(action)
                    }
                },
                onBack = onBack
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
}
