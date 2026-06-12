package com.example.kpappercutting.ui.features.login

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.PrefsHelper
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.LoginRequest
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class LoginViewModel : ViewModel() {
    private val apiService = ApiService.create()

    fun login(context: Context, user: String, pass: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val username = user.trim()
            if (username.isBlank()) {
                onError("请输入账号")
                return@launch
            }
            if (pass.isBlank()) {
                onError("请输入密码")
                return@launch
            }

            try {
                val response = apiService.login(LoginRequest(username = username, password = pass))
                if (response.isSuccessful) {
                    val authResponse = response.body()
                    val userProfile = authResponse?.user
                    val token = authResponse?.token

                    if (userProfile == null || token.isNullOrBlank()) {
                        onError("登录失败，服务器返回信息不完整")
                        return@launch
                    }

                    // 1. 存内存
                    UserSession.authToken = token
                    UserSession.currentUser = userProfile

                    // 2. 存磁盘
                    val prefsHelper = PrefsHelper(context)
                    prefsHelper.saveToken(token)
                    prefsHelper.saveUser(userProfile)

                    onSuccess()
                } else {
                    onError(loginErrorMessage(response.code(), response.errorBody()?.string()))
                }
            } catch (e: Exception) {
                onError(networkErrorMessage(e))
                e.printStackTrace()
            }
        }
    }

    private fun loginErrorMessage(code: Int, errorBody: String?): String {
        val serverMessage = extractServerMessage(errorBody)
        return when (code) {
            400 -> serverMessage ?: "账号或密码格式不正确"
            401 -> serverMessage ?: "密码错误，请重新输入"
            404 -> serverMessage ?: "该账号未注册，请先注册"
            in 500..599 -> "服务器暂时不可用，请稍后再试"
            else -> serverMessage ?: "登录失败，请稍后重试"
        }
    }

    private fun networkErrorMessage(error: Throwable): String {
        return when (error) {
            is UnknownHostException -> "无法连接服务器，请检查网络或服务器地址"
            is ConnectException -> "服务器连接失败，请确认后端服务已启动"
            is SocketTimeoutException -> "连接超时，请检查网络后重试"
            is IOException -> "网络异常，请检查网络后重试"
            else -> "登录失败，请稍后重试"
        }
    }
}
