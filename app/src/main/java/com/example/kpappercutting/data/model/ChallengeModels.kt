package com.example.kpappercutting.data.model

import com.example.kpappercutting.data.network.ApiService

data class ChallengeDto(
    val id: Long,
    val title: String,
    val activityLabel: String,
    val challengeTag: String,
    val description: String,
    val inspirationImageUrls: String,
    val startTime: String,
    val deadline: String,
    val status: String
) {
    val fullInspirationImageUrls: List<String>
        get() = inspirationImageUrls
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { ApiService.getFullImageUrl(it) }
}

data class CurrentChallengeResponse(
    val challenge: ChallengeDto?,
    val isExpired: Boolean = true,
    val participantCount: Int = 0,
    val participantAvatarUrls: List<String>? = emptyList(),
    val userStatus: String = "NONE"
) {
    val fullParticipantAvatarUrls: List<String>
        get() = participantAvatarUrls
            .orEmpty()
            .mapNotNull { ApiService.getFullImageUrl(it.trim()) }
}

data class AdminChallengeResponse(
    val challenge: ChallengeDto,
    val isExpired: Boolean,
    val participantCount: Int
)
