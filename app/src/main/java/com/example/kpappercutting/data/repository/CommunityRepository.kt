// 该文件用于定义社区页的数据访问接口，承接动态流和云市等内容的数据读取。
package com.example.kpappercutting.data.repository

import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.network.ApiService

class CommunityRepositoryImpl(private val apiService: ApiService) {
    suspend fun fetchPosts(): List<Post>? {
        return try {
            val response = apiService.getAllPosts()
            if (response.isSuccessful) response.body() else null
        } catch (e: Exception) {
            null
        }
    }
}