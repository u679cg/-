package com.example.kpappercutting.data.model

data class RemoteCustomPatternDto(
    val patternId: String,
    val displayName: String,
    val imageUrl: String,
    val thumbnailUrl: String,
    val normalizedPathJson: String,
    val createdAt: Long,
    val updatedAt: Long
)
