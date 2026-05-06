package com.example.kpappercutting.data.model

import com.example.kpappercutting.data.network.ApiService

data class Post(
    val id: Long,
    val author: UserProfile,
    val content: String,
    val imageUrl: String?,
    val likeCount: Int,
    val commentCount: Int,
    val createTime: String,
    val isLiked: Boolean = false
){
    // 【新增这一个扩展属性】
    val fullImageUrl: String?
        get() = ApiService.getFullImageUrl(imageUrl)
}