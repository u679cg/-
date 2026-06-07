package com.example.kpappercutting.ui.features.creation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.kpappercutting.R
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.noRippleClickable
import com.example.kpappercutting.ui.features.creation.component.FoldTechniqueBottomSheet
import com.example.kpappercutting.ui.features.creation.component.PaperCanvas
import com.example.kpappercutting.ui.features.creation.component.PatternBottomSheet
import com.example.kpappercutting.ui.features.creation.engine.PaperCutEngine
import com.example.kpappercutting.ui.theme.BackgroundCream
import com.example.kpappercutting.ui.theme.PaperRed

@Composable
fun CreateScreen(
    uiState: CreateUiState,
    engine: PaperCutEngine,
    onAction: (CreateUiAction) -> Unit,
    isPatternSheetVisible: Boolean,
    onPatternSheetVisibilityChange: (Boolean) -> Unit,
    onOpenAddPattern: () -> Unit,
    onOpenAiGenerate: () -> Unit,
    onDeleteCustomPattern: (CustomPattern) -> Unit = {},
    onMenuAction: (CreationMenuAction) -> Unit = {},
    onBack: () -> Unit = {}
) {
    var isColorPaletteVisible by rememberSaveable { mutableStateOf(false) }
    var isEraserSliderVisible by rememberSaveable { mutableStateOf(false) }
    var isFoldSheetVisible by rememberSaveable { mutableStateOf(false) }
    var isClearConfirmDialogVisible by rememberSaveable { mutableStateOf(false) }
    var pendingDeletePattern by remember { mutableStateOf<CustomPattern?>(null) }
    var colorAnchorBounds by remember { mutableStateOf<Rect?>(null) }
    var eraserAnchorBounds by remember { mutableStateOf<Rect?>(null) }

    val dismissFloatingPanels = {
        isColorPaletteVisible = false
        isEraserSliderVisible = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDF8F2))
            .padding(top = 12.dp, bottom = 0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.zIndex(10f)) {
                CreateHeader(
                    selectedMode = uiState.creationMode,
                    onModeSelected = { onAction(CreateUiAction.SelectCreationMode(it)) },
                    onBack = onBack,
                    onSaveImageClick = { onMenuAction(CreationMenuAction.EXPORT_TO_GALLERY) },
                    onSaveDraftClick = { onMenuAction(CreationMenuAction.SAVE_DRAFT) },
                    onShareImageClick = { onMenuAction(CreationMenuAction.PUBLISH_TO_COMMUNITY) }
                )
            }
            Box(modifier = Modifier.zIndex(10f)) {
                TopToolbar(
                    activeTool = uiState.selectedTool,
                    canUndo = uiState.canUndo,
                    canRedo = uiState.canRedo,
                    onUndo = { onAction(CreateUiAction.Undo) },
                    onRedo = { onAction(CreateUiAction.Redo) },
                    onSelectTool = {
                        dismissFloatingPanels()
                        isFoldSheetVisible = false
                        onPatternSheetVisibilityChange(false)
                        onAction(CreateUiAction.SelectTool(it))
                    },
                    onEraserToolClick = {
                        onPatternSheetVisibilityChange(false)
                        if (uiState.selectedTool == EditTool.ERASER) {
                            isColorPaletteVisible = false
                            isEraserSliderVisible = !isEraserSliderVisible
                        } else {
                            isColorPaletteVisible = false
                            isEraserSliderVisible = false
                            onAction(CreateUiAction.SelectTool(EditTool.ERASER))
                        }
                    },
                    isColorControlSelected = isColorPaletteVisible,
                    onColorControlClick = {
                        onPatternSheetVisibilityChange(false)
                        isEraserSliderVisible = false
                        isColorPaletteVisible = !isColorPaletteVisible
                    },
                    isPatternControlSelected = isPatternSheetVisible || uiState.activePattern != null,
                    onPatternClick = {
                        dismissFloatingPanels()
                        if (uiState.creationMode == CreationMode.TRADITIONAL) {
                            isFoldSheetVisible = false
                        }
                        onPatternSheetVisibilityChange(!isPatternSheetVisible)
                    },
                    onAiClick = {
                        dismissFloatingPanels()
                        isFoldSheetVisible = false
                        onPatternSheetVisibilityChange(false)
                        onOpenAiGenerate()
                    },
                    onEraserAnchorPositioned = { eraserAnchorBounds = it },
                    onColorAnchorPositioned = { colorAnchorBounds = it }
                )
            }

            Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .zIndex(0f)
                        .pointerInput(isColorPaletteVisible, isEraserSliderVisible) {
                        if (isColorPaletteVisible || isEraserSliderVisible) {
                            detectTapGestures(onTap = { dismissFloatingPanels() })
                        }
                    }
            ) {
                PaperCanvas(
                    uiState = uiState,
                    engine = engine,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                        .padding(bottom = 112.dp),
                    onAction = onAction
                )

                androidx.compose.animation.AnimatedVisibility(
                    modifier = Modifier
                        .zIndex(4f)
                        .align(Alignment.TopStart)
                        .padding(top = 14.dp)
                        .then(
                            panelPlacementModifier(
                                anchorBounds = eraserAnchorBounds,
                                panelWidth = 200.dp,
                                placeOnStartSide = true
                            )
                        ),
                    visible = uiState.selectedTool == EditTool.ERASER && isEraserSliderVisible,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 6 }) + scaleIn(initialScale = 0.97f),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 8 }) + scaleOut(targetScale = 0.97f)
                ) {
                    EraserSizeCircleCard(
                        selectedSize = uiState.selectedEraserSize,
                        onSelectSize = { onAction(CreateUiAction.SelectEraserSize(it)) },
                        onClearSketch = {
                            onAction(CreateUiAction.ClearCanvas(clearSketchOnly = true))
                        }
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    modifier = Modifier
                        .zIndex(4f)
                        .align(Alignment.TopStart)
                        .padding(top = 14.dp)
                        .then(
                            panelPlacementModifier(
                                anchorBounds = colorAnchorBounds,
                                panelWidth = 242.dp,
                                placeOnStartSide = false
                            )
                        ),
                    visible = isColorPaletteVisible,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 6 }) + scaleIn(initialScale = 0.97f),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 8 }) + scaleOut(targetScale = 0.97f)
                ) {
                    ColorPaperStrip(
                        selectedColor = uiState.selectedPaperColor,
                        onSelectColor = { color ->
                            onAction(CreateUiAction.SelectPaperColor(color))
                        }
                    )
                }

                BottomActionBar(
                    creationMode = uiState.creationMode,
                    isCreaseFeatureAvailable = uiState.isCreaseFeatureAvailable,
                    isCreaseModeActive = uiState.crease != null &&
                        uiState.foldInteractionState != FoldInteractionState.Idle &&
                        uiState.foldInteractionState != FoldInteractionState.Folded,
                    traditionalFoldUiState = uiState.traditionalFoldUiState,
                    canToggleFold = when (uiState.creationMode) {
                        CreationMode.TRADITIONAL ->
                            uiState.foldMode != FoldMode.NONE || uiState.foldInteractionState == FoldInteractionState.Folded

                        CreationMode.FREE ->
                            uiState.canApplyNextCreaseFoldStep || uiState.canExpandCreaseFoldStep
                    },
                    canApplyNextCreaseFoldStep = uiState.canApplyNextCreaseFoldStep,
                    canExpandCreaseFoldStep = uiState.canExpandCreaseFoldStep,
                    isFolded = uiState.isFolded,
                    onClear = { isClearConfirmDialogVisible = true },
                    onOpenFoldSheet = { isFoldSheetVisible = true },
                    onToggleTraditionalCanvasMode = {
                        onAction(CreateUiAction.ToggleTraditionalCanvasMode)
                    },
                    onCrease = { onAction(CreateUiAction.ToggleCreaseMode) },
                    onFold = { onAction(CreateUiAction.ApplyNextCreaseFoldStep) },
                    onExpand = {
                        if (uiState.foldInteractionState == FoldInteractionState.Folded) {
                            onAction(CreateUiAction.ExpandCreaseFold)
                        } else if (uiState.creationMode == CreationMode.TRADITIONAL) {
                            onAction(CreateUiAction.ToggleFold)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(5f)
                )
            }
        }

        if (uiState.creationMode == CreationMode.TRADITIONAL &&
            isFoldSheetVisible &&
            uiState.traditionalFoldUiState != null
        ) {
            FoldTechniqueBottomSheet(
                currentTechnique = uiState.traditionalFoldUiState.selectedFoldTechnique,
                continuousFoldLayerCount = uiState.traditionalFoldUiState.continuousFoldLayerCount,
                onTechniqueSelected = { technique ->
                    onAction(CreateUiAction.SelectTraditionalFoldTechnique(technique))
                    if (technique != FoldTechniqueOption.CONTINUOUS) {
                        isFoldSheetVisible = false
                    }
                },
                onContinuousLayerCountChange = { layerCount ->
                    onAction(CreateUiAction.SetTraditionalContinuousFoldLayerCount(layerCount))
                },
                onDismissRequest = { isFoldSheetVisible = false }
            )
        }

        if (isPatternSheetVisible) {
            PatternBottomSheet(
                builtinPatterns = uiState.builtinPatterns,
                customPatterns = uiState.customPatterns,
                onAddPatternClick = {
                    onOpenAddPattern()
                },
                onPatternSelected = { pattern ->
                    onAction(CreateUiAction.StartPatternPlacement(pattern))
                    onPatternSheetVisibilityChange(false)
                },
                onCustomPatternLongPress = { pattern ->
                    pendingDeletePattern = pattern
                },
                onDismissRequest = { onPatternSheetVisibilityChange(false) }
            )
        }

        pendingDeletePattern?.let { pattern ->
            DeletePatternConfirmDialog(
                patternName = pattern.displayName,
                onDismiss = { pendingDeletePattern = null },
                onConfirm = {
                    pendingDeletePattern = null
                    onDeleteCustomPattern(pattern)
                }
            )
        }

        if (isClearConfirmDialogVisible) {
            ClearCanvasConfirmDialog(
                onDismiss = { isClearConfirmDialogVisible = false },
                onConfirm = { clearSketchOnly ->
                    isClearConfirmDialogVisible = false
                    onAction(CreateUiAction.ClearCanvas(clearSketchOnly = clearSketchOnly))
                }
            )
        }
    }
}

