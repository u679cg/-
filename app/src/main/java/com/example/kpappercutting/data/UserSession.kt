//全局状态、只要 App 没关，就一直记着：“现在是谁在店里坐着”，用来保存当前登录的用户信息。
package com.example.kpappercutting.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.kpappercutting.data.model.UserProfile

object UserSession {
    var currentUser by mutableStateOf<UserProfile?>(null)
    var authToken by mutableStateOf<String?>(null)

    val isLoggedIn: Boolean get() = currentUser != null && !authToken.isNullOrBlank()

    fun logout() {
        currentUser = null
        authToken = null
    }
}
