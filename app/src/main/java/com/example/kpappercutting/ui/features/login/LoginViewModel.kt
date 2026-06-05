package com.example.kpappercutting.ui.features.login

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.PrefsHelper
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.LoginRequest
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {
    private val apiService = ApiService.create()

    fun login(context: Context, user: String, pass: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val response = apiService.login(LoginRequest(username = user, password = pass))
                if (response.isSuccessful) {
                    val authResponse = response.body()
                    val userProfile = authResponse?.user
                    val token = authResponse?.token

                    // 1. 存内存
                    UserSession.currentUser = userProfile
                    UserSession.authToken = token

                    // 2. 存磁盘
                    if (userProfile != null && !token.isNullOrBlank()) {
                        val prefsHelper = PrefsHelper(context)
                        prefsHelper.saveUser(userProfile)
                        prefsHelper.saveToken(token)
                    }

                    onSuccess()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
