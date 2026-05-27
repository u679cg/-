package com.example.kpappercutting.ui.features.creation

import com.example.kpappercutting.ui.features.creation.engine.PaperCutEngine

data class CreateUiSessionState(
    val traditionalSelectedFoldTechnique: FoldTechniqueOption,
    val traditionalSelectedCanvasMode: CanvasMode,
    val traditionalCanvasModeSelections: Map<FoldType, CanvasMode>,
    val traditionalContinuousFoldLayerCount: Int,
    val customPatterns: List<CustomPattern>,
    val activePattern: EditablePatternState?
)

data class CreateRouteSessionState(
    val portraitPreviewUriString: String? = null,
    val portraitStatusMessage: String? = null
)

object CreateSessionMemoryStore {
    var engineSessionState: PaperCutEngine.SessionState? = null
    var uiSessionState: CreateUiSessionState? = null
    var pendingAiImportUriString: String? = null
    var routeSessionState: CreateRouteSessionState? = null

    fun clear() {
        engineSessionState = null
        uiSessionState = null
        routeSessionState = null
    }
}
