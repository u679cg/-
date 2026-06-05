package com.example.kpappercutting.data

import android.content.Context
import android.content.SharedPreferences
import com.example.kpappercutting.data.model.UserProfile
import com.google.gson.Gson

class PrefsHelper(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    // 保存用户信息
    fun saveUser(user: UserProfile) {
        val json = gson.toJson(user)
        prefs.edit().putString("current_user", json).apply()
    }

    fun saveToken(token: String) {
        prefs.edit().putString("auth_token", token).apply()
    }

    // 获取用户信息
    fun getUser(): UserProfile? {
        val json = prefs.getString("current_user", null) ?: return null
        return try {
            gson.fromJson(json, UserProfile::class.java)
        } catch (e: Exception) {
            null
        }
    }

    fun getToken(): String? {
        return prefs.getString("auth_token", null)?.takeIf { it.isNotBlank() }
    }

    // 退出登录时清除
    fun clear() {
        prefs.edit().clear().apply()
    }
}
