// 该文件用于承载创作页核心画布组件，负责把剪纸引擎内容渲染到 Compose 画布并采集手势。
package com.example.kpappercutting.ui.features.creation.component

import android.graphics.Paint
import android.graphics.Path
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.kpappercutting.ui.features.creation.CreaseHandle
import com.example.kpappercutting.ui.features.creation.CreateUiAction
import com.example.kpappercutting.ui.features.creation.CreateUiState
import com.example.kpappercutting.ui.features.creation.EditTool
import com.example.kpappercutting.ui.features.creation.EditablePatternState
import com.example.kpappercutting.ui.features.creation.FoldAnimationRenderer
import com.example.kpappercutting.ui.features.creation.FoldCrease
import com.example.kpappercutting.ui.features.creation.FoldCreaseToolController
import com.example.kpappercutting.ui.features.creation.FoldInteractionState
import com.example.kpappercutting.ui.features.creation.PatternCatalog
import com.example.kpappercutting.ui.features.creation.PatternDefaults
import com.example.kpappercutting.ui.features.creation.PaperGeometryEngine
import com.example.kpappercutting.ui.features.creation.fitsWithin
import com.example.kpappercutting.ui.features.creation.scaleForCanvasResize
import com.example.kpappercutting.ui.features.creation.scaleUniform
import com.example.kpappercutting.ui.features.creation.withCenter
import com.example.kpappercutting.ui.features.creation.withSize
import com.example.kpappercutting.ui.features.creation.engine.PaperCutEngine
import com.example.kpappercutting.ui.theme.PaperRed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun PaperCanvas(
    uiState: CreateUiState,
    engine: PaperCutEngine,
    modifier: Modifier = Modifier,
    onAction: (CreateUiAction) -> Unit
) {
    val renderVersion = uiState.renderVersion
    val selectedShape = uiState.selectedShape
    val selectedTool = uiState.selectedTool
    val activePattern = uiState.activePattern
    val crease = uiState.crease
    val creaseState = uiState.foldInteractionState
    val currentCrease by rememberUpdatedState(crease)
    val currentCreaseState by rememberUpdatedState(creaseState)
    val currentCreaseDirection by rememberUpdatedState(uiState.creaseDirection)
    val creaseToolController = remember { FoldCreaseToolController() }
    val paperGeometryEngine = remember { PaperGeometryEngine() }
    val foldAnimationRenderer = remember { FoldAnimationRenderer() }
    val density = LocalDensity.current
    val paperCanvasMarginPx = with(density) { 30.dp.toPx() }
    val creaseRotationHandleDistancePx = with(density) { 72.dp.toPx() }
    val creaseCenterSnapDistancePx = with(density) { 22.dp.toPx() }
    val creaseHandleHitRadiusPx = with(density) { 28.dp.toPx() }
    var eraserPreviewCenter by remember { mutableStateOf<Offset?>(null) }
    val paperSnapshot = remember(engine.renderVersion, uiState.selectedShape, uiState.selectedPaperColor) {
        engine.paperCanvasSnapshot()
    }
    val paperPolygon = remember(engine.renderVersion, uiState.selectedShape, uiState.selectedPaperColor) {
        engine.currentPaperPolygon()
    }
    val creaseGeometry = remember(crease, uiState.creaseDirection, paperSnapshot, paperPolygon) {
        if (crease == null) {
            null
        } else {
            val geometryPolygon = paperPolygon.takeIf { it.size >= 3 }
                ?: paperSnapshot?.let(paperGeometryEngine::buildPaperPolygon)
                ?: emptyList()
            if (geometryPolygon.size < 3) {
                null
            } else {
                paperGeometryEngine.resolveFoldGeometry(
                    polygon = geometryPolygon,
                    crease = crease,
                    direction = uiState.creaseDirection
                )
            }
        }
    }
    val currentCreaseGeometry by rememberUpdatedState(creaseGeometry)
    val targetFoldProgress = when (val state = creaseState) {
        FoldInteractionState.Idle,
        FoldInteractionState.ReadyToFold,
        FoldInteractionState.Folded,
        is FoldInteractionState.EditingCrease -> 0f

        is FoldInteractionState.Previewing -> state.progress
        is FoldInteractionState.Folding -> 1f
    }
    val isFoldPreviewActive = when (val state = creaseState) {
        is FoldInteractionState.Previewing -> state.progress > 0.001f
        is FoldInteractionState.Folding -> true
        else -> false
    }
    val animatedFoldProgress by animateFloatAsState(
        targetValue = targetFoldProgress,
        animationSpec = when (creaseState) {
            is FoldInteractionState.Folding -> tween(
                durationMillis = 720,
                easing = FastOutSlowInEasing
            )
            is FoldInteractionState.Previewing -> tween(durationMillis = 90)
            else -> spring()
        },
        label = "crease_fold_progress"
    )

    LaunchedEffect(selectedTool) {
        if (selectedTool != EditTool.ERASER) {
            eraserPreviewCenter = null
        }
    }

    LaunchedEffect(creaseState, animatedFoldProgress) {
        if (creaseState is FoldInteractionState.Folding) {
            onAction(CreateUiAction.SyncFoldingAnimation(animatedFoldProgress))
            if (animatedFoldProgress >= 0.999f) {
                onAction(CreateUiAction.CompleteCreaseFold)
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { size ->
                val previousSnapshot = engine.paperCanvasSnapshot()
                if (
                    activePattern != null &&
                    previousSnapshot != null &&
                    previousSnapshot.canvasWidth > 0 &&
                    previousSnapshot.canvasHeight > 0 &&
                    (previousSnapshot.canvasWidth != size.width || previousSnapshot.canvasHeight != size.height)
                ) {
                    val scaleX = size.width.toFloat() / previousSnapshot.canvasWidth.toFloat()
                    val scaleY = size.height.toFloat() / previousSnapshot.canvasHeight.toFloat()
                    onAction(
                        CreateUiAction.UpdateActivePattern(
                            activePattern.scaleForCanvasResize(
                                scaleX = scaleX,
                                scaleY = scaleY
                            )
                        )
                    )
                }
                engine.attachSize(size.width, size.height, paperCanvasMarginPx)
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(activePattern) {
                    if (activePattern == null) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            while (true) {
                                val event = awaitPointerEvent()
                                val activePointers = event.changes.filter { it.pressed }
                                if (activePointers.isEmpty()) {
                                    break
                                }
                                if (activePointers.size < 2) {
                                    continue
                                }

                                val first = activePointers[0]
                                val second = activePointers[1]
                                val currentCentroid = androidx.compose.ui.geometry.Offset(
                                    x = (first.position.x + second.position.x) / 2f,
                                    y = (first.position.y + second.position.y) / 2f
                                )
                                val previousCentroid = androidx.compose.ui.geometry.Offset(
                                    x = (first.previousPosition.x + second.previousPosition.x) / 2f,
                                    y = (first.previousPosition.y + second.previousPosition.y) / 2f
                                )
                                val currentDistance = distanceBetween(first.position, second.position)
                                val previousDistance = distanceBetween(first.previousPosition, second.previousPosition)
                                    .takeIf { it > 0.01f } ?: currentDistance
                                val zoom = (currentDistance / previousDistance).takeIf { it.isFinite() } ?: 1f
                                val pan = currentCentroid - previousCentroid

                                onAction(CreateUiAction.EndStroke)
                                onAction(
                                    CreateUiAction.TransformCanvas(
                                        centroid = currentCentroid,
                                        pan = pan,
                                        zoom = zoom
                                    )
                                )
                                activePointers.forEach { it.consume() }
                            }
                        }
                    }
                }
                .pointerInput(selectedTool, activePattern, uiState.shouldBlockCanvasGestures) {
                    if (activePattern == null && !uiState.shouldBlockCanvasGestures) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var strokeStarted = true
                            if (selectedTool == EditTool.ERASER) {
                                eraserPreviewCenter = down.position
                            }
                            onAction(CreateUiAction.StartStroke(down.position))

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }

                                if (pressedCount > 1) {
                                    eraserPreviewCenter = null
                                    if (strokeStarted) {
                                        onAction(CreateUiAction.EndStroke)
                                    }
                                    break
                                }

                                val activeChange = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break

                                if (activeChange.changedToUpIgnoreConsumed()) {
                                    eraserPreviewCenter = null
                                    if (strokeStarted) {
                                        onAction(CreateUiAction.EndStroke)
                                    }
                                    break
                                }

                                if (!activeChange.positionChanged()) {
                                    continue
                                }

                                activeChange.consume()
                                if (selectedTool == EditTool.ERASER) {
                                    eraserPreviewCenter = activeChange.position
                                }
                                onAction(CreateUiAction.AppendStrokePoint(activeChange.position))
                            }
                        }
                    }
                }
                .pointerInput(uiState.shouldBlockCanvasGestures, crease != null) {
                    if (uiState.shouldBlockCanvasGestures && crease != null) {
                        awaitEachGesture {
                            val creaseValue = currentCrease ?: return@awaitEachGesture
                            val displayCrease = mapCreaseToDisplay(engine, creaseValue)
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (currentCreaseState == FoldInteractionState.Folded) {
                                return@awaitEachGesture
                            }
                            val centerDisplay = displayCrease.center
                            val rotationDisplay = rotationHandleDisplayPoint(
                                crease = displayCrease,
                                radius = creaseRotationHandleDistancePx
                            )
                            val hitRadius = creaseHandleHitRadiusPx
                            val activeHandle = when {
                                distanceBetween(down.position, centerDisplay) <= hitRadius -> {
                                    CreaseHandle.CENTER
                                }

                                distanceBetween(down.position, rotationDisplay) <= hitRadius -> {
                                    CreaseHandle.ROTATION
                                }

                                else -> {
                                    val geometry = currentCreaseGeometry ?: return@awaitEachGesture
                                    val canvasPoint = engine.displayPointToCanvas(down.position)
                                    val selectedDirection = when {
                                        pointInPolygon(canvasPoint, geometry.movingPolygon) -> currentCreaseDirection
                                        pointInPolygon(canvasPoint, geometry.staticPolygon) -> currentCreaseDirection.toggled()
                                        else -> return@awaitEachGesture
                                    }
                                    onAction(CreateUiAction.SelectCreaseFoldSide(selectedDirection))
                                    down.consume()
                                    return@awaitEachGesture
                                }
                            }
                            onAction(CreateUiAction.StartCreaseEdit(activeHandle))
                            down.consume()

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break

                                if (change.changedToUpIgnoreConsumed()) {
                                    onAction(CreateUiAction.EndCreaseEdit)
                                    change.consume()
                                    break
                                }

                                if (!change.positionChanged()) continue
                                val canvasPoint = engine.displayPointToCanvas(change.position)
                                if (activeHandle == CreaseHandle.CENTER) {
                                    val snapDistance = displayDistanceToCanvas(
                                        engine = engine,
                                        centerDisplay = centerDisplay,
                                        distancePx = creaseCenterSnapDistancePx
                                    )
                                    onAction(
                                        CreateUiAction.UpdateCreaseCenter(
                                            point = canvasPoint,
                                            snapDistance = snapDistance
                                        )
                                    )
                                } else {
                                    onAction(CreateUiAction.UpdateCreaseAngle(canvasPoint))
                                }
                                change.consume()
                            }
                        }
                    }
                }
        ) {
            renderVersion
            selectedShape
            selectedTool
            drawIntoCanvas { canvas ->
                if (crease != null && creaseGeometry != null && isFoldPreviewActive) {
                    engine.renderStaticPreviewBase(
                        canvas = canvas.nativeCanvas,
                        staticPolygon = creaseGeometry.staticPolygon
                    )
                } else {
                    engine.render(canvas.nativeCanvas)
                }
            }
            if (selectedTool == EditTool.ERASER && activePattern == null) {
                eraserPreviewCenter?.let { center ->
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = uiState.selectedEraserSize.strokeWidth / 2f,
                        center = center
                    )
                    drawCircle(
                        color = PaperRed.copy(alpha = 0.95f),
                        radius = uiState.selectedEraserSize.strokeWidth / 2f,
                        center = center,
                        style = Stroke(width = 2f)
                    )
                }
            }
            if (crease != null && creaseGeometry != null && creaseState != FoldInteractionState.Folded) {
                val effectiveState = when (creaseState) {
                    is FoldInteractionState.Folding -> creaseState.copy(progress = animatedFoldProgress)
                    else -> creaseState
                }
                with(foldAnimationRenderer) {
                    draw(
                        FoldAnimationRenderer.RenderModel(
                            crease = mapCreaseToDisplay(engine, crease),
                            direction = uiState.creaseDirection,
                            foldSideSelected = uiState.creaseFoldSideSelected,
                            state = effectiveState,
                            paperColor = Color(uiState.selectedPaperColor),
                            staticPolygon = creaseGeometry.staticPolygon.map(engine::canvasPointToDisplay),
                            movingPolygon = creaseGeometry.movingPolygon.map(engine::canvasPointToDisplay),
                            mirroredMovingPolygon = creaseGeometry.mirroredMovingPolygon.map(engine::canvasPointToDisplay),
                            displayBitmap = null
                        )
                    )
                }
            }
        }

        if (activePattern != null) {
            PatternEditOverlay(
                pattern = activePattern,
                engine = engine,
                modifier = Modifier.fillMaxSize(),
                onPatternChange = { onAction(CreateUiAction.UpdateActivePattern(it)) },
                onCanvasTransform = { centroid, pan, zoom ->
                    onAction(
                        CreateUiAction.TransformCanvas(
                            centroid = centroid,
                            pan = pan,
                            zoom = zoom
                        )
                    )
                },
                onConfirm = { onAction(CreateUiAction.ConfirmActivePattern) },
                onDelete = { onAction(CreateUiAction.DeleteActivePattern) }
            )
        }
    }
}

