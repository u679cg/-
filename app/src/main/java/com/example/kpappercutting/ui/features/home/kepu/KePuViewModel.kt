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
    val collectError: String? = null
)

class KePuViewModel(
    private val repository: KnowledgeRepository = KnowledgeRepository()
) : ViewModel() {
    val knowledgeList = mutableStateListOf<KnowledgeItem>()

    var uiState by mutableStateOf(KePuUiState())
        private set

    init {
        refreshKnowledge()
    }

    fun refreshKnowledge() {
        val userId = UserSession.currentUser?.id
        viewModelScope.launch {
            uiState = uiState.copy(
                isLoadingKnowledge = true,
                isLoadingCollections = userId != null,
                collectError = null
            )

            val items = repository.fetchKnowledgeItems()
            val collectedIds = userId?.let { repository.fetchCollectedIds(it) }
            if (items != null) {
                val collectedIdSet = collectedIds?.toSet().orEmpty()
                knowledgeList.clear()
                knowledgeList.addAll(items.map { it.copy(isRead = it.id in collectedIdSet) })
                if (userId != null && collectedIds == null) {
                    uiState = uiState.copy(collectError = "收集列表加载失败")
                }
            } else {
                uiState = uiState.copy(collectError = "科普内容加载失败")
            }

            uiState = uiState.copy(
                isLoadingKnowledge = false,
                isLoadingCollections = false
            )
        }
    }

    fun refreshCollections() {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isLoadingCollections = true, collectError = null)
            val collectedIds = repository.fetchCollectedIds(userId)
            if (collectedIds != null) {
                applyCollectedIds(collectedIds.toSet())
            } else {
                uiState = uiState.copy(collectError = "收集列表加载失败")
            }
            uiState = uiState.copy(isLoadingCollections = false)
        }
    }

    fun markReadAndCollect(item: KnowledgeItem) {
        val index = knowledgeList.indexOfFirst { it.id == item.id }
        if (index >= 0 && !knowledgeList[index].isRead) {
            knowledgeList[index] = knowledgeList[index].copy(isRead = true)
        }

        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            val success = repository.collect(userId, item.id)
            if (!success) {
                uiState = uiState.copy(collectError = "收集同步失败")
            }
        }
    }

    private fun applyCollectedIds(collectedIds: Set<Int>) {
        knowledgeList.indices.forEach { index ->
            val item = knowledgeList[index]
            knowledgeList[index] = item.copy(isRead = item.id in collectedIds)
        }
    }
}
