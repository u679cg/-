package com.example.kpappercutting.ui.features.home.tiaozhan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.CurrentChallengeResponse
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

class ChallengeViewModel : ViewModel() {
    private val apiService = ApiService.create()

    var uiState by mutableStateOf(ChallengeUiState())
        private set

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = "")
            try {
                val res = apiService.getCurrentChallenge(UserSession.currentUser?.id)
                if (res.isSuccessful) {
                    uiState = uiState.copy(response = res.body(), isLoading = false)
                } else {
                    uiState = uiState.copy(isLoading = false, errorMessage = "挑战加载失败: ${res.code()}")
                }
            } catch (e: Exception) {
                uiState = uiState.copy(isLoading = false, errorMessage = "连接服务器失败，请稍后再试")
                e.printStackTrace()
            }
        }
    }

    fun attempt(onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        val challenge = uiState.response?.challenge ?: run {
            onError("当前没有可参与的挑战")
            return
        }
        val userId = UserSession.currentUser?.id ?: run {
            onError("请先登录后再参与挑战")
            return
        }
        if (uiState.response?.isExpired == true) {
            onError("挑战已截止")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isAttempting = true)
            try {
                val res = apiService.attemptChallenge(challenge.id, mapOf("userId" to userId))
                if (res.isSuccessful) {
                    uiState = uiState.copy(response = res.body(), isAttempting = false)
                    onSuccess(challenge.challengeTag)
                } else {
                    uiState = uiState.copy(isAttempting = false)
                    onError("参与失败: ${res.code()}")
                }
            } catch (e: Exception) {
                uiState = uiState.copy(isAttempting = false)
                onError("连接服务器失败，请稍后再试")
                e.printStackTrace()
            }
        }
    }
}

data class ChallengeUiState(
    val response: CurrentChallengeResponse? = null,
    val isLoading: Boolean = false,
    val isAttempting: Boolean = false,
    val errorMessage: String = ""
)