@Composable
private fun DeletePatternConfirmDialog(
    patternName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundCream,
        title = { Text("删除图案？") },
        text = { Text("确定删除“$patternName”吗？删除后将从当前账号的形状镂刻面板中移除。") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PaperRed,
                    contentColor = Color.White
                )
            ) {
                Text("删除")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, PaperRed),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = PaperRed
                )
            ) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun ClearCanvasConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: (clearSketchOnly: Boolean) -> Unit
) {
    var clearSketchOnly by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundCream,
        title = { Text("是否清空画布？") },
        text = {
            Column {
                Text("不勾选将清空画布；勾选后仅清空草图层。")
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { clearSketchOnly = !clearSketchOnly }
                        .padding(end = 8.dp)
                ) {
                    Checkbox(
                        checked = clearSketchOnly,
                        onCheckedChange = { clearSketchOnly = it }
                    )
                    Text("只清空草图层")
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = PaperRed
                    )
                ) {
                    Text("否")
                }
                Button(
                    onClick = { onConfirm(clearSketchOnly) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaperRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("是")
                }
            }
        },
        dismissButton = {}
    )
}

@Composable
private fun CreateHeader(
    selectedMode: CreationMode,
    onModeSelected: (CreationMode) -> Unit,
    onBack: () -> Unit,
    onSaveImageClick: () -> Unit,
    onSaveDraftClick: () -> Unit,
    onShareImageClick: () -> Unit
) {
    var isMenuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        SimpleIconButton(
            modifier = Modifier.align(Alignment.CenterStart),
            onClick = onBack
        ) {
            Image(
                painter = painterResource(R.drawable.ic_back_create),
                contentDescription = "Home",
                modifier = Modifier.size(22.dp)
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(170.dp)
                .height(36.dp),
            shape = RoundedCornerShape(0.dp),
            color = Color.Transparent
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModeTab(
                    text = CreationMode.TRADITIONAL.label,
                    selected = selectedMode == CreationMode.TRADITIONAL,
                    modifier = Modifier.weight(1f),
                    onClick = { onModeSelected(CreationMode.TRADITIONAL) }
                )
                ModeTab(
                    text = CreationMode.FREE.label,
                    selected = selectedMode == CreationMode.FREE,
                    modifier = Modifier.weight(1f),
                    onClick = { onModeSelected(CreationMode.FREE) }
                )
            }
        }

        Box(
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            SimpleIconButton(onClick = { isMenuExpanded = true }) {
                Image(
                    painter = painterResource(R.drawable.ic_share),
                    contentDescription = "Menu",
                    modifier = Modifier.size(22.dp)
                )
            }
            DropdownMenu(
                expanded = isMenuExpanded,
                containerColor = Color.White,
                onDismissRequest = { isMenuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("保存图片") },
                    onClick = {
                        isMenuExpanded = false
                        onSaveImageClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("保存草稿") },
                    onClick = {
                        isMenuExpanded = false
                        onSaveDraftClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("分享剪纸") },
                    onClick = {
                        isMenuExpanded = false
                        onShareImageClick()
                    }
                )
            }
        }
    }
}

