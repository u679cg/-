package com.example.kpappercutting.data.model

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
    val videoUrl: String = ""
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