private fun mapCreaseToDisplay(engine: PaperCutEngine, crease: FoldCrease): FoldCrease {
    val displayCenter = engine.canvasPointToDisplay(crease.center)
    val axisEnd = engine.canvasPointToDisplay(
        Offset(
            x = crease.center.x + kotlin.math.cos(crease.angleRad) * crease.length / 2f,
            y = crease.center.y + kotlin.math.sin(crease.angleRad) * crease.length / 2f
        )
    )
    return crease.copy(
        center = displayCenter,
        length = distanceBetween(displayCenter, axisEnd) * 2f
    )
}

private fun rotationHandleDisplayPoint(
    crease: FoldCrease,
    radius: Float
): Offset {
    return Offset(
        x = crease.center.x + kotlin.math.cos(crease.angleRad) * radius,
        y = crease.center.y + kotlin.math.sin(crease.angleRad) * radius
    )
}

private fun displayDistanceToCanvas(
    engine: PaperCutEngine,
    centerDisplay: Offset,
    distancePx: Float
): Float {
    val canvasCenter = engine.displayPointToCanvas(centerDisplay)
    val canvasOffsetPoint = engine.displayPointToCanvas(centerDisplay + Offset(distancePx, 0f))
    return distanceBetween(canvasCenter, canvasOffsetPoint)
}

