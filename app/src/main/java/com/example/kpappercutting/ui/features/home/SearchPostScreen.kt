package com.example.kpappercutting.ui.features.home

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    var isLoadingMore by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var loadMoreError by remember { mutableStateOf<String?>(null) }
    var hasMore by remember { mutableStateOf(false) }
    var nextPage by remember { mutableStateOf(0) }
    var retryKey by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val shouldLoadMore by remember(listState, results.size) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            results.isNotEmpty() && totalItems > 0 && lastVisibleIndex >= totalItems - 3
        }
    }

    LaunchedEffect(query, retryKey) {
        val keyword = query.trim()
        if (keyword.isBlank()) {
            results = emptyList()
            isLoading = false
            hasSearched = false
            errorMessage = null
            loadMoreError = null
            hasMore = false
            nextPage = 0
            return@LaunchedEffect
        }

        delay(320)
        isLoading = true
        hasSearched = true
        errorMessage = null
        loadMoreError = null
        val loaded = runCatching {
            withContext(Dispatchers.IO) {
                val response = apiService.searchPosts(
                    keyword = keyword,
                    viewerId = UserSession.currentUser?.id,
                    page = 0,
                    size = SEARCH_POST_PAGE_SIZE
                )
                if (!response.isSuccessful) {
                    throw IllegalStateException("搜索失败：${response.code()}")
                }
                response.body()
            }
        }
        loaded.fold(
            onSuccess = { page ->
                results = page?.items.orEmpty()
                hasMore = page?.hasMore == true
                nextPage = (page?.page ?: 0) + 1
            },
            onFailure = { throwable ->
                errorMessage = throwable.message ?: "搜索失败"
                Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
            }
        )
        isLoading = false
    }

    fun loadMoreSearchResults() {
        val keyword = query.trim()
        if (keyword.isBlank() || isLoadingMore || !hasMore) return
        scope.launch {
            isLoadingMore = true
            loadMoreError = null
            val loaded = runCatching {
                withContext(Dispatchers.IO) {
                    val response = apiService.searchPosts(
                        keyword = keyword,
                        viewerId = UserSession.currentUser?.id,
                        page = nextPage,
                        size = SEARCH_POST_PAGE_SIZE
                    )
                    if (!response.isSuccessful) {
                        throw IllegalStateException("加载更多失败")
                    }
                    response.body()
                }
            }
            loaded.fold(
                onSuccess = { page ->
                    results = (results + page?.items.orEmpty()).distinctBy { it.id }
                    hasMore = page?.hasMore == true
                    nextPage = (page?.page ?: nextPage) + 1
                },
                onFailure = {
                    loadMoreError = "加载更多失败"
                }
            )
            isLoadingMore = false
        }
    }

    LaunchedEffect(shouldLoadMore, hasMore, isLoadingMore, loadMoreError, results.size) {
        if (shouldLoadMore && hasMore && !isLoadingMore && loadMoreError == null) {
            loadMoreSearchResults()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SearchBackgroundCream)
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
                CircularProgressIndicator(color = SearchPaperRed)
            }
            errorMessage != null && results.isEmpty() -> SearchRetryState(
                text = errorMessage ?: "搜索失败",
                onRetry = { retryKey++ }
            )
            hasSearched && results.isEmpty() -> SearchEmptyHint(text = "没有找到相关作品")
            else -> LazyColumn(
                state = listState,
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
                item(key = "load_more") {
                    SearchLoadMoreFooter(
                        isLoadingMore = isLoadingMore,
                        loadMoreError = loadMoreError,
                        hasMore = hasMore,
                        onRetry = ::loadMoreSearchResults
                    )
                }
                item { Spacer(modifier = Modifier.height(88.dp)) }
            }
        }
    }
}

@Composable
private fun SearchRetryState(
    text: String,
    onRetry: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                color = Color(0xFF8A7A68),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = SearchPaperRed)
            ) {
                Text(text = "重试", color = Color.White)
            }
        }
    }
}

@Composable
private fun SearchLoadMoreFooter(
    isLoadingMore: Boolean,
    loadMoreError: String?,
    hasMore: Boolean,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoadingMore -> CircularProgressIndicator(color = SearchPaperRed, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            loadMoreError != null -> TextButton(onClick = onRetry) {
                Text(text = "$loadMoreError，点击重试", color = SearchPaperRed)
            }
            !hasMore -> Text(text = "没有更多了", color = Color(0xFF8A7A68), fontSize = 12.sp)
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
                .clickable(onClick = onBack)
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

private const val SEARCH_POST_PAGE_SIZE = 20
private val SearchBackgroundCream = Color(0xFFFDF8F2)
private val SearchPaperRed = Color(0xFFAE2524)
