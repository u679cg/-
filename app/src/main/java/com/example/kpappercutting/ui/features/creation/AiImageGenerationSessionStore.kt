package com.example.kpappercutting.ui.features.creation

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AiImageGenerationSessionKey {
    MIAO_XIANG,
    AI_CREATION
}

class AiImageGenerationSessionState {
    var prompt by mutableStateOf("")
    var selectedReferenceUriString by mutableStateOf<String?>(null)
    var isGenerating by mutableStateOf(false)
    var generatedImages by mutableStateOf<List<GeneratedAiImage>>(emptyList())
    var selectedImageIndex by mutableIntStateOf(-1)
    var errorMessage by mutableStateOf<String?>(null)
    internal var generationToken: Int = 0
    internal var runningJob: Job? = null
}

object AiImageGenerationSessionStore {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val sessions = mapOf(
        AiImageGenerationSessionKey.MIAO_XIANG to AiImageGenerationSessionState(),
        AiImageGenerationSessionKey.AI_CREATION to AiImageGenerationSessionState()
    )

    fun stateFor(key: AiImageGenerationSessionKey): AiImageGenerationSessionState {
        return sessions.getValue(key)
    }

    fun updatePrompt(key: AiImageGenerationSessionKey, prompt: String) {
        stateFor(key).prompt = prompt
    }

    fun updateReferenceImage(key: AiImageGenerationSessionKey, uriString: String?) {
        stateFor(key).selectedReferenceUriString = uriString
    }

    fun selectImage(key: AiImageGenerationSessionKey, index: Int) {
        val state = stateFor(key)
        state.selectedImageIndex = if (index in state.generatedImages.indices) index else -1
    }

    fun consumeError(key: AiImageGenerationSessionKey) {
        stateFor(key).errorMessage = null
    }

    fun clearGeneratedImages(key: AiImageGenerationSessionKey) {
        val state = stateFor(key)
        state.generatedImages = emptyList()
        state.selectedImageIndex = -1
        state.errorMessage = null
    }

    fun markUsedForPaperCut(key: AiImageGenerationSessionKey) {
        clearGeneratedImages(key)
    }

    fun startGeneration(
        key: AiImageGenerationSessionKey,
        context: Context,
        prompt: String,
        referenceImageUri: Uri?
    ) {
        val state = stateFor(key)
        state.generationToken += 1
        val token = state.generationToken
        val appContext = context.applicationContext
        val request = AiImageGenerationRequest(
            prompt = prompt,
            referenceImageUri = referenceImageUri
        )

        state.isGenerating = true
        state.generatedImages = emptyList()
        state.selectedImageIndex = -1
        state.errorMessage = null

        state.runningJob?.cancel()
        state.runningJob = scope.launch {
            val result = withContext(Dispatchers.IO) {
                AiImageGenerationRepository(appContext).generate(request)
            }
            if (state.generationToken != token) return@launch
            state.isGenerating = false
            result.fold(
                onSuccess = { images ->
                    state.generatedImages = images
                    state.selectedImageIndex = if (images.isNotEmpty()) 0 else -1
                },
                onFailure = { throwable ->
                    state.errorMessage = throwable.message ?: "AI 生图失败"
                }
            )
            state.runningJob = null
        }
    }
}
