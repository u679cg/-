package com.example.kpappercutting.ui.features.culture

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.data.repository.DefaultCultureRepository
import kotlinx.coroutines.launch

// 改为继承 AndroidViewModel 以获取 Context (即 application)
class CultureViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DefaultCultureRepository(application)
    private val api = ApiService.create()

    var uiState by mutableStateOf(createInitialState())
        private set

    init {
        refreshBanner()
    }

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

    private fun refreshBanner() {
        viewModelScope.launch {
            try {
                val response = api.getOperationBanners("CULTURE")
                if (response.isSuccessful) {
                    uiState = uiState.copy(
                        bannerUrl = response.body()
                            .orEmpty()
                            .firstOrNull()
                            ?.fullImageUrl
                    )
                }
            } catch (_: Exception) {
                uiState = uiState.copy(bannerUrl = null)
            }
        }
    }
}
