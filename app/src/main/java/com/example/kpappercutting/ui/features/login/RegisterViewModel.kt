package com.example.kpappercutting.ui.features.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

class RegisterViewModel : ViewModel() {
    private val apiService = ApiService.create()

    fun register(user: String, pass: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                // 现在 UserProfile 有这两个参数了
                val newUser = UserProfile(username = user, password = pass)
                val response = apiService.register(newUser)
                if (response.isSuccessful) {
                    onResult(true, "注册成功")
                } else {
                    onResult(false, "注册失败: 用户名已存在")
                }
            } catch (e: Exception) {
                onResult(false, "网络错误，请检查后端是否开启")
            }
        }
    }
}