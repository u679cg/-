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

//增加网络请求超时时间时导入
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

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
            // 配置超时时间
            val client = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS) // 连接超时
                .readTimeout(30, TimeUnit.SECONDS)    // 读取超时
                .writeTimeout(60, TimeUnit.SECONDS)   // 写入超时（上传大文件关键）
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