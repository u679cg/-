package com.example.kpappercutting.data.model

import com.example.kpappercutting.data.network.ApiService

data class OperationBanner(
    val id: Long,
    val placement: String,
    val imageUrl: String,
    val sortOrder: Int = 0,
    val enabled: Boolean = true,
    val createTime: String? = null,
    val updateTime: String? = null
) {
    val fullImageUrl: String?
        get() = ApiService.getFullImageUrl(imageUrl)
}
