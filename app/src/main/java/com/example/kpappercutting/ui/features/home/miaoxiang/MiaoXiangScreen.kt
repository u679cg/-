package com.example.kpappercutting.ui.features.home.miaoxiang

import androidx.compose.runtime.Composable
import com.example.kpappercutting.ui.features.creation.AiImageGenerationRoute
import com.example.kpappercutting.ui.features.creation.CreateSessionMemoryStore

@Composable
fun MiaoXiangScreen(
    onBack: () -> Unit,
    onNavigateToCreate: () -> Unit
) {
    AiImageGenerationRoute(
        title = "妙想",
        onBack = onBack,
        onUseForPaperCut = { image ->
            CreateSessionMemoryStore.pendingAiImportUriString = image.cacheUriString
            onNavigateToCreate()
        }
    )
}
