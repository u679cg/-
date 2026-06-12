package com.example.kpappercutting.ui.features.login

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.PrefsHelper
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.RegisterRequest
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class RegisterViewModel : ViewModel() {
    private val apiService = ApiService.create()

    fun register(context: Context, user: String, pass: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val username = user.trim()
            val accountRegex = Regex("^[a-zA-Z0-9]+$")
            if (username.isBlank()) {
                onError("请输入账号")
                return@launch
            }
            if (pass.isBlank()) {
                onError("请输入密码")
                return@launch
            }
            if (username.length !in 4..16 || !username.matches(accountRegex)) {
                onError("账号需为 4-16 位数字或英文")
                return@launch
            }
            if (pass.length !in 6..18 || !pass.matches(accountRegex)) {
                onError("密码需为 6-18 位数字或英文")
                return@launch
            }

            try {
                val response = apiService.register(RegisterRequest(username = username, password = pass))

                if (response.isSuccessful) {
                    val authResponse = response.body()
                    val savedUser = authResponse?.user
                    val token = authResponse?.token
                    if (savedUser == null || token.isNullOrBlank()) {
                        onError("注册失败，服务器返回信息不完整")
                        return@launch
                    }

                    // 1. 存入内存
                    UserSession.authToken = token
                    UserSession.currentUser = savedUser

                    // 2. 存入磁盘（持久化）
                    val prefsHelper = PrefsHelper(context)
                    prefsHelper.saveToken(token)
                    prefsHelper.saveUser(savedUser)

                    onSuccess()
                } else {
                    onError(registerErrorMessage(response.code(), response.errorBody()?.string()))
                }
            } catch (e: Exception) {
                onError(networkErrorMessage(e))
                e.printStackTrace()
            }
        }
    }

    private fun registerErrorMessage(code: Int, errorBody: String?): String {
        val serverMessage = extractServerMessage(errorBody)
        return when (code) {
            400 -> serverMessage ?: "账号已存在或格式不正确"
            in 500..599 -> "服务器暂时不可用，请稍后再试"
            else -> serverMessage ?: "注册失败，请稍后重试"
        }
    }

    private fun networkErrorMessage(error: Throwable): String {
        return when (error) {
            is UnknownHostException -> "无法连接服务器，请检查网络或服务器地址"
            is ConnectException -> "服务器连接失败，请确认后端服务已启动"
            is SocketTimeoutException -> "连接超时，请检查网络后重试"
            is IOException -> "网络异常，请检查网络后重试"
            else -> "注册失败，请稍后重试"
        }
    }
}
