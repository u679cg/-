package com.example.kpappercutting.data.model

data class KnowledgeItem(
    val id: Int = 0,
    val title: String = "",
    val content: String = "",
    val sortOrder: Int = 0,
    val isRead: Boolean = false
)
