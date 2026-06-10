package com.example.kpappercutting.ui.features.home.miaoxiang

import androidx.compose.runtime.Composable
import com.example.kpappercutting.ui.features.creation.AiImageGenerationSessionKey
import com.example.kpappercutting.ui.features.creation.AiImageGenerationRoute
import com.example.kpappercutting.ui.features.creation.CreateSessionMemoryStore
import com.example.kpappercutting.ui.features.creation.PendingAiPatternImage

@Composable
fun MiaoXiangScreen(
    onBack: () -> Unit,
    onNavigateToCreate: () -> Unit
) {
    AiImageGenerationRoute(
        sessionKey = AiImageGenerationSessionKey.MIAO_XIANG,
        title = "妙想",
        onBack = onBack,
        onUseForPaperCut = { image ->
            CreateSessionMemoryStore.pendingAiPatternImage = PendingAiPatternImage(
                image = image,
                sessionKey = AiImageGenerationSessionKey.MIAO_XIANG
            )
            onNavigateToCreate()
        }
    )
}
