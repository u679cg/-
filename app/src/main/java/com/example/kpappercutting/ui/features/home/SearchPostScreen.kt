package com.example.kpappercutting.ui.features.home

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kpappercutting.R
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.ui.features.community.PostItemCard
import com.example.kpappercutting.ui.noRippleClickable
import com.example.kpappercutting.ui.theme.BackgroundCream
import com.example.kpappercutting.ui.theme.PaperRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SearchPostScreen(
    onBack: () -> Unit,
    onNavigateToDetail: (Post) -> Unit,
    onAuthorClick: (UserProfile) -> Unit,
    onOpenDraftPost: (Post) -> Unit = {}
) {
    val context = LocalContext.current
    val apiService = remember { ApiService.create() }
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Post>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val keyword = query.trim()
        if (keyword.isBlank()) {
            results = emptyList()
            isLoading = false
            hasSearched = false
            return@LaunchedEffect
        }

        delay(320)
        isLoading = true
        hasSearched = true
        val loaded = runCatching {
            withContext(Dispatchers.IO) {
                val response = apiService.searchPosts(keyword, UserSession.currentUser?.id)
                if (!response.isSuccessful) {
                    throw IllegalStateException("搜索失败：${response.code()}")
                }
                response.body().orEmpty()
            }
        }
        loaded.fold(
            onSuccess = { posts -> results = posts },
            onFailure = { throwable ->
                Toast.makeText(context, throwable.message ?: "搜索失败", Toast.LENGTH_SHORT).show()
            }
        )
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        SearchTopBar(
            query = query,
            onQueryChange = { query = it },
            onBack = onBack
        )

        when {
            query.isBlank() -> SearchEmptyHint(text = "搜索作品、标签、心得、位置、昵称、账号或草稿")
            isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PaperRed)
            }
            hasSearched && results.isEmpty() -> SearchEmptyHint(text = "没有找到相关作品")
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(results, key = { it.id }) { post ->
                    PostItemCard(
                        post = post,
                        modifier = Modifier.clickable { onNavigateToDetail(post) },
                        onAuthorClick = onAuthorClick,
                        onDraftClick = { onOpenDraftPost(post) },
                        onLikeClick = {
                            val currentPost = results.firstOrNull { it.id == post.id } ?: post
                            val optimisticPost = currentPost.copy(
                                isLiked = !currentPost.isLiked,
                                likeCount = if (currentPost.isLiked) {
                                    (currentPost.likeCount - 1).coerceAtLeast(0)
                                } else {
                                    currentPost.likeCount + 1
                                }
                            )
                            results = results.map { if (it.id == currentPost.id) optimisticPost else it }
                            scope.launch {
                                val response = runCatching {
                                    apiService.toggleLike(
                                        mapOf(
                                            "userId" to (UserSession.currentUser?.id ?: return@launch),
                                            "postId" to currentPost.id
                                        )
                                    )
                                }
                                response.fold(
                                    onSuccess = { res ->
                                        if (res.isSuccessful) {
                                            val isNowLiked = res.body()?.get("status") == "liked"
                                            val newCount = (res.body()?.get("count") as? Number)?.toInt()
                                                ?: optimisticPost.likeCount
                                            results = results.map {
                                                if (it.id == currentPost.id) {
                                                    optimisticPost.copy(
                                                        isLiked = isNowLiked,
                                                        likeCount = newCount
                                                    )
                                                } else {
                                                    it
                                                }
                                            }
                                        } else {
                                            results = results.map { if (it.id == currentPost.id) currentPost else it }
                                        }
                                    },
                                    onFailure = {
                                        results = results.map { if (it.id == currentPost.id) currentPost else it }
                                    }
                                )
                            }
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(88.dp)) }
            }
        }
    }
}

@Composable
private fun SearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_back),
            contentDescription = "返回",
            tint = Color(0xFF2A211D),
            modifier = Modifier
                .size(28.dp)
                .noRippleClickable(onClick = onBack)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(38.dp),
            color = Color(0xFFF3E9DD),
            shape = RoundedCornerShape(23.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = Color.Gray
                )
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(
                        color = Color(0xFF2A211D),
                        fontSize = 15.sp
                    ),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isBlank()) {
                                Text(
                                    text = "搜索作品 / 昵称 / 账号 / 草稿",
                                    color = Color.Gray,
                                    fontSize = 14.sp
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SearchEmptyHint(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color(0xFF8A7A68),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
