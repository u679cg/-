package com.example.kpappercutting.ui.features.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {
    private val apiService = ApiService.create()

    fun login(user: String, pass: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val response = apiService.login(mapOf("username" to user, "password" to pass))
                if (response.isSuccessful) {
                    UserSession.currentUser = response.body() // 保存到全局
                    onSuccess() // 回调通知导航跳转
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }
}