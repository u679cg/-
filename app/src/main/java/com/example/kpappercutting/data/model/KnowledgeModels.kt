package com.example.kpappercutting.data.model

data class KnowledgeItem(
    val id: Long = 0L,
    val category: String = "定义",
    val title: String = "",
    val content: String = "",
    val questionType: String = "TRUE_FALSE",
    val questionText: String = "",
    val optionsJson: String = "",
    val answer: String = "",
    val answerExplanation: String = "",
    val imageUrls: String = "",
    val isRead: Boolean = false,
    val isOpened: Boolean = false,
    val isCollected: Boolean = false,
    val isAnsweredCorrect: Boolean = false
)

data class HomeKnowledgeResponse(
    val totalCount: Int,
    val readCount: Int,
    val todayReadCount: Int = 0,
    val dailyLimit: Int = 5,
    val canOpenMore: Boolean = true,
    val categories: List<String> = emptyList(),
    val items: List<KnowledgeItem>
)

data class KnowledgeCollectionPageResponse(
    val collections: List<KnowledgeItem> = emptyList(),
    val submissions: List<KnowledgeSubmissionItem> = emptyList()
)

data class KnowledgeOpenResponse(
    val success: Boolean = false,
    val message: String = "",
    val todayReadCount: Int = 0,
    val dailyLimit: Int = 5,
    val canOpenMore: Boolean = true
)

data class KnowledgeAnswerResponse(
    val success: Boolean = true,
    val message: String = "",
    val correct: Boolean = false,
    val explanation: String = "",
    val eligibleToCollect: Boolean = false
)

data class KnowledgeAnswerSubmitRequest(
    val userId: Long,
    val knowledgeId: Long,
    val answer: String
)

data class KnowledgeSubmissionItem(
    val id: Long = 0L,
    val userId: Long = 0L,
    val category: String = "定义",
    val title: String = "",
    val content: String = "",
    val questionType: String = "TRUE_FALSE",
    val questionText: String = "",
    val optionsJson: String = "",
    val answer: String = "",
    val answerExplanation: String = "",
    val imageUrls: String = "",
    val status: String = "PENDING",
    val reviewNote: String = "",
    val createTime: String = "",
    val reviewTime: String? = null
)

data class KnowledgeSubmissionRequest(
    val userId: Long?,
    val category: String,
    val title: String,
    val content: String,
    val questionType: String,
    val questionText: String,
    val optionsJson: String,
    val answer: String,
    val answerExplanation: String,
    val imageUrls: String
)
