package com.example.kpappercutting.data.model

// 专门用于发布动态的请求对象
data class CreatePostRequest(
    val userId: Long?,
    val title: String,
    val content: String,
    val imageUrl: String?
)