private fun pointInPolygon(point: Offset, polygon: List<Offset>): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var previous = polygon.last()
    for (current in polygon) {
        val intersects = (current.y > point.y) != (previous.y > point.y) &&
            point.x < (previous.x - current.x) * (point.y - current.y) /
            ((previous.y - current.y).takeIf { abs(it) > 0.001f } ?: 0.001f) + current.x
        if (intersects) inside = !inside
        previous = current
    }
    return inside
}

private enum class PatternHandleType {
    BODY,
    DELETE,
    CONFIRM,
    ROTATE_SCALE,
    LEFT_EDGE,
    RIGHT_EDGE,
    TOP_EDGE,
    BOTTOM_EDGE
}

private data class PatternOverlayLayout(
    val rect: Rect,
    val topLeft: Offset,
    val topRight: Offset,
    val bottomRight: Offset,
    val bottomLeft: Offset,
    val deleteCenter: Offset,
    val confirmCenter: Offset,
    val rotateScaleCenter: Offset,
    val leftCenter: Offset,
    val rightCenter: Offset,
    val topCenter: Offset,
    val bottomCenter: Offset
)

private data class PatternGestureSnapshot(
    val pattern: EditablePatternState,
    val startCenterCanvas: Offset,
    val startLocalPoint: Offset,
    val startDistance: Float,
    val startAngleDegrees: Float
)

