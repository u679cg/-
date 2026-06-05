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

    var userPostsInitialLoading by mutableStateOf(false)
        private set
    var likedPostsInitialLoading by mutableStateOf(false)
        private set
    var userPostsLoadingMore by mutableStateOf(false)
        private set
    var likedPostsLoadingMore by mutableStateOf(false)
        private set
    var userPostsError by mutableStateOf<String?>(null)
        private set
    var likedPostsError by mutableStateOf<String?>(null)
        private set
    var userPostsLoadMoreError by mutableStateOf<String?>(null)
        private set
    var likedPostsLoadMoreError by mutableStateOf<String?>(null)
        private set
    var userPostsHasMore by mutableStateOf(true)
        private set
    var likedPostsHasMore by mutableStateOf(true)
        private set

    private var userPostsNextPage = 0
    private var likedPostsNextPage = 0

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
//                avatarUrl = user?.avatarUrl ?: "",        // 【旧代码】拿的是未拼接的相对路径
//                backgroundUrl = user?.backgroundUrl ?: "" // 【旧代码】拿的是未拼接的相对路径
                avatarUrl = user?.fullAvatarUrl ?: "",        // 【修改为】调用我们在 UserProfile 中新增的 fullAvatarUrl
                backgroundUrl = user?.fullBackgroundUrl ?: "" // 【修改为】调用 fullBackgroundUrl
            )
        }

    /**
     * 刷新个人资料状态，并同步加载作品和点赞列表
     */
    fun refreshState() {
        _refreshTrigger++
        loadCurrentUserProfile()
        loadUserWorks()
        loadLikedPosts()
    }

    /**
     * 获取当前登录用户的最新统计信息，保证个人主页获赞/关注/粉丝不是登录缓存里的旧值。
     */
    private fun loadCurrentUserProfile() {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            try {
                val response = apiService.getUserProfile(userId, userId)
                if (response.isSuccessful) {
                    response.body()?.let { latestUser ->
                        UserSession.currentUser = latestUser
                        _refreshTrigger++
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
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
            userPostsInitialLoading = userPosts.isEmpty()
            userPostsError = null
            userPostsLoadMoreError = null
            try {
                val response = apiService.getUserPosts(userId, userId, page = 0, size = POST_PAGE_SIZE)
                if (response.isSuccessful) {
                    response.body()?.let { page ->
                        userPosts = page.items
                        userPostsHasMore = page.hasMore
                        userPostsNextPage = page.page + 1
                    } ?: run {
                        userPosts = emptyList()
                        userPostsHasMore = false
                        userPostsNextPage = 0
                    }
                } else {
                    userPostsError = "作品加载失败: ${response.code()}"
                }
            } catch (e: Exception) {
                userPostsError = "作品加载失败，请检查网络后重试"
                e.printStackTrace()
            } finally {
                userPostsInitialLoading = false
            }
        }
    }

    /**
     * 获取当前登录用户点赞过的所有作品
     */
    fun loadLikedPosts() {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            likedPostsInitialLoading = likedPosts.isEmpty()
            likedPostsError = null
            likedPostsLoadMoreError = null
            try {
                val response = apiService.getLikedPosts(userId, userId, page = 0, size = POST_PAGE_SIZE)
                if (response.isSuccessful) {
                    response.body()?.let { page ->
                        likedPosts = page.items
                        likedPostsHasMore = page.hasMore
                        likedPostsNextPage = page.page + 1
                    } ?: run {
                        likedPosts = emptyList()
                        likedPostsHasMore = false
                        likedPostsNextPage = 0
                    }
                } else {
                    likedPostsError = "喜欢列表加载失败: ${response.code()}"
                }
            } catch (e: Exception) {
                likedPostsError = "喜欢列表加载失败，请检查网络后重试"
                e.printStackTrace()
            } finally {
                likedPostsInitialLoading = false
            }
        }
    }

    fun loadMoreCurrentTab() {
        if (selectedTabIndex == 0) {
            loadMoreUserWorks()
        } else {
            loadMoreLikedPosts()
        }
    }

    fun retryCurrentTab() {
        if (selectedTabIndex == 0) {
            loadUserWorks()
        } else {
            loadLikedPosts()
        }
    }

    private fun loadMoreUserWorks() {
        val userId = UserSession.currentUser?.id ?: return
        if (userPostsLoadingMore || !userPostsHasMore) return
        viewModelScope.launch {
            userPostsLoadingMore = true
            userPostsLoadMoreError = null
            try {
                val response = apiService.getUserPosts(userId, userId, page = userPostsNextPage, size = POST_PAGE_SIZE)
                if (response.isSuccessful) {
                    response.body()?.let { page ->
                        userPosts = (userPosts + page.items).distinctBy { it.id }
                        userPostsHasMore = page.hasMore
                        userPostsNextPage = page.page + 1
                    }
                } else {
                    userPostsLoadMoreError = "加载更多失败"
                }
            } catch (e: Exception) {
                userPostsLoadMoreError = "加载更多失败"
                e.printStackTrace()
            } finally {
                userPostsLoadingMore = false
            }
        }
    }

    private fun loadMoreLikedPosts() {
        val userId = UserSession.currentUser?.id ?: return
        if (likedPostsLoadingMore || !likedPostsHasMore) return
        viewModelScope.launch {
            likedPostsLoadingMore = true
            likedPostsLoadMoreError = null
            try {
                val response = apiService.getLikedPosts(userId, userId, page = likedPostsNextPage, size = POST_PAGE_SIZE)
                if (response.isSuccessful) {
                    response.body()?.let { page ->
                        likedPosts = (likedPosts + page.items).distinctBy { it.id }
                        likedPostsHasMore = page.hasMore
                        likedPostsNextPage = page.page + 1
                    }
                } else {
                    likedPostsLoadMoreError = "加载更多失败"
                }
            } catch (e: Exception) {
                likedPostsLoadMoreError = "加载更多失败"
                e.printStackTrace()
            } finally {
                likedPostsLoadingMore = false
            }
        }
    }
}

private const val POST_PAGE_SIZE = 20
