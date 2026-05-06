package com.example.kpappercutting.ui.features.culture.jingdianwenyang

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.kpappercutting.data.model.CulturePattern

class PatternDetailViewModel(
    pattern: CulturePattern
) : ViewModel() {
    var uiState by mutableStateOf(
        PatternDetailUiState(
            pattern = pattern,
            shuffledStepNumbers = pattern.steps.shuffled().map { it.stepNumber }
        )
    )
        private set

    fun addStepToTarget(stepNumber: Int) {
        val pattern = uiState.pattern
        if (uiState.targetStepNumbers.size >= pattern.steps.size) return
        if (stepNumber in uiState.targetStepNumbers) return
        uiState = uiState.copy(targetStepNumbers = uiState.targetStepNumbers + stepNumber)
    }

    fun removeStepFromTarget(stepNumber: Int) {
        uiState = uiState.copy(targetStepNumbers = uiState.targetStepNumbers - stepNumber)
    }

    fun checkPractice(): PracticeCheckResult {
        val correctStepNumbers = uiState.pattern.steps.map { it.stepNumber }
        if (uiState.targetStepNumbers.size < correctStepNumbers.size) {
            return PracticeCheckResult.Incomplete
        }

        return if (uiState.targetStepNumbers == correctStepNumbers) {
            PracticeCheckResult.Correct
        } else {
            uiState = uiState.copy(targetStepNumbers = emptyList())
            PracticeCheckResult.Incorrect
        }
    }

    companion object {
        fun factory(pattern: CulturePattern): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    return PatternDetailViewModel(pattern) as T
                }
            }
        }
    }
}
