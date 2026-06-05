package com.example.kpappercutting.data.model

import com.example.kpappercutting.data.network.ApiService

data class InteractionNotification(
    val id: Long,
    val type: String,
    val actor: UserProfile?,
    val postId: Long?,
    val postImageUrl: String?,
    val commentId: Long?,
    val parentCommentId: Long? = null,
    val commentContent: String?,
    val isRead: Boolean,
    val createTime: String
) {
    val fullPostImageUrl: String?
        get() = ApiService.getFullImageUrl(postImageUrl)
}