@Composable
private fun ModeTab(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp,8.dp,0.dp,0.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .noRippleClickable(onClick = onClick)
            .ambientShadow(
                if (selected) 0.2.dp else 0.dp,
                RoundedCornerShape(8.dp,8.dp,0.dp,0.dp),
                clip = false),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color(0xFF1F1F1F) else Color(0xFF4E4E4E),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SimpleIconButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .noRippleClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun BottomActionBar(
    creationMode: CreationMode,
    isCreaseFeatureAvailable: Boolean,
    isCreaseModeActive: Boolean,
    traditionalFoldUiState: TraditionalFoldUiState?,
    canToggleFold: Boolean,
    canApplyNextCreaseFoldStep: Boolean,
    canExpandCreaseFoldStep: Boolean,
    isFolded: Boolean,
    onClear: () -> Unit,
    onOpenFoldSheet: () -> Unit,
    onToggleTraditionalCanvasMode: () -> Unit,
    onCrease: () -> Unit,
    onFold: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val compactLayout = remember(configuration.screenWidthDp) {
        configuration.screenWidthDp.dp - 32.dp < 360.dp
    }
    val sideButtonSize = if (compactLayout) 52.dp else 56.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleActionButton(
                text = "清空",
                enabled = true,
                size = sideButtonSize,
                onClick = onClear
            )
            Spacer(modifier = Modifier.width(12.dp))
            if (creationMode == CreationMode.TRADITIONAL && traditionalFoldUiState != null) {
                FoldTechniqueEntryButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (compactLayout) 56.dp else 60.dp),
                    selectedFoldTechnique = traditionalFoldUiState.selectedFoldTechnique,
                    selectedCanvasMode = traditionalFoldUiState.selectedCanvasMode,
                    supportsSpecialCanvasMode = traditionalFoldUiState.supportsSpecialCanvasMode,
                    continuousFoldLayerCount = traditionalFoldUiState.continuousFoldLayerCount,
                    onClick = onOpenFoldSheet,
                    onToggleCanvasMode = onToggleTraditionalCanvasMode
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.width(12.dp))
            if (creationMode == CreationMode.FREE) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleActionButton(
                        text = "折痕",
                        enabled = true,
                        size = sideButtonSize,
                        selected = isCreaseModeActive,
                        onClick = onCrease
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    CircleActionButton(
                        text = "折叠",
                        enabled = canApplyNextCreaseFoldStep,
                        size = sideButtonSize,
                        onClick = onFold
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    CircleActionButton(
                        text = "展开",
                        enabled = canExpandCreaseFoldStep,
                        size = sideButtonSize,
                        onClick = onExpand
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircleActionButton(
                        text = if (isFolded) "展开" else "折叠",
                        enabled = canToggleFold,
                        size = sideButtonSize,
                        onClick = onExpand
                    )
                }
            }
        }
    }
}

