//告诉 Retrofit 框架：我要访问后端的哪个接口（比如 /api/auth/login），传什么数据，回什么数据。
//前端增加网络请求的地方

package com.example.kpappercutting.data.network

import com.example.kpappercutting.data.model.Comment
import com.example.kpappercutting.data.model.AiImageGenerationResponse
import com.example.kpappercutting.data.model.AppVersionInfo
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.AuthResponse
import com.example.kpappercutting.data.model.CreateCommentRequest
import com.example.kpappercutting.data.model.CreateCommentReportRequest
import com.example.kpappercutting.data.model.CreatePostRequest
import com.example.kpappercutting.data.model.CreatePostReportRequest
import com.example.kpappercutting.data.model.CurrentChallengeResponse
import com.example.kpappercutting.data.model.CultureTechniqueVideoDto
import com.example.kpappercutting.data.model.FollowResponse
import com.example.kpappercutting.data.model.FortuneHomeResponse
import com.example.kpappercutting.data.draft.RemoteDraftDto
import com.example.kpappercutting.data.model.HomeKnowledgeResponse
import com.example.kpappercutting.data.model.KnowledgeAnswerResponse
import com.example.kpappercutting.data.model.KnowledgeAnswerSubmitRequest
import com.example.kpappercutting.data.model.KnowledgeCollectionPageResponse
import com.example.kpappercutting.data.model.KnowledgeItem
import com.example.kpappercutting.data.model.KnowledgeOpenResponse
import com.example.kpappercutting.data.model.KnowledgeSubmissionItem
import com.example.kpappercutting.data.model.KnowledgeSubmissionRequest
import com.example.kpappercutting.data.model.LoginRequest
import com.example.kpappercutting.data.model.OfficialInfoItem
import com.example.kpappercutting.data.model.OperationBanner
import com.example.kpappercutting.data.model.InteractionNotification
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.model.PostPageResponse
import com.example.kpappercutting.data.model.RemoteCustomPatternDto
import com.example.kpappercutting.data.model.RegisterRequest
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.data.model.ChangePasswordRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody // 确保引入这个
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

//增加网络请求超时时间时导入
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

interface ApiService {
    @GET("api/app/latest-version")
    suspend fun getLatestAppVersion(): Response<AppVersionInfo>

    @POST("api/auth/login")
    suspend fun login(@Body credentials: LoginRequest): Response<AuthResponse>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @PUT("api/auth/update")
    suspend fun updateProfile(@Body user: UserProfile): Response<UserProfile>

    @Multipart
    @POST("api/auth/upload")
    suspend fun uploadImage(
        @Part("userId") userId: Long,
        // 【修改这里】：使用 RequestBody 传递纯文本，避免 Retrofit 加引号
        @Part("type") type: RequestBody,
        @Part image: MultipartBody.Part
    ): Response<UserProfile>

