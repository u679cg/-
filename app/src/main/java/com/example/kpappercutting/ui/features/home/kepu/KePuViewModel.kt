package com.example.kpappercutting.ui.features.home.kepu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.HomeKnowledgeResponse
import com.example.kpappercutting.data.model.KnowledgeItem
import com.example.kpappercutting.data.model.KnowledgeSubmissionItem
import com.example.kpappercutting.data.model.KnowledgeSubmissionRequest
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.data.repository.KnowledgeRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class KePuUiState(
    val isLoadingKnowledge: Boolean = false,
    val isLoadingCollections: Boolean = false,
    val isSubmitting: Boolean = false,
    val totalCount: Int = 0,
    val readCount: Int = 0,
    val todayReadCount: Int = 0,
    val dailyLimit: Int = 5,
    val canOpenMore: Boolean = true,
    val categories: List<String> = DefaultKnowledgeCategories,
    val collectError: String? = null
)

class KePuViewModel(
    private val repository: KnowledgeRepository = KnowledgeRepository(),
    private val apiService: ApiService = ApiService.create()
) : ViewModel() {
    val knowledgeList = mutableStateListOf<KnowledgeItem>()
    val collectionList = mutableStateListOf<KnowledgeItem>()
    val submissionList = mutableStateListOf<KnowledgeSubmissionItem>()
    private var knowledgeLoadJob: Job? = null

    var uiState by mutableStateOf(KePuUiState())
        private set

    fun refreshKnowledge() {
        val userId = UserSession.currentUser?.id ?: return
        if (UserSession.authToken.isNullOrBlank()) return
        knowledgeLoadJob?.cancel()
        knowledgeLoadJob = viewModelScope.launch {
            uiState = uiState.copy(isLoadingKnowledge = true, collectError = null)

            val response = fetchHomeKnowledgeWithRetry(userId)
            if (response != null) {
                knowledgeList.clear()
                knowledgeList.addAll(response.items)
                uiState = uiState.copy(
                    totalCount = response.totalCount,
                    readCount = response.readCount,
                    todayReadCount = response.todayReadCount,
                    dailyLimit = response.dailyLimit,
                    canOpenMore = response.canOpenMore,
                    categories = response.categories.ifEmpty { DefaultKnowledgeCategories }
                )
            } else {
                uiState = uiState.copy(
                    collectError = if (knowledgeList.isEmpty()) "科普内容加载失败" else null
                )
            }

            uiState = uiState.copy(isLoadingKnowledge = false)
        }
    }

    private suspend fun fetchHomeKnowledgeWithRetry(userId: Long): HomeKnowledgeResponse? {
        repeat(3) { attempt ->
            repository.fetchHomeKnowledge(userId)?.let { return it }
            if (attempt < 2) delay(350L)
        }
        return null
    }

    fun refreshCollections() {
        val userId = UserSession.currentUser?.id ?: return
        if (UserSession.authToken.isNullOrBlank()) return
        viewModelScope.launch {
            uiState = uiState.copy(isLoadingCollections = true, collectError = null)
            val page = repository.fetchCollectionPage(userId)
            if (page != null) {
                collectionList.clear()
                collectionList.addAll(page.collections)
                submissionList.clear()
                submissionList.addAll(page.submissions)
                uiState = uiState.copy(readCount = page.collections.size)
            } else {
                uiState = uiState.copy(collectError = "收集列表加载失败")
            }
            uiState = uiState.copy(isLoadingCollections = false)
        }
    }

    fun openKnowledge(item: KnowledgeItem, onOpened: () -> Unit) {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            val response = repository.open(userId, item.id)
            if (response?.success == true) {
                val index = knowledgeList.indexOfFirst { it.id == item.id }
                if (index >= 0) {
                    knowledgeList[index] = knowledgeList[index].copy(isOpened = true)
                }
                uiState = uiState.copy(
                    todayReadCount = response.todayReadCount,
                    dailyLimit = response.dailyLimit,
                    canOpenMore = response.canOpenMore,
                    collectError = null
                )
                onOpened()
            } else {
                onOpened()
            }
        }
    }

    fun answerKnowledge(item: KnowledgeItem, answer: String, onResult: (Boolean, String) -> Unit) {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            val response = repository.answer(userId, item.id, answer)
            if (response != null) {
                val index = knowledgeList.indexOfFirst { it.id == item.id }
                if (index >= 0 && response.success && response.correct) {
                    knowledgeList[index] = knowledgeList[index].copy(isAnsweredCorrect = true)
                }
                val message = when {
                    response.explanation.isNotBlank() -> response.explanation
                    response.message.isNotBlank() -> response.message
                    else -> "答题提交失败，请稍后再试"
                }
                onResult(response.success && response.correct, message)
            } else {
                onResult(false, "答题提交失败，请稍后再试")
            }
        }
    }

    fun collectKnowledge(item: KnowledgeItem, onDone: (Boolean) -> Unit) {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            val success = repository.collect(userId, item.id)
            if (success) {
                val index = knowledgeList.indexOfFirst { it.id == item.id }
                if (index >= 0 && !knowledgeList[index].isCollected) {
                    knowledgeList[index] = knowledgeList[index].copy(isRead = true, isCollected = true)
                    uiState = uiState.copy(readCount = uiState.readCount + 1, collectError = null)
                }
                refreshCollections()
                refreshKnowledge()
            } else {
                uiState = uiState.copy(collectError = "答对题目后才能收集")
            }
            onDone(success)
        }
    }

    fun deleteSubmission(item: KnowledgeSubmissionItem, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val success = repository.deleteSubmission(item.id)
            if (success) {
                submissionList.removeAll { it.id == item.id }
                onDone(true, if (item.status == "ADOPTED") "已从制作栏删除，官方采纳内容保留" else "投稿已删除")
            } else {
                onDone(false, "删除失败，请稍后再试")
            }
        }
    }

    fun submitKnowledge(
        context: Context,
        category: String,
        title: String,
        content: String,
        questionType: String,
        questionText: String,
        optionsJson: String,
        answer: String,
        answerExplanation: String,
        imageUris: List<Uri>,
        onDone: (Boolean, String) -> Unit
    ) {
        val userId = UserSession.currentUser?.id
        if (userId == null) {
            onDone(false, "请先登录")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isSubmitting = true, collectError = null)
            try {
                val uploadedImageUrls = mutableListOf<String>()
                imageUris.take(9).forEach { uri ->
                    val file = uriToKnowledgeImageFile(context, uri)
                    val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("image", file.name, requestFile)
                    val uploadRes = apiService.uploadPostImage(body)
                    if (uploadRes.isSuccessful) {
                        uploadRes.body()?.get("url")?.let(uploadedImageUrls::add)
                    }
                }
                val request = KnowledgeSubmissionRequest(
                    userId = userId,
                    category = category,
                    title = title,
                    content = content,
                    questionType = questionType,
                    questionText = questionText,
                    optionsJson = optionsJson,
                    answer = answer,
                    answerExplanation = answerExplanation,
                    imageUrls = uploadedImageUrls.joinToString(",")
                )
                val submission = repository.submitKnowledge(request)
                if (submission != null) {
                    submissionList.add(0, submission)
                    onDone(true, "提交成功，等待官方审核采纳")
                } else {
                    onDone(false, "提交失败，请检查内容")
                }
            } catch (e: Exception) {
                onDone(false, "连接服务器失败")
                e.printStackTrace()
            } finally {
                uiState = uiState.copy(isSubmitting = false)
            }
        }
    }

    fun clearError() {
        uiState = uiState.copy(collectError = null)
    }
}

val DefaultKnowledgeCategories = listOf(
    "定义",
    "历史",
    "技艺",
    "信仰",
    "风格",
    "民俗",
    "符号",
    "民族",
    "传承",
    "现代"
)

private fun uriToKnowledgeImageFile(context: Context, uri: Uri): File {
    val file = File(context.cacheDir, "temp_knowledge_image_${UUID.randomUUID()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        val sourceBitmap = BitmapFactory.decodeStream(input) ?: return@use
        val whiteBackgroundBitmap = Bitmap.createBitmap(
            sourceBitmap.width,
            sourceBitmap.height,
            Bitmap.Config.ARGB_8888
        )
        Canvas(whiteBackgroundBitmap).apply {
            drawColor(AndroidColor.WHITE)
            drawBitmap(sourceBitmap, 0f, 0f, null)
        }
        FileOutputStream(file).use { output ->
            whiteBackgroundBitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
        }
        sourceBitmap.recycle()
        whiteBackgroundBitmap.recycle()
    }
    return file
}
