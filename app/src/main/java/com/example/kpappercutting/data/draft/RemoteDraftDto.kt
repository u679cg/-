package com.example.kpappercutting.data.draft

data class RemoteDraftDto(
    val draftId: String,
    val title: String,
    val thumbnailUrl: String,
    val draftUrl: String,
    val createdAt: Long,
    val updatedAt: Long,
    val paperColor: Int,
    val foldMode: String,
    val canvasMode: String,
    val isFolded: Boolean
)
