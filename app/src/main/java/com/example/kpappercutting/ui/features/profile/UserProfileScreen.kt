package com.example.kpappercutting.ui.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kpappercutting.R
import com.example.kpappercutting.data.PrefsHelper
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.ui.features.community.PostItemCard
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun UserProfileScreen(
    user: UserProfile,
    onBack: () -> Unit,
    onNavigateToDetail: (Post) -> Unit,
    onAuthorClick: (UserProfile) -> Unit,
    onNavigateToFollowList: (UserProfile, FollowListTab) -> Unit,
    onToggleLike: (Post) -> Unit,
    postRefreshKey: Int = 0,
    resolvePost: (Post) -> Post = { it }
) {
    val apiService = remember { ApiService.create() }
    val context = LocalContext.current
    val prefsHelper = remember { PrefsHelper(context) }
    val scope = rememberCoroutineScope()
    val currentUserId = UserSession.currentUser?.id
    var displayUser by remember(user.id) { mutableStateOf(user) }
    var posts by remember(user.id) { mutableStateOf<List<Post>>(emptyList()) }
    var isLoading by remember(user.id) { mutableStateOf(true) }
    var errorMessage by remember(user.id) { mutableStateOf<String?>(null) }
    var isLoadingMore by remember(user.id) { mutableStateOf(false) }
    var loadMoreError by remember(user.id) { mutableStateOf<String?>(null) }
    var hasMore by remember(user.id) { mutableStateOf(true) }
    var nextPage by remember(user.id) { mutableStateOf(0) }
    var isFollowUpdating by remember(user.id) { mutableStateOf(false) }
    val resolvedPosts = remember(posts, postRefreshKey) {
        posts.map(resolvePost).filterPublished()
    }

    LaunchedEffect(user.id, currentUserId, postRefreshKey) {
        isLoading = true
        errorMessage = null
        loadMoreError = null
        displayUser = user
        try {
            val userResponse = apiService.getUserProfile(user.id, currentUserId)
            if (userResponse.isSuccessful) {
                userResponse.body()?.let { displayUser = it }
            }

            val response = apiService.getUserPosts(user.id, currentUserId, page = 0, size = USER_PROFILE_POST_PAGE_SIZE)
            if (response.isSuccessful) {
                response.body()?.let { page ->
                    posts = page.items.filterPublished().map(resolvePost)
                    hasMore = page.hasMore
                    nextPage = page.page + 1
                } ?: run {
                    posts = emptyList()
                    hasMore = false
                    nextPage = 0
                }
            } else {
                errorMessage = "作品加载失败: ${response.code()}"
            }
        } catch (e: Exception) {
            errorMessage = "作品加载失败，请检查网络后重试"
            e.printStackTrace()
        } finally {
            isLoading = false
        }
    }

    fun loadMorePosts() {
        if (isLoadingMore || !hasMore) return
        scope.launch {
            isLoadingMore = true
            loadMoreError = null
            try {
                val response = apiService.getUserPosts(
                    userId = user.id,
                    viewerId = currentUserId,
                    page = nextPage,
                    size = USER_PROFILE_POST_PAGE_SIZE
                )
                if (response.isSuccessful) {
                    response.body()?.let { page ->
                        posts = (posts + page.items.filterPublished().map(resolvePost)).distinctBy { it.id }
                        hasMore = page.hasMore
                        nextPage = page.page + 1
                    }
                } else {
                    loadMoreError = "加载更多失败"
                }
            } catch (e: Exception) {
                loadMoreError = "加载更多失败"
                e.printStackTrace()
            } finally {
                isLoadingMore = false
            }
        }
    }

    UserProfileContent(
        displayUser = displayUser,
        posts = resolvedPosts,
        isLoading = isLoading,
        errorMessage = errorMessage,
        isLoadingMore = isLoadingMore,
        loadMoreError = loadMoreError,
        hasMore = hasMore,
        onRetry = {
            isLoading = true
            errorMessage = null
            scope.launch {
                try {
                    val response = apiService.getUserPosts(user.id, currentUserId, page = 0, size = USER_PROFILE_POST_PAGE_SIZE)
                    if (response.isSuccessful) {
                        response.body()?.let { page ->
                            posts = page.items.filterPublished().map(resolvePost)
                            hasMore = page.hasMore
                            nextPage = page.page + 1
                        }
                    } else {
                        errorMessage = "作品加载失败: ${response.code()}"
                    }
                } catch (e: Exception) {
                    errorMessage = "作品加载失败，请检查网络后重试"
                    e.printStackTrace()
                } finally {
                    isLoading = false
                }
            }
        },
        onLoadMore = ::loadMorePosts,
        onBack = onBack,
        onNavigateToDetail = onNavigateToDetail,
        onAuthorClick = onAuthorClick,
        onNavigateToFollowList = onNavigateToFollowList,
        onToggleLike = onToggleLike,
        currentUserId = currentUserId,
        isFollowUpdating = isFollowUpdating,
        onToggleFollow = {
            val followerId = currentUserId
            val followingId = displayUser.id
            if (followerId != null && followerId != followingId && !isFollowUpdating) {
                scope.launch {
                    isFollowUpdating = true
                    try {
                        val response = apiService.toggleFollow(
                            mapOf("followerId" to followerId, "followingId" to followingId)
                        )
                        if (response.isSuccessful) {
                            response.body()?.let { followResponse ->
                                displayUser = displayUser.copy(
                                    isFollowing = followResponse.isFollowing,
                                    followerCount = followResponse.followerCount
                                )

                                UserSession.currentUser?.let { currentUser ->
                                    val updatedCurrentUser = currentUser.copy(
                                        followingCount = followResponse.currentUserFollowingCount
                                    )
                                    UserSession.currentUser = updatedCurrentUser
                                    prefsHelper.saveUser(updatedCurrentUser)
                                }
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        isFollowUpdating = false
                    }
                }
            }
        }
    )
}

@Composable
private fun UserProfileContent(
    displayUser: UserProfile,
    posts: List<Post>,
    isLoading: Boolean,
    errorMessage: String?,
    isLoadingMore: Boolean,
    loadMoreError: String?,
    hasMore: Boolean,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onBack: () -> Unit,
    onNavigateToDetail: (Post) -> Unit,
    onAuthorClick: (UserProfile) -> Unit,
    onNavigateToFollowList: (UserProfile, FollowListTab) -> Unit,
    onToggleLike: (Post) -> Unit,
    currentUserId: Long?,
    isFollowUpdating: Boolean,
    onToggleFollow: () -> Unit
) {
    val listState = rememberLazyListState()
    val shouldLoadMore by remember(listState, posts.size) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            posts.isNotEmpty() && totalItems > 0 && lastVisibleIndex >= totalItems - 3
        }
    }

    LaunchedEffect(shouldLoadMore, hasMore, isLoadingMore, loadMoreError, posts.size) {
        if (shouldLoadMore && hasMore && !isLoadingMore && loadMoreError == null) {
            onLoadMore()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDF8F2)),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            UserProfileHeader(
                user = displayUser,
                currentUserId = currentUserId,
                isFollowUpdating = isFollowUpdating,
                onToggleFollow = onToggleFollow,
                onNavigateToFollowList = onNavigateToFollowList,
                onBack = onBack
            )
        }

        item {
            Text(
                text = "TA 的作品",
                modifier = Modifier.padding(horizontal = 16.dp),
                color = Color(0xFF5D4037),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFB02621))
                }
            }
        } else if (errorMessage != null && posts.isEmpty()) {
            item {
                UserProfileListMessage(
                    text = errorMessage,
                    buttonText = "重试",
                    onClick = onRetry
                )
            }
        } else if (posts.isEmpty()) {
            item {
                UserProfileListMessage(text = "暂无作品")
            }
        } else {
            items(posts, key = { it.id }) { post ->
                PostItemCard(
                    post = post,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .clickable { onNavigateToDetail(post) },
                    onAuthorClick = onAuthorClick,
                    onLikeClick = { onToggleLike(post) }
                )
            }
            item(key = "load_more") {
                UserProfileLoadMoreFooter(
                    isLoadingMore = isLoadingMore,
                    loadMoreError = loadMoreError,
                    hasMore = hasMore,
                    onRetry = onLoadMore
                )
            }
        }
    }
}

