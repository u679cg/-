package com.example.kpappercutting.data.repository

import com.example.kpappercutting.data.model.HomeKnowledgeResponse
import com.example.kpappercutting.data.model.KnowledgeItem
import com.example.kpappercutting.data.network.ApiService

class KnowledgeRepository(private val apiService: ApiService = ApiService.create()) {

    // 【修改点】获取主页数据及统计
    suspend fun fetchHomeKnowledge(userId: Long): HomeKnowledgeResponse? {
        return try {
            val response = apiService.getHomeKnowledge(userId)
            if (response.isSuccessful) response.body() else null
        } catch (e: Exception) {
            null
        }
    }

    // 【修改点】获取收集页的数据列表
    suspend fun fetchCollections(userId: Long): List<KnowledgeItem>? {
        return try {
            val response = apiService.getKnowledgeCollections(userId)
            if (response.isSuccessful) response.body().orEmpty() else null
        } catch (e: Exception) {
            null
        }
    }

    // 【修改点】收集动作
    suspend fun collect(userId: Long, knowledgeId: Long): Boolean {
        return try {
            val response = apiService.collectKnowledge(
                mapOf(
                    "userId" to userId,
                    "knowledgeId" to knowledgeId
                )
            )
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }
}