@Composable
private fun FoldTechniqueEntryButton(
    selectedFoldTechnique: FoldTechniqueOption,
    selectedCanvasMode: CanvasMode,
    supportsSpecialCanvasMode: Boolean,
    continuousFoldLayerCount: Int,
    onClick: () -> Unit,
    onToggleCanvasMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subtitle = if (selectedFoldTechnique == FoldTechniqueOption.CONTINUOUS) {
        "${selectedFoldTechnique.label} ${continuousFoldLayerCount}层"
    } else {
        selectedFoldTechnique.label
    }

    Surface(
        modifier = modifier
            .ambientShadow(4.dp, RoundedCornerShape(24.dp), clip = false)
            .noRippleClickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment =  Alignment.CenterVertically
        ) {
            Text(
                text = "当前折法：",
                color = Color(0xFF45403B),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = PaperRed,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (supportsSpecialCanvasMode) {
                Spacer(modifier = Modifier.width(10.dp))
                CanvasModeToggle(
                    selectedMode = selectedCanvasMode,
                    foldType = selectedFoldTechnique.foldType,
                    onToggle = onToggleCanvasMode
                )
            }
        }
    }
}

@Composable
private fun CanvasModeToggle(
    selectedMode: CanvasMode,
    foldType: FoldType,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(999.dp))
            .noRippleClickable(onClick = onToggle),
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFFF6EFE6)
    ) {
        Row(
            modifier = Modifier.padding(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CanvasModeChip(
                text = getCanvasModeLabel(foldType, CanvasMode.SECTOR),
                selected = selectedMode == CanvasMode.SECTOR
            )
        }
    }
}

