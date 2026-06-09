package com.example.kpappercutting.ui.features.login

import org.json.JSONObject

fun extractServerMessage(errorBody: String?): String? {
    val raw = errorBody?.trim().orEmpty()
    if (raw.isBlank()) return null

    return try {
        JSONObject(raw).optString("message").takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        raw.takeIf { it.length <= 80 }
    }
}
