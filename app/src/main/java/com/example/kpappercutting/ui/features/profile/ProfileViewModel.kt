package com.example.kpappercutting.ui.features.profile

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {
    private val apiService = ApiService.create()

    // 【新增】存放个人作品列表
    var userPosts by mutableStateOf<List<Post>>(emptyList())
        private set

    var currentUploadType by mutableStateOf("avatar")
    private var _refreshTrigger by mutableStateOf(0)
    var selectedTabIndex by mutableStateOf(0)
        private set

    var likedPosts by mutableStateOf<List<Post>>(emptyList())
        private set

    fun loadLikedPosts() {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            val res = apiService.getLikedPosts(userId)
            if (res.isSuccessful) {
                likedPosts = res.body() ?: emptyList()
            }
        }
    }

    init {
        refreshState()
    }

    val uiState: ProfileUiState
        get() {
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
                avatarUrl = user?.avatarUrl ?: "",
                backgroundUrl = user?.backgroundUrl ?: ""
            )
        }

    fun refreshState() {
        _refreshTrigger++
        // 【新增】刷新状态时同步加载作品
        loadUserWorks()
    }

    // 【新增】加载个人作品方法
    fun loadUserWorks() {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            try {
                val res = apiService.getUserPosts(userId)
                if (res.isSuccessful) {
                    userPosts = res.body() ?: emptyList()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun selectTab(index: Int) {
        selectedTabIndex = index
    }
}