@Composable
private fun PatternEditOverlay(
    pattern: EditablePatternState,
    engine: PaperCutEngine,
    modifier: Modifier = Modifier,
    onPatternChange: (EditablePatternState) -> Unit,
    onCanvasTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
    onConfirm: () -> Unit,
    onDelete: () -> Unit
) {
    val currentPattern by rememberUpdatedState(pattern)
    val previewPath = remember(pattern) {
        PatternCatalog.transformedPathFor(pattern)
    }
    val overlayLayout = remember(pattern) {
        patternOverlayLayout(pattern)
    }
    val overlayPaint = remember(pattern.previewColor) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pattern.previewColor
            style = Paint.Style.FILL
            alpha = 110
        }
    }

    Canvas(
        modifier = modifier.pointerInput(pattern.source.id) {
            awaitEachGesture {
                val patternState = currentPattern
                val down = awaitFirstDown(requireUnconsumed = false)
                var layout = patternOverlayLayout(patternState)
                var handle = detectPatternHandle(
                    screenPoint = down.position,
                    pattern = patternState,
                    layout = layout
                )
                var startCanvasPoint = down.position
                var snapshot = handle?.let {
                    PatternGestureSnapshot(
                        pattern = patternState,
                        startCenterCanvas = patternState.center,
                        startLocalPoint = toPatternLocal(startCanvasPoint, patternState),
                        startDistance = distanceBetween(patternState.center, startCanvasPoint),
                        startAngleDegrees = angleDegrees(patternState.center, startCanvasPoint)
                    )
                }

                var moved = false
                var transformedCanvas = false
                var previousPointerCount = 1

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()

                    if (change?.changedToUpIgnoreConsumed() == true) {
                        if (!moved && handle != null) {
                            when (handle) {
                                PatternHandleType.DELETE -> onDelete()
                                PatternHandleType.CONFIRM -> onConfirm()
                                else -> Unit
                            }
                        }
                        change.consume()
                        break
                    }

                    val activePointers = event.changes.filter { it.pressed }
                    if (activePointers.isEmpty()) {
                        break
                    }

                    if (activePointers.size > 1) {
                        val first = activePointers[0]
                        val second = activePointers[1]
                        val currentCentroid = Offset(
                            x = (first.position.x + second.position.x) / 2f,
                            y = (first.position.y + second.position.y) / 2f
                        )
                        val previousCentroid = Offset(
                            x = (first.previousPosition.x + second.previousPosition.x) / 2f,
                            y = (first.previousPosition.y + second.previousPosition.y) / 2f
                        )
                        val currentDistance = distanceBetween(first.position, second.position)
                        val previousDistance = distanceBetween(first.previousPosition, second.previousPosition)
                            .takeIf { it > 0.01f } ?: currentDistance
                        val zoom = (currentDistance / previousDistance).takeIf { it.isFinite() } ?: 1f
                        val pan = currentCentroid - previousCentroid

                        onCanvasTransform(
                            currentCentroid,
                            pan,
                            zoom
                        )
                        transformedCanvas = true
                        previousPointerCount = activePointers.size
                        activePointers.forEach { it.consume() }
                        continue
                    }

                    if (transformedCanvas) {
                        if (previousPointerCount > 1 && activePointers.size == 1) {
                            val resumedPointer = activePointers.first()
                            val resumedPattern = currentPattern
                            startCanvasPoint = resumedPointer.position
                            handle = if (isPointInPatternBody(startCanvasPoint, resumedPattern)) {
                                PatternHandleType.BODY
                            } else {
                                null
                            }
                            snapshot = handle?.let {
                                PatternGestureSnapshot(
                                    pattern = resumedPattern,
                                    startCenterCanvas = resumedPattern.center,
                                    startLocalPoint = toPatternLocal(startCanvasPoint, resumedPattern),
                                    startDistance = distanceBetween(resumedPattern.center, startCanvasPoint),
                                    startAngleDegrees = angleDegrees(resumedPattern.center, startCanvasPoint)
                                )
                            }
                            moved = false
                            transformedCanvas = false
                            previousPointerCount = 1
                            resumedPointer.consume()
                            continue
                        }
                        previousPointerCount = activePointers.size
                        activePointers.forEach { pointer ->
                            if (pointer.positionChanged()) {
                                pointer.consume()
                            }
                        }
                        continue
                    }
                    previousPointerCount = activePointers.size
                    change ?: break

                    if (!change.positionChanged()) {
                        continue
                    }

                    val gestureSnapshot = snapshot ?: break
                    if (handle == null) {
                        change.consume()
                        continue
                    }

                    val currentCanvas = change.position
                    val updatedPattern = when (handle) {
                        PatternHandleType.BODY -> {
                            gestureSnapshot.pattern.withCenter(
                                gestureSnapshot.startCenterCanvas + (currentCanvas - startCanvasPoint)
                            )
                        }

                        PatternHandleType.LEFT_EDGE,
                        PatternHandleType.RIGHT_EDGE -> {
                            val local = toPatternLocal(currentCanvas, gestureSnapshot.pattern)
                            gestureSnapshot.pattern.withSize(
                                width = max(abs(local.x) * 2f, PatternDefaults.MIN_PATTERN_SIZE),
                                height = gestureSnapshot.pattern.height
                            )
                        }

                        PatternHandleType.TOP_EDGE,
                        PatternHandleType.BOTTOM_EDGE -> {
                            val local = toPatternLocal(currentCanvas, gestureSnapshot.pattern)
                            gestureSnapshot.pattern.withSize(
                                width = gestureSnapshot.pattern.width,
                                height = max(abs(local.y) * 2f, PatternDefaults.MIN_PATTERN_SIZE)
                            )
                        }

                        PatternHandleType.ROTATE_SCALE -> {
                            val currentDistance = distanceBetween(gestureSnapshot.startCenterCanvas, currentCanvas)
                            val currentAngle = angleDegrees(gestureSnapshot.startCenterCanvas, currentCanvas)
                            val scaleFactor = max(currentDistance / gestureSnapshot.startDistance, 0.1f)
                            gestureSnapshot.pattern
                                .scaleUniform(scaleFactor)
                                .copy(
                                    rotationDegrees = gestureSnapshot.pattern.rotationDegrees +
                                        (currentAngle - gestureSnapshot.startAngleDegrees)
                                )
                        }

                        PatternHandleType.DELETE,
                        PatternHandleType.CONFIRM -> gestureSnapshot.pattern
                    }.fitsWithin()

                    moved = moved || distanceBetween(change.position, down.position) > 6f
                    onPatternChange(updatedPattern)
                    change.consume()
                }
            }
        }
    ) {
        previewPath?.let { path ->
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawPath(path, overlayPaint)
            }
        }

        val layout = overlayLayout
        val strokeWidth = 2.dp.toPx()
        drawLine(Color.White.copy(alpha = 0.95f), layout.topLeft, layout.topRight, strokeWidth)
        drawLine(Color.White.copy(alpha = 0.95f), layout.topRight, layout.bottomRight, strokeWidth)
        drawLine(Color.White.copy(alpha = 0.95f), layout.bottomRight, layout.bottomLeft, strokeWidth)
        drawLine(Color.White.copy(alpha = 0.95f), layout.bottomLeft, layout.topLeft, strokeWidth)

        drawHandle(layout.leftCenter, Color.White, 10.dp.toPx())
        drawHandle(layout.rightCenter, Color.White, 10.dp.toPx())
        drawHandle(layout.topCenter, Color.White, 10.dp.toPx())
        drawHandle(layout.bottomCenter, Color.White, 10.dp.toPx())
        drawHandle(layout.rotateScaleCenter, Color(0xFFFFE082), 12.dp.toPx())
        drawHandle(layout.deleteCenter, Color(0xFFFF8A80), 14.dp.toPx())
        drawHandle(layout.confirmCenter, Color(0xFF8BC34A), 14.dp.toPx())

        drawLine(
            color = Color.White.copy(alpha = 0.9f),
            start = Offset(layout.deleteCenter.x - 8.dp.toPx(), layout.deleteCenter.y - 8.dp.toPx()),
            end = Offset(layout.deleteCenter.x + 8.dp.toPx(), layout.deleteCenter.y + 8.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = Color.White.copy(alpha = 0.9f),
            start = Offset(layout.deleteCenter.x + 8.dp.toPx(), layout.deleteCenter.y - 8.dp.toPx()),
            end = Offset(layout.deleteCenter.x - 8.dp.toPx(), layout.deleteCenter.y + 8.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = Color.White.copy(alpha = 0.95f),
            start = Offset(layout.confirmCenter.x - 6.dp.toPx(), layout.confirmCenter.y),
            end = Offset(layout.confirmCenter.x - 1.dp.toPx(), layout.confirmCenter.y + 6.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = Color.White.copy(alpha = 0.95f),
            start = Offset(layout.confirmCenter.x - 1.dp.toPx(), layout.confirmCenter.y + 6.dp.toPx()),
            end = Offset(layout.confirmCenter.x + 8.dp.toPx(), layout.confirmCenter.y - 6.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHandle(
    center: Offset,
    color: Color,
    radius: Float
) {
    drawCircle(
        color = color,
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color(0xFF3A352E),
        radius = radius,
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )
}

private fun patternOverlayLayout(
    pattern: EditablePatternState
): PatternOverlayLayout {
    val halfWidth = pattern.width / 2f
    val halfHeight = pattern.height / 2f
    val topLeft = rotateLocalPoint(pattern, Offset(-halfWidth, -halfHeight))
    val topRight = rotateLocalPoint(pattern, Offset(halfWidth, -halfHeight))
    val bottomRight = rotateLocalPoint(pattern, Offset(halfWidth, halfHeight))
    val bottomLeft = rotateLocalPoint(pattern, Offset(-halfWidth, halfHeight))
    val leftCenter = midpoint(topLeft, bottomLeft)
    val rightCenter = midpoint(topRight, bottomRight)
    val topCenter = midpoint(topLeft, topRight)
    val bottomCenter = midpoint(bottomLeft, bottomRight)

    val minX = minOf(topLeft.x, topRight.x, bottomRight.x, bottomLeft.x)
    val maxX = maxOf(topLeft.x, topRight.x, bottomRight.x, bottomLeft.x)
    val minY = minOf(topLeft.y, topRight.y, bottomRight.y, bottomLeft.y)
    val maxY = maxOf(topLeft.y, topRight.y, bottomRight.y, bottomLeft.y)

    return PatternOverlayLayout(
        rect = Rect(
            left = minX,
            top = minY,
            right = maxX,
            bottom = maxY
        ),
        topLeft = topLeft,
        topRight = topRight,
        bottomRight = bottomRight,
        bottomLeft = bottomLeft,
        deleteCenter = topLeft,
        confirmCenter = topRight,
        rotateScaleCenter = bottomRight,
        leftCenter = leftCenter,
        rightCenter = rightCenter,
        topCenter = topCenter,
        bottomCenter = bottomCenter
    )
}

private fun detectPatternHandle(
    screenPoint: Offset,
    pattern: EditablePatternState,
    layout: PatternOverlayLayout
): PatternHandleType? {
    val hitRadius = 24f
    return when {
        distanceBetween(screenPoint, layout.deleteCenter) <= hitRadius -> PatternHandleType.DELETE
        distanceBetween(screenPoint, layout.confirmCenter) <= hitRadius -> PatternHandleType.CONFIRM
        distanceBetween(screenPoint, layout.rotateScaleCenter) <= hitRadius -> PatternHandleType.ROTATE_SCALE
        distanceBetween(screenPoint, layout.leftCenter) <= hitRadius -> PatternHandleType.LEFT_EDGE
        distanceBetween(screenPoint, layout.rightCenter) <= hitRadius -> PatternHandleType.RIGHT_EDGE
        distanceBetween(screenPoint, layout.topCenter) <= hitRadius -> PatternHandleType.TOP_EDGE
        distanceBetween(screenPoint, layout.bottomCenter) <= hitRadius -> PatternHandleType.BOTTOM_EDGE
        isPointInPatternBody(screenPoint, pattern) -> PatternHandleType.BODY
        else -> null
    }
}

private fun rotateLocalPoint(pattern: EditablePatternState, local: Offset): Offset {
    val radians = Math.toRadians(pattern.rotationDegrees.toDouble())
    val rotatedX = local.x * kotlin.math.cos(radians) - local.y * kotlin.math.sin(radians)
    val rotatedY = local.x * kotlin.math.sin(radians) + local.y * kotlin.math.cos(radians)
    return Offset(
        x = pattern.center.x + rotatedX.toFloat(),
        y = pattern.center.y + rotatedY.toFloat()
    )
}

private fun toPatternLocal(point: Offset, pattern: EditablePatternState): Offset {
    val dx = point.x - pattern.center.x
    val dy = point.y - pattern.center.y
    val radians = Math.toRadians((-pattern.rotationDegrees).toDouble())
    val localX = dx * kotlin.math.cos(radians) - dy * kotlin.math.sin(radians)
    val localY = dx * kotlin.math.sin(radians) + dy * kotlin.math.cos(radians)
    return Offset(localX.toFloat(), localY.toFloat())
}

private fun isPointInPatternBody(point: Offset, pattern: EditablePatternState): Boolean {
    val local = toPatternLocal(point, pattern)
    return abs(local.x) <= pattern.width / 2f && abs(local.y) <= pattern.height / 2f
}

private fun midpoint(a: Offset, b: Offset): Offset {
    return Offset(
        x = (a.x + b.x) / 2f,
        y = (a.y + b.y) / 2f
    )
}

private fun distanceBetween(a: Offset, b: Offset): Float {
    return hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble()).toFloat()
}

private fun angleDegrees(center: Offset, point: Offset): Float {
    return (atan2(point.y - center.y, point.x - center.x) * 180f / PI).toFloat()
}
