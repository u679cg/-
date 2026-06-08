// 该文件用于承载社区页的状态与业务逻辑，负责标签切换和后续动态流数据加载。

package com.example.kpappercutting.ui.features.community

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.Comment
import com.example.kpappercutting.data.model.CreateCommentRequest
import com.example.kpappercutting.data.model.CreateCommentReportRequest
import com.example.kpappercutting.data.model.CreatePostRequest
import com.example.kpappercutting.data.model.CreatePostReportRequest
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.data.repository.CommunityRepositoryImpl
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class CommunityViewModel : ViewModel() {
    private val apiService = ApiService.create()
    private val repository = CommunityRepositoryImpl(apiService)

    var uiState by mutableStateOf(CommunityUiState())
        private set

    var dataVersion by mutableIntStateOf(0)
        private set

    // 【新增】：持久化滚动状态。它在 ViewModel 销毁前会一直保留滚动位置
    val listState = LazyListState()

    init {
        refreshPostCategories()
        loadInitialPosts()
    }

    fun refreshPostCategories() {
        viewModelScope.launch {
            try {
                val res = apiService.getPostCategories()
                if (res.isSuccessful) {
                    val categories = res.body().orEmpty().filter { it.isNotBlank() }
                    if (categories.isNotEmpty()) {
                        uiState = uiState.copy(categoryOptions = categories)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun loadInitialPosts() {
        if (uiState.isInitialLoading) return
        viewModelScope.launch {
            uiState = uiState.copy(
                isInitialLoading = true,
                errorMessage = null,
                loadMoreError = null,
                nextPage = 0,
                hasMore = true
            )
            try {
                val page = repository.fetchPosts(UserSession.currentUser?.id, page = 0, size = POST_PAGE_SIZE)
                if (page != null) {
                    replacePosts(page.items, page.hasMore)
                } else {
                    uiState = uiState.copy(errorMessage = "动态加载失败，请检查网络后重试")
                }
            } finally {
                uiState = uiState.copy(isInitialLoading = false)
            }
        }
    }

    fun refreshPosts() {
        if (uiState.isRefreshing || uiState.isInitialLoading) return
        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, errorMessage = null, loadMoreError = null)
            try {
                val page = repository.fetchPosts(UserSession.currentUser?.id, page = 0, size = POST_PAGE_SIZE)
                if (page != null) {
                    replacePosts(page.items, page.hasMore)
                } else if (uiState.postList.isEmpty()) {
                    uiState = uiState.copy(errorMessage = "动态刷新失败，请检查网络后重试")
                }
            } finally {
                uiState = uiState.copy(isRefreshing = false)
            }
        }
    }

    fun loadMorePosts() {
        if (
            uiState.isInitialLoading ||
            uiState.isRefreshing ||
            uiState.isLoadingMore ||
            !uiState.hasMore
        ) return

        viewModelScope.launch {
            uiState = uiState.copy(isLoadingMore = true, loadMoreError = null)
            try {
                val page = repository.fetchPosts(
                    viewerId = UserSession.currentUser?.id,
                    page = uiState.nextPage,
                    size = POST_PAGE_SIZE
                )
                if (page != null) {
                    val mergedPosts = (uiState.postList + page.items).distinctBy { it.id }
                    uiState = uiState.copy(
                        postList = mergedPosts,
                        postOverrides = uiState.postOverrides.filterKeys { id -> mergedPosts.any { it.id == id } },
                        hasMore = page.hasMore,
                        nextPage = page.page + 1
                    )
                    dataVersion++
                } else {
                    uiState = uiState.copy(loadMoreError = "加载更多失败")
                }
            } finally {
                uiState = uiState.copy(isLoadingMore = false)
            }
        }
    }

    private fun replacePosts(posts: List<Post>, hasMore: Boolean) {
        val refreshedPostIds = posts.map { it.id }.toSet()
        uiState = uiState.copy(
            postList = posts,
            postOverrides = uiState.postOverrides.filterKeys { it !in refreshedPostIds },
            hasMore = hasMore,
            nextPage = 1,
            errorMessage = null,
            loadMoreError = null
        )
        dataVersion++
    }

    fun resolvePost(post: Post): Post {
        return uiState.postOverrides[post.id]
            ?: uiState.postList.find { it.id == post.id }
            ?: post
    }

    // 发布动态逻辑
    fun publishPost(
        context: Context,
        content: String,
        title: String = content.take(20).ifBlank { "剪纸动态" },
        categories: List<String>,
        imageUris: List<Uri>,
        draftUri: Uri? = null,
        showLocation: Boolean,
        locationName: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                if (imageUris.isEmpty()) {
                    onError("请先添加作品图片")
                    return@launch
                }

                val uploadedImageUrls = mutableListOf<String>()

                // 1. 如果有图片，逐张上传图片
                imageUris.take(9).forEach { uri ->
                    val file = uriToPostImageFile(context, uri)
                    val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("image", file.name, requestFile)
                    val uploadRes = apiService.uploadPostImage(body)
                    if (uploadRes.isSuccessful) {
                        uploadRes.body()?.get("url")?.let { uploadedImageUrls.add(it) }
                    }
                }
                val imageUrls = uploadedImageUrls.joinToString(",")

                val uploadedDraftUrl = draftUri?.let { uri ->
                    val file = uriToDraftZipFile(context, uri)
                    val requestFile = file.asRequestBody("application/zip".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("draft", file.name, requestFile)
                    val uploadRes = apiService.uploadPostDraft(body)
                    if (!uploadRes.isSuccessful) {
                        throw IllegalStateException("草稿上传失败: ${uploadRes.code()}")
                    }
                    uploadRes.body()?.get("url")
                        ?: throw IllegalStateException("服务器未返回草稿地址")
                }

                // 2. 提交动态数据
                val request = CreatePostRequest(
                    userId = UserSession.currentUser?.id,
                    title = title.trim(),
                    content = content,
                    category = categories.joinToString(","),
                    imageUrl = uploadedImageUrls.firstOrNull(),
                    imageUrls = imageUrls,
                    showLocation = showLocation && locationName.isNotBlank(),
                    locationName = if (showLocation) locationName else "",
                    shareType = if (uploadedDraftUrl != null) "DRAFT" else "RESULT",
                    draftUrl = uploadedDraftUrl
                )

                val res = apiService.createPost(request)

                if (res.isSuccessful) {
                    refreshPosts()
                    onSuccess()
                } else {
                    onError("发布失败: ${res.code()}")
                }
            } catch (e: Exception) {
                onError(e.message ?: "连接服务器失败，请检查网络")
                e.printStackTrace() // 在 Logcat 查看详细错误
            }
        }
    }

    fun toggleLike(post: Post) {
        val userId = UserSession.currentUser?.id ?: return
        val postId = post.id
        val currentPost = resolvePost(post)
        val optimisticPost = currentPost.copy(
            isLiked = !currentPost.isLiked,
            likeCount = if (currentPost.isLiked) {
                (currentPost.likeCount - 1).coerceAtLeast(0)
            } else {
                currentPost.likeCount + 1
            }
        )
        applyPostUpdate(postId, optimisticPost)

        viewModelScope.launch {
            try {
                val res = apiService.toggleLike(mapOf("userId" to userId, "postId" to postId))
                if (res.isSuccessful) {
                    // 本地快速更新 UI 状态，不重新拉取全量数据，体验更好
                    val isNowLiked = res.body()?.get("status") == "liked"
                    val newCount = (res.body()?.get("count") as? Number)?.toInt() ?: optimisticPost.likeCount
                    val updatedPost = optimisticPost.copy(
                        isLiked = isNowLiked,
                        likeCount = newCount
                    )

                    applyPostUpdate(postId, updatedPost)
                } else {
                    applyPostUpdate(postId, currentPost)
                }
            } catch (e: Exception) {
                applyPostUpdate(postId, currentPost)
                e.printStackTrace()
            }
        }
    }

    private fun applyPostUpdate(postId: Long, updatedPost: Post) {
        uiState = uiState.copy(
            postList = uiState.postList.map { post ->
                if (post.id == postId) updatedPost else post
            },
            postOverrides = uiState.postOverrides + (postId to updatedPost)
        )
        dataVersion++
    }


    // 当前详情页展示的评论列表
    var currentComments = mutableStateListOf<Comment>()
        private set

    var loadedCommentsPostId by mutableStateOf<Long?>(null)
        private set

    var replyTarget by mutableStateOf<CommentReplyTarget?>(null)
        private set

    fun loadComments(postId: Long) {
        viewModelScope.launch {
            val res = apiService.getComments(postId, UserSession.currentUser?.id)
            if (res.isSuccessful) {
                currentComments.clear()
                res.body()?.let { currentComments.addAll(it) }
                loadedCommentsPostId = postId
            }
        }
    }

    fun startReply(comment: Comment) {
        replyTarget = CommentReplyTarget(
            commentId = comment.id,
            parentCommentId = comment.parentId ?: comment.id,
            nickname = comment.author.nickname
        )
    }

    fun clearReplyTarget() {
        replyTarget = null
    }

    fun addComment(
        postId: Long,
        content: String,
        parentCommentId: Long? = null,
        replyToCommentId: Long? = null,
        onSuccess: () -> Unit
    ) {
        val userId = UserSession.currentUser?.id ?: run {
            Log.e("Comment", "用户未登录")
            return
        }

        viewModelScope.launch {
            try {
                val request = CreateCommentRequest(
                    postId = postId,
                    userId = userId,
                    content = content,
                    parentCommentId = parentCommentId,
                    replyToCommentId = replyToCommentId
                )

                val res = apiService.createComment(request)

                if (res.isSuccessful) {
                    loadComments(postId)
                    refreshPosts() // 刷新动态列表以更新评论数
                    clearReplyTarget()
                    onSuccess()
                } else {
                    Log.e("CommentError", "服务器返回错误: ${res.code()}")
                }
            } catch (e: Exception) {
                Log.e("CommentError", "请求异常: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    fun toggleCommentLike(comment: Comment) {
        val index = currentComments.indexOfFirst { it.id == comment.id }
        if (index == -1) return
        val previous = currentComments[index]
        currentComments[index] = previous.copy(
            isLiked = !previous.isLiked,
            likeCount = if (previous.isLiked) {
                (previous.likeCount - 1).coerceAtLeast(0)
            } else {
                previous.likeCount + 1
            }
        )
        viewModelScope.launch {
            try {
                val res = apiService.toggleCommentLike(comment.id)
                if (res.isSuccessful) {
                    val isNowLiked = res.body()?.get("status") == "liked"
                    val newCount = (res.body()?.get("count") as? Number)?.toInt() ?: currentComments[index].likeCount
                    currentComments[index] = currentComments[index].copy(
                        isLiked = isNowLiked,
                        likeCount = newCount
                    )
                } else {
                    currentComments[index] = previous
                }
            } catch (e: Exception) {
                currentComments.indexOfFirst { it.id == comment.id }
                    .takeIf { it >= 0 }
                    ?.let { currentComments[it] = previous }
                e.printStackTrace()
            }
        }
    }

    fun deletePost(postId: Long, onSuccess: () -> Unit) {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            val res = apiService.deletePost(postId, userId)
            if (res.isSuccessful) {
                refreshPosts()
                onSuccess()
            }
        }
    }

    fun reportPost(
        postId: Long,
        reason: String,
        description: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val userId = UserSession.currentUser?.id ?: run {
            onError("请先登录后再举报")
            return
        }

        viewModelScope.launch {
            try {
                val request = CreatePostReportRequest(
                    postId = postId,
                    reporterId = userId,
                    reason = reason,
                    description = description
                )
                val res = apiService.reportPost(request)
                if (res.isSuccessful) {
                    onSuccess()
                } else {
                    onError("举报提交失败: ${res.code()}")
                }
            } catch (e: Exception) {
                onError("连接服务器失败，请稍后再试")
                e.printStackTrace()
            }
        }
    }

    fun reportComment(
        commentId: Long,
        reason: String,
        description: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (UserSession.currentUser?.id == null) {
            onError("请先登录后再举报")
            return
        }

        viewModelScope.launch {
            try {
                val res = apiService.reportComment(
                    CreateCommentReportRequest(
                        commentId = commentId,
                        reason = reason,
                        description = description
                    )
                )
                if (res.isSuccessful) {
                    onSuccess()
                } else {
                    onError("举报提交失败: ${res.code()}")
                }
            } catch (e: Exception) {
                onError("连接服务器失败，请稍后再试")
                e.printStackTrace()
            }
        }
    }

    fun deleteComment(commentId: Long, postId: Long) {
        val userId = UserSession.currentUser?.id ?: return
        viewModelScope.launch {
            val res = apiService.deleteComment(commentId, userId)
            if (res.isSuccessful) {
                loadComments(postId)
            }
        }
    }


    fun selectTab(index: Int) { uiState = uiState.copy(selectedTabIndex = index) }
}

private fun uriToPostImageFile(context: Context, uri: Uri): File {
    val file = File(context.cacheDir, "temp_post_image_${UUID.randomUUID()}.jpg")
    val inputStream = if (uri.scheme == "file") {
        uri.path?.let(::File)?.inputStream()
    } else {
        context.contentResolver.openInputStream(uri)
    }
    inputStream?.use { input ->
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

private fun uriToDraftZipFile(context: Context, uri: Uri): File {
    val file = File(context.cacheDir, "temp_post_draft_${UUID.randomUUID()}.zip")
    val inputStream = if (uri.scheme == "file") {
        uri.path?.let(::File)?.inputStream()
    } else {
        context.contentResolver.openInputStream(uri)
    }
    inputStream?.use { input ->
        FileOutputStream(file).use { output ->
            input.copyTo(output)
        }
    } ?: throw IllegalStateException("草稿文件读取失败")
    return file
}

data class CommunityUiState(
    val selectedTabIndex: Int = 0,
    val tabs: List<String> = listOf("动态圈", "云市"),
    val postList: List<Post> = emptyList(),
    val postOverrides: Map<Long, Post> = emptyMap(),
    val categoryOptions: List<String> = DefaultPostCategoryOptions,
    val isInitialLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val loadMoreError: String? = null,
    val hasMore: Boolean = true,
    val nextPage: Int = 0
)

data class CommentReplyTarget(
    val commentId: Long,
    val parentCommentId: Long,
    val nickname: String
)

private const val POST_PAGE_SIZE = 20

val DefaultPostCategoryOptions = listOf(
    "窗花",
    "团花",
    "生肖",
    "人物",
    "动物",
    "植物",
    "节日",
    "传统纹样",
    "AI剪纸",
    "自由创作"
)