@Composable
private fun CanvasModeChip(
    text: String,
    selected: Boolean
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) PaperRed else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else Color(0xFF7B6F64),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun CircleActionButton(
    text: String,
    enabled: Boolean,
    size: Dp = 56.dp,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(size)
            .ambientShadow(4.dp, CircleShape, clip = false)
            .noRippleClickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = when {
            !enabled -> Color(0xFFF1ECE6)
            selected -> PaperRed
            else -> Color.White
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                color = when {
                    !enabled -> Color(0xFFBBB1A7)
                    selected -> Color.White
                    else -> Color(0xFF6C6C6C)
                },
                fontSize = if (size < 56.dp) 12.sp else 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TopToolbar(
    activeTool: EditTool,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSelectTool: (EditTool) -> Unit,
    onEraserToolClick: () -> Unit,
    isPatternControlSelected: Boolean,
    onPatternClick: () -> Unit,
    onAiClick: () -> Unit,
    isColorControlSelected: Boolean,
    onColorControlClick: () -> Unit,
    onEraserAnchorPositioned: (Rect) -> Unit,
    onColorAnchorPositioned: (Rect) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .padding(horizontal = 2.dp)
            .ambientShadow(
                elevation = 1.dp,
                shape = RoundedCornerShape(8.dp),
                clip = false   // 
            ),
        shape = RoundedCornerShape(8.dp),
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolbarIcon(
                drawableRes = R.drawable.ic_undo,
                enabled = canUndo,
                selected = false,
                onClick = onUndo
            )
            Spacer(modifier = Modifier.weight(0.5f))
            ToolbarIcon(
                drawableRes = R.drawable.ic_redo,
                enabled = canRedo,
                selected = false,
                onClick = onRedo
            )
            Spacer(modifier = Modifier.weight(1f))
            ToolbarIcon(
                drawableRes = R.drawable.ic_scissors,
                enabled = true,
                selected = activeTool == EditTool.SCISSORS,
                onClick = { onSelectTool(EditTool.SCISSORS) }
            )
            Spacer(modifier = Modifier.weight(1f))
            ToolbarIcon(
                drawableRes = R.drawable.ic_pencil,
                enabled = true,
                selected = activeTool == EditTool.PENCIL,
                onClick = { onSelectTool(EditTool.PENCIL) }
            )
            Spacer(modifier = Modifier.weight(1f))
            ToolbarIcon(
                drawableRes = R.drawable.ic_eraser,
                enabled = true,
                selected = activeTool == EditTool.ERASER,
                onClick = onEraserToolClick,
                onPositioned = onEraserAnchorPositioned
            )
            Spacer(modifier = Modifier.weight(1f))
            ToolbarIcon(
                drawableRes = R.drawable.ic_pattern,
                enabled = true,
                selected = isPatternControlSelected,
                onClick = onPatternClick
            )
            Spacer(modifier = Modifier.weight(1f))
            ToolbarIcon(
                drawableRes = R.drawable.ic_ai,
                enabled = true,
                selected = false,
                onClick = onAiClick
            )
            Spacer(modifier = Modifier.weight(1f))
            ToolbarIcon(
                drawableRes = R.drawable.ic_color_control,
                enabled = true,
                selected = isColorControlSelected,
                onClick = onColorControlClick,
                onPositioned = onColorAnchorPositioned
            )
        }
    }
}

