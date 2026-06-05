package com.example.kpappercutting.data.model

import com.example.kpappercutting.data.network.ApiService

data class Post(
    val id: Long,
    val author: UserProfile,
    val title: String? = null,
    val content: String,
    val category: String? = null,
    val imageUrl: String?,
    val imageUrls: String? = null,
    val showLocation: Boolean = false,
    val locationName: String = "",
    val shareType: String = "RESULT",
    val draftUrl: String? = null,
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

    val fullImageUrls: List<String>
        get() {
            val paths = imageUrls
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                .orEmpty()
                .ifEmpty { listOfNotNull(imageUrl) }

            return paths.mapNotNull { ApiService.getFullImageUrl(it) }
        }
}

data class PostPageResponse(
    val items: List<Post> = emptyList(),
    val page: Int = 0,
    val size: Int = 20,
    val totalElements: Long = 0,
    val totalPages: Int = 0,
    val hasMore: Boolean = false
)
