package com.example.kpappercutting.ui.features.culture

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.kpappercutting.data.repository.CultureRepository
import com.example.kpappercutting.data.repository.DefaultCultureRepository

class CultureViewModel(
    private val repository: CultureRepository = DefaultCultureRepository()
) : ViewModel() {
    var uiState by mutableStateOf(createInitialState())
        private set

    fun selectEra(index: Int) {
        if (index !in uiState.eras.indices || index == uiState.selectedEraIndex) return
        uiState = uiState.copy(selectedEraIndex = index)
    }

    private fun createInitialState(): CultureUiState {
        val content = repository.getCultureContent()
        return CultureUiState(
            eras = content.eras,
            techniques = content.techniques,
            patterns = content.patterns
        )
    }
}
