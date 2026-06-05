package com.example.kpappercutting.ui.features.login

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.PrefsHelper
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

class RegisterViewModel : ViewModel() {
    private val apiService = ApiService.create()

    fun register(context: Context, user: String, pass: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val newUser = UserProfile(username = user, password = pass)
                val response = apiService.register(newUser)

                if (response.isSuccessful) {
                    val authResponse = response.body()
                    val savedUser = authResponse?.user
                    val token = authResponse?.token
                    // 1. 存入内存
                    UserSession.currentUser = savedUser
                    UserSession.authToken = token

                    // 2. 存入磁盘（持久化）
                    if (savedUser != null && !token.isNullOrBlank()) {
                        val prefsHelper = PrefsHelper(context)
                        prefsHelper.saveUser(savedUser)
                        prefsHelper.saveToken(token)
                    }

                    onSuccess()
                } else {
                    onError("注册失败: 账号已存在或格式错误")
                }
            } catch (e: Exception) {
                onError("网络连接失败，请检查后端")
            }
        }
    }
}
