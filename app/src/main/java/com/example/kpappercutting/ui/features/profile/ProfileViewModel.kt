package com.example.kpappercutting.ui.features.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.kpappercutting.data.UserSession

class ProfileViewModel : ViewModel() {
    // --- 修复点：只保留这一行。删掉下面那行 lateinit ---
    // 这个变量用来记录用户点击的是“头像”还是“背景”，以便相册返回时知道该传给后端哪个 type
    var currentUploadType by mutableStateOf("avatar")

    // 【新增】用来触发 Compose 刷新状态的“影子”变量
    private var _refreshTrigger by mutableStateOf(0)

    var selectedTabIndex by mutableStateOf(0)
        private set

    val uiState: ProfileUiState
        get() {
            // 这里读取了 _refreshTrigger，当它改变时，Compose 会重新计算 uiState
            _refreshTrigger
            val user = UserSession.currentUser
            return ProfileUiState(
                nickname = if (user?.nickname.isNullOrEmpty()) "昵称" else user!!.nickname,
                username = user?.username ?: "",
                region = user?.region ?: "",
                bio = user?.bio ?: "",
                followingCount = user?.followingCount ?: 0,
                followerCount = user?.followerCount ?: 0,
                likedCount = user?.likedCount ?: 0,
                selectedTabIndex = selectedTabIndex,
                // 同步全局 Session 里的图片地址
                avatarUrl = user?.avatarUrl ?: "",
                backgroundUrl = user?.backgroundUrl ?: ""
            )
        }

    fun refreshState() {
        _refreshTrigger++
    }

    fun selectTab(index: Int) {
        selectedTabIndex = index
    }
}