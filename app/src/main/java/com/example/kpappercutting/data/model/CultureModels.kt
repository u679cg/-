package com.example.kpappercutting.data.model

import com.example.kpappercutting.data.network.ApiService

data class HistorySection(
    val tag: String,
    val content: String
)

data class CultureEra(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val imageTitle: String,
    val description: String,
    val scrollSections: List<HistorySection>
)

data class PatternStep(
    val stepNumber: Int,
    val instruction: String,
    val imageResId: Int
)

data class CultureTechnique(
    val iconResId: Int,
    val title: String,
    val description: String = "",
    val videoUrl: String = ""
) {
    val fullVideoUrl: String
        get() = ApiService.getFullImageUrl(videoUrl).orEmpty()
}

data class CultureTechniqueVideoDto(
    val id: Long,
    val title: String,
    val description: String = "",
    val videoUrl: String = "",
    val sortOrder: Int = 0,
    val enabled: Boolean = true
)

data class CulturePattern(
    val iconResId: Int,
    val title: String,
    val generalDescription: String = "",
    val steps: List<PatternStep> = emptyList()
)

data class CultureContent(
    val eras: List<CultureEra>,
    val techniques: List<CultureTechnique>,
    val patterns: List<CulturePattern>
)
