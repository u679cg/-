package com.example.kpappercutting.data.model

import com.example.kpappercutting.data.network.ApiService

data class FortuneCardDto(
    val id: Long,
    val displayDate: String,
    val patternImageUrl: String,
    val lunarDate: String,
    val solarTerm: String,
    val suitableEvents: String,
    val status: String = "PUBLISHED"
) {
    val fullPatternImageUrl: String?
        get() = ApiService.getFullImageUrl(patternImageUrl)
}

data class FortuneHomeResponse(
    val todayCard: FortuneCardDto? = null,
    val isCollected: Boolean = false,
    val collectedCards: List<FortuneCardDto> = emptyList()
)
