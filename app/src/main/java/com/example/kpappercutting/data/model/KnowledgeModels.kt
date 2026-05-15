package com.example.kpappercutting.data.model

data class KnowledgeItem(
    val id: Long,
    val title: String,
    val content: String
)

data class KnowledgeResponse(
    val data: KnowledgeItem,
    val isRead: Boolean
)