package com.example.kpappercutting.ui.features.home.kepu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.KnowledgeItem
import com.example.kpappercutting.data.repository.KnowledgeRepository
import kotlinx.coroutines.launch

data class KePuUiState(
    val isLoadingKnowledge: Boolean = false,
    val isLoadingCollections: Boolean = false,
    val totalCount: Int = 0, // 【新增】总知识数
    val readCount: Int = 0,  // 【新增】已收集数
    val collectError: String? = null
)

class KePuViewModel(
    private val repository: KnowledgeRepository = KnowledgeRepository()
) : ViewModel() {
    // 【修改点】分离两个列表
    val knowledgeList = mutableStateListOf<KnowledgeItem>()
    val collectionList = mutableStateListOf<KnowledgeItem>()

    var uiState by mutableStateOf(KePuUiState())
        private set

    init {
        refreshKnowledge()
    }

    fun refreshKnowledge() {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isLoadingKnowledge = true, collectError = null)

            val response = repository.fetchHomeKnowledge(userId)
            if (response != null) {
                knowledgeList.clear()
                knowledgeList.addAll(response.items)
                uiState = uiState.copy(
                    totalCount = response.totalCount,
                    readCount = response.readCount
                )
            } else {
                uiState = uiState.copy(collectError = "科普内容加载失败")
            }

            uiState = uiState.copy(isLoadingKnowledge = false)
        }
    }

    fun refreshCollections() {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isLoadingCollections = true, collectError = null)
            val items = repository.fetchCollections(userId)
            if (items != null) {
                collectionList.clear()
                collectionList.addAll(items)
            } else {
                uiState = uiState.copy(collectError = "收集列表加载失败")
            }
            uiState = uiState.copy(isLoadingCollections = false)
        }
    }

    fun markReadAndCollect(item: KnowledgeItem) {
        val index = knowledgeList.indexOfFirst { it.id == item.id }
        if (index >= 0 && !knowledgeList[index].isRead) {
            // 本地立马变灰，并让进度条数字+1
            knowledgeList[index] = knowledgeList[index].copy(isRead = true)
            uiState = uiState.copy(readCount = uiState.readCount + 1)
        }

        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            val success = repository.collect(userId, item.id)
            if (!success) {
                uiState = uiState.copy(collectError = "收集同步失败")
            }
        }
    }
}