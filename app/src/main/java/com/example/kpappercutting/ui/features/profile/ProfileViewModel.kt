package com.example.kpappercutting.ui.features.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.kpappercutting.data.UserSession

class ProfileViewModel : ViewModel() {
    // 初始数据直接同步全局 Session
    var uiState by mutableStateOf(
        ProfileUiState(
            nickname = UserSession.currentUser?.nickname ?: "未登录",
            // 后端 id 是 Long，这里转成 String
            paperCutId = UserSession.currentUser?.id?.toString() ?: "",
            region = UserSession.currentUser?.region ?: ""
        )
    )
        private set

    fun selectTab(index: Int) {
        uiState = uiState.copy(selectedTabIndex = index)
    }
}