//告诉 Retrofit 框架：我要访问后端的哪个接口（比如 /api/auth/login），传什么数据，回什么数据。
//前端增加网络请求的地方
package com.example.kpappercutting.data.network

import com.example.kpappercutting.data.model.UserProfile
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part

interface ApiService {
    @POST("api/auth/login")
    suspend fun login(@Body credentials: Map<String, String>): Response<UserProfile>

    // --- 新增注册请求 ---
    @POST("api/auth/register")
    suspend fun register(@Body user: UserProfile): Response<UserProfile>

    @PUT("api/auth/update")
    suspend fun updateProfile(@Body user: UserProfile): Response<UserProfile>

    @Multipart
    @POST("api/auth/upload")
    suspend fun uploadImage(
        @Part("userId") userId: Long,
        @Part("type") type: String, // "avatar" 或 "background"
        @Part image: MultipartBody.Part
    ): Response<UserProfile>

    companion object {
        // 重要：如果你用模拟器，地址是 10.0.2.2；如果你用真机，请填你电脑的局域网 IP,命令行ipconfig，ipv4地址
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