//告诉 Retrofit 框架：我要访问后端的哪个接口（比如 /api/auth/login），传什么数据，回什么数据。
//前端增加网络请求的地方
// java/com/example/kpappercutting/data/network/ApiService.kt
package com.example.kpappercutting.data.network

import com.example.kpappercutting.data.model.UserProfile
import okhttp3.MultipartBody
import okhttp3.RequestBody // 确保引入这个
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

interface ApiService {
    @POST("api/auth/login")
    suspend fun login(@Body credentials: Map<String, String>): Response<UserProfile>

    @POST("api/auth/register")
    suspend fun register(@Body user: UserProfile): Response<UserProfile>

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

    companion object {
        private const val BASE_URL = "http://10.21.170.92:8080/"
        fun create(): ApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)
        }
    }
}