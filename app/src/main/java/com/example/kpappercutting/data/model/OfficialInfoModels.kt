package com.example.kpappercutting.data.model

import com.example.kpappercutting.data.network.ApiService

data class OfficialInfoItem(
    val id: Long,
    val category: String,
    val title: String,
    val summary: String,
    val content: String,
    val coverImageUrl: String,
    val videoUrl: String = "",
    val publishDate: String,
    val status: String = "PUBLISHED",
    val sortOrder: Int = 0
) {
    val fullCoverImageUrl: String?
        get() = ApiService.getFullImageUrl(coverImageUrl)

    val fullVideoUrl: String?
        get() = ApiService.getFullImageUrl(videoUrl)

    val hasVideo: Boolean
        get() = videoUrl.isNotBlank()
}

data class OfficialInfoCategory(
    val key: String,
    val label: String
)

val OfficialInfoCategories = listOf(
    OfficialInfoCategory("HOT", "热点信息"),
    OfficialInfoCategory("INTERVIEW_VIDEO", "访谈视频"),
    OfficialInfoCategory("ACTIVITY", "活动资讯"),
    OfficialInfoCategory("ARTICLE", "精选文章")
)
