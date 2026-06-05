package com.example.kpappercutting.data.model

data class CreateCommentReportRequest(
    val commentId: Long,
    val reason: String,
    val description: String
)
