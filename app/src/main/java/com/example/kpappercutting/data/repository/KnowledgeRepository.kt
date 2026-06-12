package com.example.kpappercutting.data.repository

import com.example.kpappercutting.data.model.HomeKnowledgeResponse
import com.example.kpappercutting.data.model.KnowledgeAnswerResponse
import com.example.kpappercutting.data.model.KnowledgeAnswerSubmitRequest
import com.example.kpappercutting.data.model.KnowledgeCollectionPageResponse
import com.example.kpappercutting.data.model.KnowledgeOpenResponse
import com.example.kpappercutting.data.model.KnowledgeSubmissionItem
import com.example.kpappercutting.data.model.KnowledgeSubmissionRequest
import com.example.kpappercutting.data.network.ApiService
import com.google.gson.Gson

class KnowledgeRepository(private val apiService: ApiService = ApiService.create()) {
    private val gson = Gson()

    suspend fun fetchHomeKnowledge(userId: Long): HomeKnowledgeResponse? {
        return try {
            val response = apiService.getHomeKnowledge(userId)
            if (response.isSuccessful) response.body() else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetchCollectionPage(userId: Long): KnowledgeCollectionPageResponse? {
        return try {
            val response = apiService.getKnowledgeCollections(userId)
            if (response.isSuccessful) response.body() else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun open(userId: Long, knowledgeId: Long): KnowledgeOpenResponse? {
        return try {
            val response = apiService.openKnowledge(mapOf("userId" to userId, "knowledgeId" to knowledgeId))
            response.body() ?: if (response.code() == 429) {
                KnowledgeOpenResponse(
                    success = false,
                    message = "今日已完成5个科普打卡，明天再来",
                    canOpenMore = false
                )
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun answer(userId: Long, knowledgeId: Long, answer: String): KnowledgeAnswerResponse? {
        return try {
            val response = apiService.answerKnowledge(
                KnowledgeAnswerSubmitRequest(
                    userId = userId,
                    knowledgeId = knowledgeId,
                    answer = answer
                )
            )
            if (response.isSuccessful) {
                response.body()
            } else {
                parseKnowledgeAnswerError(response.errorBody()?.string(), response.code())
            }
        } catch (e: Exception) {
            KnowledgeAnswerResponse(
                success = false,
                message = e.message?.takeIf { it.isNotBlank() } ?: "答题提交失败，请检查后端是否已部署新版接口"
            )
        }
    }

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

    suspend fun submitKnowledge(request: KnowledgeSubmissionRequest): KnowledgeSubmissionItem? {
        return try {
            val response = apiService.createKnowledgeSubmission(request)
            if (response.isSuccessful) response.body() else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteSubmission(submissionId: Long): Boolean {
        return try {
            apiService.deleteKnowledgeSubmission(submissionId).isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    private fun parseKnowledgeAnswerError(rawError: String?, code: Int): KnowledgeAnswerResponse {
        if (!rawError.isNullOrBlank()) {
            runCatching {
                gson.fromJson(rawError, KnowledgeAnswerResponse::class.java)
            }.getOrNull()?.let { parsed ->
                return parsed.copy(success = false, message = parsed.message.ifBlank { "答题提交失败: HTTP $code" })
            }
        }
        return KnowledgeAnswerResponse(success = false, message = "答题提交失败: HTTP $code")
    }
}
