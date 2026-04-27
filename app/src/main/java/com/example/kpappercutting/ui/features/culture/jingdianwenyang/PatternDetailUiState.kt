package com.example.kpappercutting.ui.features.culture.jingdianwenyang

import com.example.kpappercutting.data.model.CulturePattern
import com.example.kpappercutting.data.model.PatternStep

data class PatternDetailUiState(
    val pattern: CulturePattern,
    val shuffledStepNumbers: List<Int> = emptyList(),
    val targetStepNumbers: List<Int> = emptyList()
) {
    val shuffledSteps: List<PatternStep>
        get() = shuffledStepNumbers.mapNotNull { stepNumber ->
            pattern.steps.firstOrNull { it.stepNumber == stepNumber }
        }

    val targetSteps: List<PatternStep>
        get() = targetStepNumbers.mapNotNull { stepNumber ->
            pattern.steps.firstOrNull { it.stepNumber == stepNumber }
        }
}

enum class PracticeCheckResult {
    Incomplete,
    Correct,
    Incorrect
}
