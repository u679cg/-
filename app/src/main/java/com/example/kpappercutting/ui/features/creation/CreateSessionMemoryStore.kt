package com.example.kpappercutting.ui.features.creation

import android.net.Uri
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
    val portraitStatusMessage: String? = null,
    val selectedReferenceImageUriString: String? = null,
    val selectedStyleName: String = AiPortraitStylePreset.PAPER_CUT.name,
    val prompt: String = AiPortraitStylePreset.PAPER_CUT.promptHint,
    val generationStrength: Float = 0.7f,
    val replaceExistingSketch: Boolean = false
) {
    val portraitPreviewUri: Uri?
        get() = portraitPreviewUriString?.let(Uri::parse)
}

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
