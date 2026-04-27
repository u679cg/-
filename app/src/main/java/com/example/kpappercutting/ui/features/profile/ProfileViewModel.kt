//package com.example.kpappercutting.ui.features.profile
//
//import androidx.compose.runtime.*
//import androidx.lifecycle.ViewModel
//import androidx.lifecycle.viewModelScope
//import com.example.kpappercutting.data.UserSession
//import com.example.kpappercutting.data.model.Post
//import com.example.kpappercutting.data.network.ApiService
//import kotlinx.coroutines.launch
//
//class ProfileViewModel : ViewModel() {
//    private val apiService = ApiService.create()
//
//    // 【新增】存放个人作品列表
//    var userPosts by mutableStateOf<List<Post>>(emptyList())
//        private set
//
//    var currentUploadType by mutableStateOf("avatar")
//    private var _refreshTrigger by mutableStateOf(0)
//    var selectedTabIndex by mutableStateOf(0)
//        private set
//
//    var likedPosts by mutableStateOf<List<Post>>(emptyList())
//        private set
//
//    fun loadLikedPosts() {
//        val userId = UserSession.currentUser?.id ?: return
//        viewModelScope.launch {
//            val res = apiService.getLikedPosts(userId)
//            if (res.isSuccessful) {
//                likedPosts = res.body() ?: emptyList()
//            }
//        }
//    }
//
//    init {
//        refreshState()
//    }
//
//
//    val uiState: ProfileUiState
//        get() {
//            _refreshTrigger
//            val user = UserSession.currentUser
//            return ProfileUiState(
//                nickname = if (user?.nickname.isNullOrEmpty()) "昵称" else user!!.nickname,
//                username = user?.username ?: "",
//                region = user?.region ?: "",
//                bio = user?.bio ?: "",
//                followingCount = user?.followingCount ?: 0,
//                followerCount = user?.followerCount ?: 0,
//                likedCount = user?.likedCount ?: 0,
//                selectedTabIndex = selectedTabIndex,
//                avatarUrl = user?.avatarUrl ?: "",
//                backgroundUrl = user?.backgroundUrl ?: ""
//            )
//        }
//
//    fun refreshState() {
//        _refreshTrigger++
//        // 【新增】刷新状态时同步加载作品
//        loadUserWorks()
//    }
//
//    // 【新增】加载个人作品方法
//    fun loadUserWorks() {
//        val userId = UserSession.currentUser?.id ?: return
//        viewModelScope.launch {
//            try {
//                val res = apiService.getUserPosts(userId)
//                if (res.isSuccessful) {
//                    userPosts = res.body() ?: emptyList()
//                }
//            } catch (e: Exception) {
//                e.printStackTrace()
//            }
//        }
//    }
//
//    fun selectTab(index: Int) {
//        selectedTabIndex = index
//    }
//}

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

    // --- 状态管理 ---

    // 1. 用户发布的个人作品列表
    var userPosts by mutableStateOf<List<Post>>(emptyList())
        private set

    // 2. 用户点赞过的“我的喜欢”列表
    var likedPosts by mutableStateOf<List<Post>>(emptyList())
        private set

    // 3. 当前选中的 Tab 索引 (0: 作品, 1: 我的喜欢)
    var selectedTabIndex by mutableStateOf(0)
        private set

    // 记录当前上传的是头像还是背景
    var currentUploadType by mutableStateOf("avatar")

    // 用来手动触发 Compose 刷新 UI 的“影子”状态变量
    private var _refreshTrigger by mutableStateOf(0)

    init {
        // 初始化时刷新一次状态
        refreshState()
    }

    /**
     * 供 Compose 页面观察的 UI 状态
     * 每次获取时都会重新读取 UserSession 里的最新数据
     */
    val uiState: ProfileUiState
        get() {
            // 这里读取了 _refreshTrigger，当其数值变化时，Compose 会自动重绘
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

    /**
     * 刷新个人资料状态，并同步加载作品和点赞列表
     */
    fun refreshState() {
        _refreshTrigger++
        loadUserWorks()
        loadLikedPosts()
    }

    /**
     * 切换 Tab 时的处理逻辑
     */
    fun selectTab(index: Int) {
        selectedTabIndex = index
        // 切换时按需重新加载，保证数据的实时性
        if (index == 0) {
            loadUserWorks()
        } else if (index == 1) {
            loadLikedPosts()
        }
    }

    /**
     * 获取当前登录用户发布的所有作品
     */
    fun loadUserWorks() {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            try {
                val response = apiService.getUserPosts(userId)
                if (response.isSuccessful) {
                    userPosts = response.body() ?: emptyList()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * 获取当前登录用户点赞过的所有作品
     */
    fun loadLikedPosts() {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            try {
                val response = apiService.getLikedPosts(userId)
                if (response.isSuccessful) {
                    likedPosts = response.body() ?: emptyList()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}