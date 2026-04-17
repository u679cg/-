package com.example.kpappercutting.data.network

import com.example.kpappercutting.data.model.UserProfile
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

interface ApiService {
    @POST("api/auth/login")
    suspend fun login(@Body credentials: Map<String, String>): Response<UserProfile>

    // --- 新增注册请求 ---
    @POST("api/auth/register")
    suspend fun register(@Body user: UserProfile): Response<UserProfile>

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