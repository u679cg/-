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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class CreateSubRoute {
    MAIN,
    ADD_PATTERN,
    AI_IMAGE
}

@Composable
fun CreateRoute(
    onBack: () -> Unit = {},
    onMenuAction: (CreationMenuAction) -> Unit = {},
    viewModel: CreateViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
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
                viewModel.persistSession()
                Toast.makeText(context, "AI 结果已附着到创作画布", Toast.LENGTH_SHORT).show()
                return@LaunchedEffect
            }
            delay(120)
        }
        Toast.makeText(context, "画布尚未准备好，请稍后再试", Toast.LENGTH_SHORT).show()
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
                        currentSubRoute = CreateSubRoute.AI_IMAGE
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

        CreateSubRoute.AI_IMAGE -> {
            AiImageGenerationRoute(
                title = "AI 创作",
                onBack = { currentSubRoute = CreateSubRoute.MAIN },
                onUseForPaperCut = { image ->
                    val applied = viewModel.engine.importSketchBitmap(
                        bitmap = image.bitmap,
                        clearExistingSketch = true
                    )
                    if (applied) {
                        viewModel.persistSession()
                        Toast.makeText(context, "AI 结果已附着到创作画布", Toast.LENGTH_SHORT).show()
                        currentSubRoute = CreateSubRoute.MAIN
                    } else {
                        Toast.makeText(
                            context,
                            "当前画布状态不支持导入，请先展开并退出折叠相关操作。",
                            Toast.LENGTH_SHORT
                        ).show()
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
