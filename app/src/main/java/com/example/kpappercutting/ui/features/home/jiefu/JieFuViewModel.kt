package com.example.kpappercutting.ui.features.home.jiefu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.FortuneHomeResponse
import com.example.kpappercutting.data.repository.FortuneRepository
import kotlinx.coroutines.launch

class JieFuViewModel : ViewModel() {
    private val repository = FortuneRepository()

    var uiState by mutableStateOf(JieFuUiState())
        private set

    init {
        refresh()
    }

    fun refresh(showLoading: Boolean = true) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = showLoading, errorMessage = "")
            try {
                val response = repository.getTodayFortune(UserSession.currentUser?.id)
                uiState = if (response != null) {
                    uiState.copy(response = response, isLoading = false, isCollecting = false)
                } else {
                    uiState.copy(isLoading = false, isCollecting = false, errorMessage = "福运卡加载失败")
                }
            } catch (e: Exception) {
                uiState = uiState.copy(isLoading = false, isCollecting = false, errorMessage = "连接服务器失败，请稍后再试")
                e.printStackTrace()
            }
        }
    }

    fun collect(onError: (String) -> Unit) {
        val userId = UserSession.currentUser?.id ?: run {
            onError("请先登录后再收集")
            return
        }
        val card = uiState.response?.todayCard ?: run {
            onError("暂时没有今日信息")
            return
        }
        if (uiState.response?.isCollected == true) return

        viewModelScope.launch {
            uiState = uiState.copy(isCollecting = true)
            try {
                val success = repository.collectFortune(userId, card.id)
                if (success) {
                    refresh(showLoading = false)
                } else {
                    uiState = uiState.copy(isCollecting = false)
                    onError("收集失败，请稍后再试")
                }
            } catch (e: Exception) {
                uiState = uiState.copy(isCollecting = false)
                onError("连接服务器失败，请稍后再试")
                e.printStackTrace()
            }
        }
    }
}

data class JieFuUiState(
    val response: FortuneHomeResponse? = null,
    val isLoading: Boolean = false,
    val isCollecting: Boolean = false,
    val errorMessage: String = ""
)