@Composable
private fun UserProfileListMessage(
    text: String,
    buttonText: String? = null,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, color = Color.Gray)
            if (buttonText != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB02621))
                ) {
                    Text(text = buttonText, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun UserProfileLoadMoreFooter(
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
            isLoadingMore -> CircularProgressIndicator(color = Color(0xFFB02621), modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            loadMoreError != null -> TextButton(onClick = onRetry) {
                Text(text = "$loadMoreError，点击重试", color = Color(0xFFB02621))
            }
            !hasMore -> Text(text = "没有更多了", color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun UserProfileHeader(
    user: UserProfile,
    currentUserId: Long?,
    isFollowUpdating: Boolean,
    onToggleFollow: () -> Unit,
    onNavigateToFollowList: (UserProfile, FollowListTab) -> Unit,
    onBack: () -> Unit
) {
    val avatarTopPadding = 70.dp
    val avatarSize = 80.dp
    val panelGap = 16.dp
    val panelOverlap = 32.dp
    val headerImageHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
            avatarTopPadding + avatarSize + panelGap + panelOverlap

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFFDF8F2))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerImageHeight)
                .background(UserProfileDarkBg)
        ) {
            AsyncImage(
                model = user.fullBackgroundUrl,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.5f),
                                Color.Black.copy(alpha = 0.25f)
                            )
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 20.dp, top = 16.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back),
                    contentDescription = "返回",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = avatarTopPadding, start = 24.dp, end = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = user.fullAvatarUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.nickname.ifEmpty { user.username },
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (user.region.isNotEmpty()) {
                        Text(
                            text = user.region,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                if (currentUserId != null && currentUserId != user.id) {
                    Button(
                        onClick = onToggleFollow,
                        enabled = !isFollowUpdating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (user.isFollowing) Color.White.copy(alpha = 0.22f) else Color(0xFFB02621),
                            contentColor = Color.White,
                            disabledContainerColor = Color.White.copy(alpha = 0.16f),
                            disabledContentColor = Color.White.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.height(34.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (user.isFollowing) "已关注" else "关注",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = headerImageHeight - panelOverlap)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color.White)
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReadOnlyStatItem(user.likedCount, "获赞", Modifier.weight(1f))
                ReadOnlyStatItem(
                    count = user.followingCount,
                    label = "关注",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToFollowList(user, FollowListTab.Following) }
                )
                ReadOnlyStatItem(
                    count = user.followerCount,
                    label = "粉丝",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToFollowList(user, FollowListTab.Followers) }
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = user.bio.ifEmpty { "这个用户还没有填写简介" },
                color = Color(0xFF333333),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun ReadOnlyStatItem(
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = if (onClick != null) modifier.clickable { onClick() } else modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatProfileCount(count),
            color = Color(0xFF20202A),
            fontSize = 25.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            color = Color(0xFF777777),
            fontSize = 15.sp
        )
    }
}

private fun formatProfileCount(count: Int): String {
    return if (count >= 10000) {
        String.format(Locale.US, "%.1f万", count / 10000f).replace(".0万", "万")
    } else {
        count.toString()
    }
}

private fun List<Post>.filterPublished(): List<Post> {
    return filter { it.status == 1 }
}

@Preview(showBackground = true, backgroundColor = 0xFFFDF8F2, widthDp = 393, heightDp = 852)
@Composable
private fun UserProfileScreenPreview() {
    val previewUser = UserProfile(
        id = 2,
        username = "paper_artist",
        nickname = "剪纸手艺人",
        region = "陕西 西安",
        bio = "热爱传统纹样和现代剪纸创作，分享日常作品与灵感。",
        followingCount = 567,
        followerCount = 44220,
        likedCount = 274460,
        avatarUrl = null,
        backgroundUrl = null
    )
    val previewPosts = listOf(
        Post(
            id = 101,
            author = previewUser,
            title = "莲花云纹窗花",
            content = "新做的一幅窗花，尝试把莲花纹样和云纹组合在一起。",
            imageUrl = null,
            likeCount = 1380,
            commentCount = 24,
            createTime = "2026-05-14T00:36:58",
            isLiked = true,
            status = 1
        ),
        Post(
            id = 102,
            author = previewUser,
            title = "对称折剪练习",
            content = "今天练习了对称折剪，边缘处理比上次顺手很多。",
            imageUrl = null,
            likeCount = 860,
            commentCount = 12,
            createTime = "2026-05-13T21:12:00",
            isLiked = false,
            status = 1
        )
    )

    MaterialTheme {
        UserProfileContent(
            displayUser = previewUser,
            posts = previewPosts,
            isLoading = false,
            errorMessage = null,
            isLoadingMore = false,
            loadMoreError = null,
            hasMore = false,
            onRetry = {},
            onLoadMore = {},
            onBack = {},
            onNavigateToDetail = {},
            onAuthorClick = {},
            onNavigateToFollowList = { _, _ -> },
            onToggleLike = {},
            currentUserId = 1,
            isFollowUpdating = false,
            onToggleFollow = {}
        )
    }
}

private const val USER_PROFILE_POST_PAGE_SIZE = 20
private val UserProfileDarkBg = Color(0xFF5D4E44)
