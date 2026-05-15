package com.example.kpappercutting.data.repository

import com.example.kpappercutting.data.model.KnowledgeItem
import com.example.kpappercutting.data.network.ApiService

class KnowledgeRepository(private val apiService: ApiService = ApiService.create()) {
    suspend fun fetchKnowledgeItems(): List<KnowledgeItem>? {
        return try {
            val response = apiService.getKnowledgeItems()
            if (response.isSuccessful) response.body().orEmpty() else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetchCollectedIds(userId: Long): List<Int>? {
        return try {
            val response = apiService.getKnowledgeCollections(userId)
            if (response.isSuccessful) response.body().orEmpty() else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun collect(userId: Long, knowledgeId: Int): Boolean {
        return try {
            val response = apiService.collectKnowledge(
                mapOf(
                    "userId" to userId,
                    "knowledgeId" to knowledgeId.toLong()
                )
            )
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }
}
