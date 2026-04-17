//创建全局用户会话管理, 这是一个全局单例，用来保存当前登录的用户信息。
package com.example.kpappercutting.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.kpappercutting.data.model.UserProfile

// 全局单例，保存当前登录的用户
object UserSession {
    var currentUser by mutableStateOf<UserProfile?>(null)

    val isLoggedIn: Boolean get() = currentUser != null

    fun logout() {
        currentUser = null
    }
}