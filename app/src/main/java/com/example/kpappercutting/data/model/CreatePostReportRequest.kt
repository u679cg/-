package com.example.kpappercutting.data.model

data class CreatePostReportRequest(
    val postId: Long,
    val reporterId: Long,
    val reason: String,
    val description: String
)
