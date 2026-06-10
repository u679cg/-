package com.example.kpappercutting.ui.features.creation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.kpappercutting.ui.features.creation.engine.PaperCutEngine

data class CreateUiSessionState(
    val traditionalSelectedFoldTechnique: FoldTechniqueOption,
    val traditionalSelectedCanvasMode: CanvasMode,
    val traditionalCanvasModeSelections: Map<FoldType, CanvasMode>,
    val traditionalContinuousFoldLayerCount: Int,
    val customPatterns: List<CustomPattern>,
    val activePattern: EditablePatternState?
)

data class PendingAiPatternImage(
    val image: GeneratedAiImage,
    val sessionKey: AiImageGenerationSessionKey
)

object CreateSessionMemoryStore {
    var engineSessionState: PaperCutEngine.SessionState? = null
    var uiSessionState: CreateUiSessionState? = null
    var pendingAiImportUriString: String? = null
    var pendingAiPatternImage by mutableStateOf<PendingAiPatternImage?>(null)
    var isSavingDraft by mutableStateOf(false)
    var blockingOverlayMessage by mutableStateOf<String?>(null)
    var blockingOverlayProgress by mutableStateOf<Float?>(null)
    var handledFreshEntryKey: Int? = null

    fun clearSavedSession() {
        engineSessionState = null
        uiSessionState = null
    }
}
