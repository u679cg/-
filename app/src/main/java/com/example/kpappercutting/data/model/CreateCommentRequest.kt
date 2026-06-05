package com.example.kpappercutting.data.model

data class CreateCommentRequest(
    val postId: Long,
    val userId: Long,
    val content: String,
    val parentCommentId: Long? = null,
    val replyToCommentId: Long? = null
)