@Composable
private fun ColorPaperStrip(
    selectedColor: Int,
    onSelectColor: (Int) -> Unit
) {
    val paperColors = listOf(
        0xFFB02621.toInt(),
        0xFFC74B2A.toInt(),
        0xFFD8892B.toInt(),
        0xFF3F8C54.toInt(),
        0xFF4A6FA8.toInt(),
        0xFF6E4AA8.toInt(),
        0xFF2E2E2E.toInt()
    )

    val panelShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = Modifier.ambientShadow(
            elevation = 14.dp,
            shape = panelShape
        ),
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.96f)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            paperColors.forEachIndexed { index, colorInt ->
                ColorPaperChip(
                    color = Color(colorInt),
                    selected = selectedColor == colorInt,
                    onClick = { onSelectColor(colorInt) }
                )
                if (index != paperColors.lastIndex) {
                    Spacer(modifier = Modifier.width(10.dp))
                }
            }
        }
    }
}

@Composable
private fun EraserSizeCircleCard(
    selectedSize: EraserSize,
    onSelectSize: (EraserSize) -> Unit,
    onClearSketch: () -> Unit
) {
    val panelShape = RoundedCornerShape(28.dp)
    val density = LocalDensity.current
    val maxCircleSize = with(density) {
        EraserSize.entries.maxOf { it.strokeWidth * 2f }.toDp()
    }
    val itemSize = maxCircleSize.coerceAtMost(36.dp)

    Surface(
        modifier = Modifier
            .width(200.dp)
            .ambientShadow(
                elevation = 16.dp,
                shape = panelShape
            ),
        shape = panelShape,
        color = Color.White
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EraserSize.entries.forEach { size ->
                    EraserSizeCircleOption(
                        size = size,
                        itemSize = itemSize,
                        selected = size == selectedSize,
                        onClick = { onSelectSize(size) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFEDEDED))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .noRippleClickable(onClick = onClearSketch),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = Color(0xFF3A3A3A),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "清空涂鸦",
                        color = Color(0xFF222222),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun EraserSizeCircleOption(
    size: EraserSize,
    itemSize: Dp,
    selected: Boolean,
    onClick: () -> Unit
) {
    val density = LocalDensity.current
    val circleSize = with(density) { (size.strokeWidth * 2f).toDp() }.coerceAtMost(itemSize)
    val eraserYellow = Color(PatternDefaults.PREVIEW_COLOR)

    Box(
        modifier = Modifier
            .size(itemSize)
            .clip(CircleShape)
            .noRippleClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(circleSize)
                .ambientShadow(
                    elevation = if (selected) 5.dp else 2.dp,
                    shape = CircleShape,
                    clip = false
                )
                .clip(CircleShape)
                .background(eraserYellow.copy(alpha = if (selected) 1f else 0.32f))
        )
    }
}

@Composable
private fun ColorPaperChip(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val lift by animateDpAsState(
        targetValue = if (selected) (-10).dp else 0.dp,
        animationSpec = spring(stiffness = 420f),
        label = "paper_chip_lift"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(stiffness = 380f),
        label = "paper_chip_scale"
    )

    Box(
        modifier = Modifier
            .width(54.dp)
            .height(72.dp)
            .graphicsLayer {
                translationY = lift.toPx()
                scaleX = scale
                scaleY = scale
            }
            .ambientShadow(
                elevation = if (selected) 8.dp else 4.dp,
                shape = RoundedCornerShape(10.dp),
                clip = false
            )
            .clip(RoundedCornerShape(10.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        color.copy(alpha = 0.98f),
                        color.copy(alpha = 0.94f)
                    )
                )
            )
            .drawWithCache {
                onDrawWithContent {
                    drawContent()
                    val xStep = size.width / 5f
                    val yStep = size.height / 7f
                    for (x in 0..5) {
                        for (y in 0..7) {
                            val offsetX = x * xStep + ((y % 2) * xStep * 0.22f)
                            val offsetY = y * yStep
                            val alpha = if ((x + y) % 3 == 0) 0.06f else 0.035f
                            drawCircle(
                                color = Color.White.copy(alpha = alpha),
                                radius = 1.1.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(offsetX, offsetY)
                            )
                        }
                    }
                    drawRect(Color.Black.copy(alpha = 0.04f))
                }
            }
            .noRippleClickable(onClick = onClick)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .width(22.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.72f))
            )
        }
    }
}

