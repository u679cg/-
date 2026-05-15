package com.example.kpappercutting.data.model

import com.example.kpappercutting.data.network.ApiService

data class Post(
    val id: Long,
    val author: UserProfile,
    val content: String,
    val category: String? = null,
    val imageUrl: String?,
    val likeCount: Int,
    val commentCount: Int,
    val createTime: String,
    val isLiked: Boolean = false,
    // --- 新增字段，对应后端的 status ---
    val status: Int = 0
){
    // 【新增这一个扩展属性】
    val fullImageUrl: String?
        get() = ApiService.getFullImageUrl(imageUrl)
}
