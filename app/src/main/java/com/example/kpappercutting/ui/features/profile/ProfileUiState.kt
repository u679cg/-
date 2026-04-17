package com.example.kpappercutting.ui.features.profile

data class ProfileUiState(
    val nickname: String = "",
    val username: String = "",
    val region: String = "",
    val bio: String = "",
    val followingCount: Int = 0,
    val followerCount: Int = 0,
    val likedCount: Int = 0,
    val selectedTabIndex: Int = 0,
    // --- 移动到这里，赋予默认空值 ---
    val avatarUrl: String = "",
    val backgroundUrl: String = ""
)