@Composable
private fun ToolbarIcon(
    drawableRes: Int,
    enabled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onPositioned: ((Rect) -> Unit)? = null
) {
    val tint = when {
        selected -> PaperRed
        enabled -> Color(0xFF7D7D7D)
        else -> Color(0xFFD2D2D2)
    }

    Box(
        modifier = Modifier
            .size(26.dp)
            .then(
                if (onPositioned != null) {
                    Modifier.onGloballyPositioned { coordinates ->
                        onPositioned(coordinates.boundsInRoot())
                    }
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(if (selected) Color(0xFFFCF0E1) else Color.Transparent)
//            .border(
//                width = if (selected) 1.dp else 0.dp,
//                color = if (selected) Color(0xFFE5CBB0) else Color.Transparent,
//                shape = CircleShape
//            )
            .noRippleClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(drawableRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun panelPlacementModifier(
    anchorBounds: Rect?,
    panelWidth: Dp,
    placeOnStartSide: Boolean
): Modifier {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidth = configuration.screenWidthDp.dp
    val anchorCenterX = anchorBounds?.center?.x
    val fallbackOffset = if (placeOnStartSide) 12.dp else screenWidth - panelWidth - 12.dp
    val mirroredOffset = remember(anchorCenterX, screenWidth, panelWidth, placeOnStartSide, density) {
        if (anchorCenterX == null) {
            fallbackOffset
        } else {
            val centerDp = with(density) { anchorCenterX.toDp() }
            val centeredOffset = if (placeOnStartSide) {
                centerDp - panelWidth / 2
            } else {
                screenWidth - centerDp - panelWidth / 2
            }
            centeredOffset.coerceIn(12.dp, screenWidth - panelWidth - 12.dp)
        }
    }
    return Modifier.padding(start = mirroredOffset)
}

@Preview(showBackground = true, device = "spec:width=1080px,height=2340px,dpi=440")
@Composable
fun CreateScreenPreview() {
    MaterialTheme {
        CreateScreen(
            uiState = CreateUiState(
                creationMode = CreationMode.TRADITIONAL,
                selectedShape = CreationMode.TRADITIONAL.defaultShape,
                selectedTool = EditTool.SCISSORS,
                canUndo = true
            ),
            engine = PaperCutEngine(),
            onAction = {},
            isPatternSheetVisible = false,
            onPatternSheetVisibilityChange = {},
            onOpenAddPattern = {},
            onOpenAiGenerate = {},
            onMenuAction = {}
        )
    }
}