    //前端网络层 —— 增加请求定义
    @POST("api/auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<Map<String, String>>

    // 动态图片上传
    @Multipart
    @POST("api/posts/upload")
    suspend fun uploadPostImage(@Part image: MultipartBody.Part): Response<Map<String, String>>

    @Multipart
    @POST("api/posts/upload-draft")
    suspend fun uploadPostDraft(@Part draft: MultipartBody.Part): Response<Map<String, String>>

    // 创建动态
    @POST("api/posts/create")
    suspend fun createPost(@Body request: CreatePostRequest): Response<Post>

    // 评论相关接口定义
    @GET("api/comments/post/{postId}")
    suspend fun getComments(
        @Path("postId") postId: Long,
        @Query("viewerId") viewerId: Long?
    ): Response<List<Comment>>

//    @POST("api/comments/create")
//    suspend fun createComment(@Body body: Map<String, Any>): Response<Comment>

    // createComment 方法
    @POST("api/comments/create")
    suspend fun createComment(@Body request: CreateCommentRequest): Response<Any>

    @POST("api/comments/{commentId}/like")
    suspend fun toggleCommentLike(@Path("commentId") commentId: Long): Response<Map<String, Any>>

    @DELETE("api/comments/{commentId}")
    suspend fun deleteComment(@Path("commentId") commentId: Long, @Query("userId") userId: Long): Response<Map<String, Any>>

    @GET("api/notifications")
    suspend fun getNotifications(@Query("userId") userId: Long): Response<List<InteractionNotification>>

    @GET("api/notifications/unread-count")
    suspend fun getUnreadNotificationCount(@Query("userId") userId: Long): Response<Map<String, Long>>

    @POST("api/notifications/mark-read")
    suspend fun markNotificationsRead(@Query("userId") userId: Long): Response<Map<String, Any>>

    // 删除动态
    @DELETE("api/posts/{postId}")
    suspend fun deletePost(@Path("postId") postId: Long, @Query("userId") userId: Long): Response<Map<String, Any>>

    @GET("api/posts/{postId}")
    suspend fun getPostDetail(
        @Path("postId") postId: Long,
        @Query("viewerId") viewerId: Long?
    ): Response<Post>

    @POST("api/reports/posts")
    suspend fun reportPost(@Body request: CreatePostReportRequest): Response<Map<String, Any>>

    @POST("api/reports/comments")
    suspend fun reportComment(@Body request: CreateCommentReportRequest): Response<Map<String, Any>>

    @GET("api/posts/all")
    suspend fun getAllPosts(
        @Query("viewerId") viewerId: Long?,
        @Query("page") page: Int,
        @Query("size") size: Int
    ): Response<PostPageResponse>

    @GET("api/posts/search")
    suspend fun searchPosts(
        @Query("keyword") keyword: String,
        @Query("viewerId") viewerId: Long?,
        @Query("page") page: Int,
        @Query("size") size: Int
    ): Response<PostPageResponse>

    // 【新增】获取个人作品
    @GET("api/posts/user/{userId}")
    suspend fun getUserPosts(
        @Path("userId") userId: Long,
        @Query("viewerId") viewerId: Long?,
        @Query("page") page: Int,
        @Query("size") size: Int
    ): Response<PostPageResponse>

    @POST("api/posts/like")
    suspend fun toggleLike(@Body body: Map<String, Long>): Response<Map<String, Any>>

    @GET("api/posts/liked/{userId}")
    suspend fun getLikedPosts(
        @Path("userId") userId: Long,
        @Query("viewerId") viewerId: Long?,
        @Query("page") page: Int,
        @Query("size") size: Int
    ): Response<PostPageResponse>

    @GET("api/challenges/current")
    suspend fun getCurrentChallenge(@Query("userId") userId: Long?): Response<CurrentChallengeResponse>

    @POST("api/challenges/{challengeId}/attempt")
    suspend fun attemptChallenge(
        @Path("challengeId") challengeId: Long,
        @Body body: Map<String, Long>
    ): Response<CurrentChallengeResponse>

    @GET("api/challenges/post-categories")
    suspend fun getPostCategories(): Response<List<String>>

    @GET("api/fortune/today")
    suspend fun getTodayFortune(@Query("userId") userId: Long?): Response<FortuneHomeResponse>

    @POST("api/fortune/collect")
    suspend fun collectFortune(@Body body: Map<String, Long>): Response<Map<String, Any>>


//    科普页相关接口
    @GET("api/knowledge/home")
    suspend fun getHomeKnowledge(@Query("userId") userId: Long): Response<HomeKnowledgeResponse>

    @POST("api/knowledge/open")
    suspend fun openKnowledge(@Body body: Map<String, Long>): Response<KnowledgeOpenResponse>

    @POST("api/knowledge/answer")
    suspend fun answerKnowledge(@Body body: KnowledgeAnswerSubmitRequest): Response<KnowledgeAnswerResponse>

    @POST("api/knowledge/collect")
    suspend fun collectKnowledge(@Body body: Map<String, Long>): Response<Map<String, Any>>

    @GET("api/knowledge/collections/{userId}")
    suspend fun getKnowledgeCollections(@Path("userId") userId: Long): Response<KnowledgeCollectionPageResponse>

    @POST("api/knowledge/submissions")
    suspend fun createKnowledgeSubmission(@Body request: KnowledgeSubmissionRequest): Response<KnowledgeSubmissionItem>

    @DELETE("api/knowledge/submissions/{submissionId}")
    suspend fun deleteKnowledgeSubmission(@Path("submissionId") submissionId: Long): Response<Map<String, Any>>

    @GET("api/official-info/home")
    suspend fun getHomeOfficialInfo(): Response<List<OfficialInfoItem>>

    @GET("api/operation-banners")
    suspend fun getOperationBanners(@Query("placement") placement: String): Response<List<OperationBanner>>

    @GET("api/culture/techniques")
    suspend fun getCultureTechniqueVideos(): Response<List<CultureTechniqueVideoDto>>

    @GET("api/official-info/{infoId}")
    suspend fun getOfficialInfoDetail(@Path("infoId") infoId: Long): Response<OfficialInfoItem>

    @GET("api/users/{userId}")
    suspend fun getUserProfile(
        @Path("userId") userId: Long,
        @Query("viewerId") viewerId: Long?
    ): Response<UserProfile>

    @GET("api/users/{userId}/following")
    suspend fun getFollowingUsers(
        @Path("userId") userId: Long,
        @Query("viewerId") viewerId: Long?
    ): Response<List<UserProfile>>

    @GET("api/users/{userId}/followers")
    suspend fun getFollowerUsers(
        @Path("userId") userId: Long,
        @Query("viewerId") viewerId: Long?
    ): Response<List<UserProfile>>

    @POST("api/users/follow")
    suspend fun followUser(@Body body: Map<String, Long>): Response<FollowResponse>

    @POST("api/users/follow/toggle")
    suspend fun toggleFollow(@Body body: Map<String, Long>): Response<FollowResponse>

    @Multipart
    @POST("api/ai/images/generate")
    suspend fun generateAiImages(
        @Part("prompt") prompt: RequestBody,
        @Part("mode") mode: RequestBody,
        @Part("count") count: RequestBody,
        @Part referenceImage: MultipartBody.Part?
    ): Response<AiImageGenerationResponse>

    @GET("api/drafts")
    suspend fun listDrafts(@Query("userId") userId: Long): Response<List<RemoteDraftDto>>

    @Multipart
    @POST("api/drafts")
    suspend fun createDraft(
        @Part("userId") userId: Long,
        @Part("draftId") draftId: RequestBody,
        @Part("title") title: RequestBody,
        @Part("paperColor") paperColor: RequestBody,
        @Part("foldMode") foldMode: RequestBody,
        @Part("canvasMode") canvasMode: RequestBody,
        @Part("isFolded") isFolded: RequestBody,
        @Part draft: MultipartBody.Part,
        @Part thumbnail: MultipartBody.Part
    ): Response<RemoteDraftDto>

    @Multipart
    @PUT("api/drafts/{draftId}")
    suspend fun updateDraft(
        @Path("draftId") draftId: String,
        @Part("userId") userId: Long,
        @Part("title") title: RequestBody,
        @Part("paperColor") paperColor: RequestBody,
        @Part("foldMode") foldMode: RequestBody,
        @Part("canvasMode") canvasMode: RequestBody,
        @Part("isFolded") isFolded: RequestBody,
        @Part draft: MultipartBody.Part,
        @Part thumbnail: MultipartBody.Part
    ): Response<RemoteDraftDto>

    @Streaming
    @GET("api/drafts/{draftId}/file")
    suspend fun downloadDraftFile(
        @Path("draftId") draftId: String,
        @Query("userId") userId: Long
    ): Response<ResponseBody>

    @Streaming
    @GET
    suspend fun downloadFile(@Url url: String): Response<ResponseBody>

    @PATCH("api/drafts/{draftId}/rename")
    suspend fun renameDraft(
        @Path("draftId") draftId: String,
        @Query("userId") userId: Long,
        @Query("title") title: String
    ): Response<RemoteDraftDto>

    @DELETE("api/drafts/{draftId}")
    suspend fun deleteDraft(
        @Path("draftId") draftId: String,
        @Query("userId") userId: Long
    ): Response<Map<String, Any>>

    @GET("api/custom-patterns")
    suspend fun listCustomPatterns(@Query("userId") userId: Long): Response<List<RemoteCustomPatternDto>>

    @Multipart
    @POST("api/custom-patterns")
    suspend fun saveCustomPattern(
        @Part("userId") userId: Long,
        @Part("patternId") patternId: RequestBody,
        @Part("displayName") displayName: RequestBody,
        @Part("normalizedPathJson") normalizedPathJson: RequestBody,
        @Part image: MultipartBody.Part?
    ): Response<RemoteCustomPatternDto>

    @DELETE("api/custom-patterns/{patternId}")
    suspend fun deleteCustomPattern(
        @Path("patternId") patternId: String,
        @Query("userId") userId: Long
    ): Response<Map<String, Any>>

    companion object {
        // 1. 把 BASE_URL 变成公开的，将 private 去掉，改为公开的 const val
        //private const val BASE_URL = "http://10.21.170.92:8080/"
        const val BASE_URL = "http://49.232.151.194:8080/"

        // 2. 增加一个专门用来拼接图片路径的辅助函数 getFullImageUrl()
        fun getFullImageUrl(path: String?): String? {
            if (path.isNullOrEmpty()) return null
            // 兼容处理：如果数据库里还有以前带 http 的旧数据，直接返回，防止拼错
            if (path.startsWith("http")) return path

            // 严谨拼接：去掉 BASE_URL 结尾的 / ，加上路径开头的 /,防止“双斜杠”问题
            val base = BASE_URL.removeSuffix("/")
            val safePath = if (path.startsWith("/")) path else "/$path"
            return base + safePath
        }

        fun create(): ApiService {
            // 配置超时时间
            val client = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS) // 连接超时
                .readTimeout(180, TimeUnit.SECONDS)    // 读取超时
                .writeTimeout(60, TimeUnit.SECONDS)   // 写入超时（上传大文件关键）
                .addInterceptor { chain ->
                    val original = chain.request()
                    val token = UserSession.authToken
                    val request = if (token.isNullOrBlank()) {
                        original
                    } else {
                        original.newBuilder()
                            .header("Authorization", "Bearer $token")
                            .build()
                    }
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client) // 将 client 设置给 Retrofit
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)
        }
    }
}


