package com.example.kpappercutting.data.model

data class Comment(
    val id: Long,
//    val postId: Long,
    val post: Post?,
    val author: UserProfile,
    val content: String,
    val createTime: String
)