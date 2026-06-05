package com.example.kpappercutting.data

import android.content.Context
import com.example.kpappercutting.data.model.UserProfile
import com.google.gson.Gson

class PrefsHelper(context: Context) {
    private val appContext = context.applicationContext
    private val securePrefs = SecureKeyValueStore(appContext, "secure_user_prefs")
    private val legacyPrefs = appContext.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    init {
        migrateLegacyPrefs()
    }

    // 保存用户信息
    fun saveUser(user: UserProfile) {
        val json = gson.toJson(user)
        securePrefs.putString("current_user", json)
    }

    fun saveToken(token: String) {
        securePrefs.putString("auth_token", token)
    }

    // 获取用户信息
    fun getUser(): UserProfile? {
        val json = securePrefs.getString("current_user") ?: return null
        return try {
            gson.fromJson(json, UserProfile::class.java)
        } catch (e: Exception) {
            securePrefs.remove("current_user")
            null
        }
    }

    fun getToken(): String? {
        return securePrefs.getString("auth_token")?.takeIf { it.isNotBlank() }
    }

    // 退出登录时清除
    fun clear() {
        securePrefs.clear()
        legacyPrefs.edit().clear().apply()
    }

    private fun migrateLegacyPrefs() {
        val legacyUser = legacyPrefs.getString("current_user", null)
        val legacyToken = legacyPrefs.getString("auth_token", null)
        if (!legacyUser.isNullOrBlank() && securePrefs.getString("current_user").isNullOrBlank()) {
            securePrefs.putString("current_user", legacyUser)
        }
        if (!legacyToken.isNullOrBlank() && securePrefs.getString("auth_token").isNullOrBlank()) {
            securePrefs.putString("auth_token", legacyToken)
        }
        if (!legacyUser.isNullOrBlank() || !legacyToken.isNullOrBlank()) {
            legacyPrefs.edit()
                .remove("current_user")
                .remove("auth_token")
                .apply()
        }
    }
}
