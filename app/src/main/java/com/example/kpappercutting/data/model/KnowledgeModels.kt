package com.example.kpappercutting.data.model

data class KnowledgeItem(
    val id: Long = 0L, // 【修改点】改为 Long
    val title: String = "",
    val content: String = "",
    val isRead: Boolean = false
)

// 【新增】用于接收主页返回的复合数据（包含列表和统计）
data class HomeKnowledgeResponse(
    val totalCount: Int,
    val readCount: Int,
    val items: List<KnowledgeItem>
)