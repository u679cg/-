//前端数据，专门负责把数据从电脑打包运到手机的容器。
package com.example.kpappercutting.data.model

import com.example.kpappercutting.data.network.ApiService

data class UserProfile(
    val id: Long = 0,
//    用户资料不保存密码；密码只在登录、注册、改密请求 DTO 中短暂携带。
    val username: String = "",
//    昵称
    val nickname: String = "",

    val region: String = "",
//    个人简介
    val bio: String = "",
//    关注
    val followingCount: Int = 0,
//    粉丝
    val followerCount: Int = 0,
//    获赞
    val likedCount: Int = 0,
    // --- 新增图片字段 ---
    // --- 同步改为 String? ---
    val avatarUrl: String? = null,
    val backgroundUrl: String? = null,
    val isFollowing: Boolean = false
){
    // 【新增下面这两个扩展属性】
    // 只要调用 user.fullAvatarUrl，它就会自动去 ApiService 拿最新的 IP 拼接好给你
    val fullAvatarUrl: String?
        get() = ApiService.getFullImageUrl(avatarUrl)

    val fullBackgroundUrl: String?
        get() = ApiService.getFullImageUrl(backgroundUrl)
}

data class AuthResponse(
    val token: String = "",
    val user: UserProfile = UserProfile()
)

data class LoginRequest(
    val username: String,
    val password: String
)

data class RegisterRequest(
    val username: String,
    val password: String,
    val nickname: String = ""
)

data class ChangePasswordRequest(
    val oldPassword: String,
    val newPassword: String
)

data class FollowResponse(
    val isFollowing: Boolean = false,
    val followerCount: Int = 0,
    val followingCount: Int = 0,
    val currentUserFollowingCount: Int = 0
)
