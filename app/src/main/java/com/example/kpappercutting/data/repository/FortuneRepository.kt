package com.example.kpappercutting.data.repository

import com.example.kpappercutting.data.model.FortuneHomeResponse
import com.example.kpappercutting.data.network.ApiService

class FortuneRepository(private val apiService: ApiService = ApiService.create()) {
    suspend fun getTodayFortune(userId: Long?): FortuneHomeResponse? {
        val response = apiService.getTodayFortune(userId)
        return if (response.isSuccessful) response.body() else null
    }

    suspend fun collectFortune(userId: Long, fortuneCardId: Long): Boolean {
        val response = apiService.collectFortune(
            mapOf(
                "userId" to userId,
                "fortuneCardId" to fortuneCardId
            )
        )
        return response.isSuccessful
    }
}
