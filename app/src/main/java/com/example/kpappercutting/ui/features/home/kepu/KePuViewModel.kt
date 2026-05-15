package com.example.kpappercutting.ui.features.home.kepu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.model.KnowledgeResponse
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

class KePuViewModel : ViewModel() {
    private val api = ApiService.create()

    // 统一使用 KnowledgeResponse，确保与 Screen.kt 对应
    var knowledgeList = mutableStateListOf<KnowledgeResponse>()
    var isLoading by mutableStateOf(false)

    fun fetchKnowledge(userId: Long) {
        viewModelScope.launch {
            isLoading = true
            try {
                val res = api.getKnowledgeList(userId)
                if (res.isSuccessful) {
                    knowledgeList.clear()
                    knowledgeList.addAll(res.body() ?: emptyList())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    fun markRead(userId: Long, kId: Long, index: Int) {
        viewModelScope.launch {
            try {
                // 确保 index 在范围内
                if (index in knowledgeList.indices) {
                    knowledgeList[index] = knowledgeList[index].copy(isRead = true)
                    api.markKnowledgeRead(mapOf("userId" to userId, "knowledgeId" to kId))
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}