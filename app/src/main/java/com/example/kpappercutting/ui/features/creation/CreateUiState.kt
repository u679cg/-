// 该文件用于定义创作页的 UI 状态，统一描述纸张、工具、折叠和渲染版本等可视状态。
package com.example.kpappercutting.ui.features.creation

import com.example.kpappercutting.data.model.PaperShape

data class CreateUiState(
    val creationMode: CreationMode = CreationMode.TRADITIONAL,
    val selectedShape: PaperShape = PaperShape.CIRCLE,
    val selectedTool: EditTool = EditTool.SCISSORS,
    val selectedEraserSize: EraserSize = EraserSize.MEDIUM,
    val selectedPaperColor: Int = CreationPaperDefaults.DEFAULT_PAPER_COLOR,
    val foldMode: FoldMode = FoldMode.SIX_PART,
    val selectedFoldTechnique: FoldTechniqueOption = FoldTechniqueOption.SIX_PART,
    val selectedCanvasMode: CanvasMode = CanvasMode.SECTOR,
    val currentFoldCanvasSpec: FoldCanvasSpec = FoldCanvasRegistry.getCanvasSpec(
        FoldTechniqueOption.SIX_PART,
        CanvasMode.SECTOR
    ),
    val supportsSpecialCanvasMode: Boolean = false,
    val continuousFoldLayerCount: Int = 4,
    val builtinPatterns: List<BuiltinPattern> = PatternCatalog.builtinPatterns,
    val customPatterns: List<CustomPattern> = emptyList(),
    val activePattern: EditablePatternState? = null,
    val availableFoldModes: List<FoldMode> = FoldCatalog.selectableModes,
    val isFolded: Boolean = false,
    val crease: FoldCrease? = null,
    val creaseDirection: FoldDirection = FoldDirection.POSITIVE_NORMAL,
    val foldInteractionState: FoldInteractionState = FoldInteractionState.Idle,
    val shouldBlockCanvasGestures: Boolean = false,
    val shouldListenFoldSensor: Boolean = false,
    val isCreaseFeatureAvailable: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val canExpand: Boolean = false,
    val renderVersion: Int = 0
)
