package com.example.kpappercutting.ui.features.login

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.PrefsHelper
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {
    private val apiService = ApiService.create()

    fun login(context: Context, user: String, pass: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val response = apiService.login(mapOf("username" to user, "password" to pass))
                if (response.isSuccessful) {
                    val userProfile = response.body()

                    // 1. 存内存
                    UserSession.currentUser = userProfile

                    // 2. 存磁盘
                    if (userProfile != null) {
                        PrefsHelper(context).saveUser(userProfile)
                    }

                    onSuccess()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}