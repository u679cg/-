package com.example.kpappercutting.data.model

data class Post(
    val id: Long,
    val author: UserProfile,
    val content: String,
    val imageUrl: String?,
    val likeCount: Int,
    val commentCount: Int,
    val createTime: String,
    val isLiked: Boolean = false // 【新增】UI层面的标记
)