package com.example.kpappercutting.data.model

data class Comment(
    val id: Long,
    val postId: Long? = null,
    val parentId: Long? = null,
    val post: Post?,
    val author: UserProfile,
    val replyToUser: UserProfile? = null,
    val content: String,
    val likeCount: Int = 0,
    val isLiked: Boolean = false,
    val createTime: String
)
