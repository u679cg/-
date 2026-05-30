package com.example.kpappercutting.data.model

data class AiImageGenerationResponse(
    val mode: String,
    val images: List<AiGeneratedImageResponse>
)

data class AiGeneratedImageResponse(
    val b64Json: String,
    val technique: String? = null,
    val displayName: String? = null
)

