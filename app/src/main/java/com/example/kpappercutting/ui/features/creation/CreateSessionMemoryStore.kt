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

object CreateSessionMemoryStore {
    var engineSessionState: PaperCutEngine.SessionState? = null
    var uiSessionState: CreateUiSessionState? = null
    var pendingAiImportUriString: String? = null

    fun clearSavedSession() {
        engineSessionState = null
        uiSessionState = null
    }
}
