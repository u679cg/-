// 该文件用于承载首页的状态与业务逻辑，负责把仓库数据转换为首页可渲染状态。
package com.example.kpappercutting.ui.features.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

class HomeViewModel : ViewModel() {
    private val api = ApiService.create()

    var uiState by mutableStateOf(HomeUiState())
        private set

    init {
        refreshBanners()
        refreshOfficialInfo()
    }

    fun selectOfficialInfoCategory(category: String) {
        if (category == uiState.selectedOfficialInfoCategory) return
        uiState = uiState.copy(selectedOfficialInfoCategory = category)
    }

    fun refreshOfficialInfo() {
        viewModelScope.launch {
            uiState = uiState.copy(isLoadingOfficialInfo = true, officialInfoError = null)
            try {
                val response = api.getHomeOfficialInfo()
                if (response.isSuccessful) {
                    uiState = uiState.copy(
                        isLoadingOfficialInfo = false,
                        officialInfoItems = response.body().orEmpty(),
                        officialInfoError = null
                    )
                } else {
                    uiState = uiState.copy(
                        isLoadingOfficialInfo = false,
                        officialInfoError = "官方资讯加载失败"
                    )
                }
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoadingOfficialInfo = false,
                    officialInfoError = "官方资讯暂不可用"
                )
            }
        }
    }

    fun refreshBanners() {
        viewModelScope.launch {
            try {
                val response = api.getOperationBanners("HOME")
                if (response.isSuccessful) {
                    uiState = uiState.copy(
                        bannerUrls = response.body()
                            .orEmpty()
                            .mapNotNull { it.fullImageUrl }
                    )
                }
            } catch (_: Exception) {
                uiState = uiState.copy(bannerUrls = emptyList())
            }
        }
    }
}
