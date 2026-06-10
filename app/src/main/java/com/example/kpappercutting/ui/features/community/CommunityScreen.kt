package com.example.kpappercutting.ui.features.community

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUpOffAlt
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.ui.components.AppAsyncImage
import com.example.kpappercutting.ui.components.ImageLoadingShimmer
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.ui.theme.PaperRed
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    viewModel: CommunityViewModel = viewModel(),
    onNavigateToPublish: () -> Unit,
    onNavigateToDetail: (Post) -> Unit,
    onNavigateToComment: (Post) -> Unit,
    onOpenDraftPost: (Post) -> Unit = {},
    onAuthorClick: (UserProfile) -> Unit
) {
    val uiState = viewModel.uiState

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFFFDF8F2))) {
            TabRow(
                selectedTabIndex = uiState.selectedTabIndex,
                containerColor = Color.Transparent,
                contentColor = PaperRed,
                divider = {},
                indicator = { tabPositions ->
                    if (uiState.selectedTabIndex < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTabIndex]).padding(horizontal = 60.dp),
                            color = PaperRed, height = 3.dp
                        )
                    }
                }
            ) {
                uiState.tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = uiState.selectedTabIndex == index,
                        onClick = { viewModel.selectTab(index) },
                        text = {
                            Text(text = title, fontSize = 18.sp, color = if (uiState.selectedTabIndex == index) Color(0xFF333333) else Color.Gray,
                                fontWeight = if (uiState.selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal)
                        }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (uiState.selectedTabIndex) {
                    // 【修改点】：将点击跳转事件传递给 TrendsList
                    0 -> PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = viewModel::refreshPosts,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        TrendsList(
                            posts = uiState.postList,
                            viewModel = viewModel,
                            onNavigateToDetail = onNavigateToDetail,
                            onNavigateToComment = onNavigateToComment,
                            onOpenDraftPost = onOpenDraftPost,
                            onAuthorClick = onAuthorClick,
                            scrollState = viewModel.listState, // 传递状态，滚动状态保留
                            isInitialLoading = uiState.isInitialLoading,
                            errorMessage = uiState.errorMessage,
                            isLoadingMore = uiState.isLoadingMore,
                            loadMoreError = uiState.loadMoreError,
                            hasMore = uiState.hasMore,
                            onRetry = viewModel::loadInitialPosts,
                            onLoadMore = viewModel::loadMorePosts
                        )
                    }
                    1 -> MarketPlaceholder()
                }
            }
        }

        if (uiState.selectedTabIndex == 0) {
            FloatingActionButton(
                onClick = onNavigateToPublish,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 32.dp).size(56.dp),
                shape = CircleShape, containerColor = PaperRed, contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "发布", modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
fun TrendsList(
    posts: List<Post>,
    viewModel: CommunityViewModel,
    onNavigateToDetail: (Post) -> Unit, // 【新增参数】
    onNavigateToComment: (Post) -> Unit,
    onOpenDraftPost: (Post) -> Unit = {},
    onAuthorClick: (UserProfile) -> Unit,
    scrollState: LazyListState, // 【新增参数】滚动状态保留
    isInitialLoading: Boolean = false,
    errorMessage: String? = null,
    isLoadingMore: Boolean = false,
    loadMoreError: String? = null,
    hasMore: Boolean = false,
    onRetry: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    val shouldLoadMore by remember(scrollState, posts.size) {
        derivedStateOf {
            val layoutInfo = scrollState.layoutInfo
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

    when {
        isInitialLoading && posts.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CommunityPaperRed)
            }
            return
        }
        errorMessage != null && posts.isEmpty() -> {
            PostListMessage(
                text = errorMessage,
                buttonText = "重试",
                onClick = onRetry
            )
            return
        }
        posts.isEmpty() -> {
            PostListMessage(text = "暂无动态")
            return
        }
    }

    LazyColumn(
        state = scrollState,// 【关键修复】：指定 state 为我们传入的持久化状态，滚动状态保留
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(posts, key = { it.id }) { post ->
            // 【修改点】：为卡片绑定点击跳转逻辑，传递 Modifier.clickable,
            PostItemCard(
                post = post,
                modifier = Modifier.clickable { onNavigateToDetail(post) },
                onAuthorClick = onAuthorClick,
                onDraftClick = { onOpenDraftPost(post) },
                onCommentClick = { onNavigateToComment(post) },
                onLikeClick = { viewModel.toggleLike(post) }
            )
        }
        item(key = "load_more") {
            LoadMoreFooter(
                isLoadingMore = isLoadingMore,
                loadMoreError = loadMoreError,
                hasMore = hasMore,
                onRetry = onLoadMore
            )
        }
        item { Spacer(modifier = Modifier.height(100.dp)) }
    }
}

@Composable
private fun PostListMessage(
    text: String,
    buttonText: String? = null,
    onClick: () -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = text, color = Color(0xFF8A7A68), fontSize = 15.sp)
            if (buttonText != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(containerColor = CommunityPaperRed)
                ) {
                    Text(text = buttonText, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun LoadMoreFooter(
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
            isLoadingMore -> CircularProgressIndicator(color = CommunityPaperRed, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            loadMoreError != null -> TextButton(onClick = onRetry) {
                Text(text = "$loadMoreError，点击重试", color = CommunityPaperRed)
            }
            !hasMore -> Text(text = "没有更多了", color = Color(0xFFB7A99A), fontSize = 12.sp)
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun PostItemCard(
    post: Post,
    modifier: Modifier = Modifier, // 【新增参数】：支持外部传递 Modifier 以便绑定点击事件
    onAuthorClick: (UserProfile) -> Unit = {},
    onImageClick: ((List<String>, Int) -> Unit)? = null,
    onDraftClick: (() -> Unit)? = null,
    showCommentAction: Boolean = true,
    showLikeAction: Boolean = true,
    onCommentClick: (() -> Unit)? = null,
    onLikeClick: () -> Unit = {}
) {
    Card(
        // 【修改点】：将外层 modifier 融入到 Card 的 modifier 链中
        modifier = modifier.fillMaxWidth().shadow(elevation = 1.dp, shape = RoundedCornerShape(8.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            val hasEditableDraft = post.shareType.uppercase() == "DRAFT" && post.draftUrl != null
            if (post.status != 1) {
                Surface(
                    color = if (post.status == 0) Color(0xFFFFF7E6) else Color(0xFFFFECEC),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (post.status == 0) Icons.Outlined.Schedule else Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = if (post.status == 0) Color(0xFFFA8C16) else Color(0xFFF5222D),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (post.status == 0) "作品审核中..." else "审核失败，仅自己可见",
                            color = if (post.status == 0) Color(0xFFFA8C16) else Color(0xFFF5222D),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppAsyncImage(
                    model = post.author.fullAvatarUrl,  // 使用 fullAvatarUrl
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0E0E0))
                        .clickable { onAuthorClick(post.author) },
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.author.nickname,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.clickable { onAuthorClick(post.author) }
                    )
                }
                Text(text = formatPostTime(post.createTime), color = Color(0xFF9E9E9E), fontSize = 11.sp)
            }

            if (post.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = post.content, fontSize = 14.sp, lineHeight = 20.sp, color = Color(0xFF333333))
            }

            val imageUrls = post.fullImageUrls
            if (imageUrls.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                PostImageGrid(
                    imageUrls = imageUrls,
                    onImageClick = if (hasEditableDraft && onDraftClick != null) {
                        { _, _ -> onDraftClick() }
                    } else {
                        onImageClick
                    }
                )
            }

            val categories = post.category.orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasEditableDraft) {
                        DraftPostTag(onClick = onDraftClick)
                    }
                    if (post.showLocation && post.locationName.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFF8A9AB0),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = post.locationName,
                                color = Color(0xFF6F8197),
                                fontSize = 11.sp
                            )
                        }
                    }
                    categories.forEach { category ->
                        Text(
                            text = "#$category",
                            color = Color(0xFF5D80B3),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showCommentAction) {
                        InteractionButton(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            count = post.commentCount.toString(),
                            onClick = { onCommentClick?.invoke() }
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    if (showLikeAction) {
                        InteractionButton(
                            icon = if (post.isLiked) Icons.Outlined.ThumbUp else Icons.Outlined.ThumbUpOffAlt,
                            count = post.likeCount.toString(),
                            textColor = if (post.isLiked) PaperRed else Color(0xFF9E9E9E),
                            onClick = onLikeClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DraftPostTag(onClick: (() -> Unit)?) {
    Surface(
        modifier = Modifier.then(
            if (onClick != null) Modifier.clickable { onClick() } else Modifier
        ),
        shape = RoundedCornerShape(2.dp),
        color = Color.Transparent,
        border = BorderStroke(0.5.dp, CommunityPaperRed)
    ) {
        Text(
            text = "草稿",
            color = CommunityPaperRed,
            fontSize = 10.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 10.sp,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
        )
    }
}

@Composable
fun InteractionButton(
    icon: ImageVector,
    count: String,
    textColor: Color = Color(0xFF9E9E9E),
    onClick: () -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { onClick() }.padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = count, fontSize = 12.sp, color = textColor)
    }
}

@Composable
private fun PostImageGrid(
    imageUrls: List<String>,
    onImageClick: ((List<String>, Int) -> Unit)?
) {
    val visibleImages = imageUrls.take(9)
    if (visibleImages.size == 1) {
        SinglePostImage(
            imageUrl = visibleImages.first(),
            imageUrls = visibleImages,
            onImageClick = onImageClick
        )
        return
    }

    val columns = when (visibleImages.size) {
        2, 4 -> 2
        else -> 3
    }
    val itemSize = when (columns) {
        2 -> 112.dp
        else -> 92.dp
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        visibleImages.chunked(columns).forEachIndexed { rowIndex, rowImages ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                rowImages.forEachIndexed { columnIndex, url ->
                    val index = rowIndex * columns + columnIndex
                    AppAsyncImage(
                        model = url,
                        contentDescription = null,
                        modifier = Modifier
                            .size(itemSize)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFF3F3F3))
                            .then(
                                if (onImageClick != null) {
                                    Modifier.clickable { onImageClick(visibleImages, index) }
                                } else {
                                    Modifier
                                }
                            ),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
}

@Composable
private fun SinglePostImage(
    imageUrl: String,
    imageUrls: List<String>,
    onImageClick: ((List<String>, Int) -> Unit)?
) {
    BoxWithConstraints {
        val painter = rememberAsyncImagePainter(model = imageUrl)
        val successState = painter.state as? AsyncImagePainter.State.Success
        val imageAlpha by animateFloatAsState(
            targetValue = if (successState != null) 1f else 0f,
            animationSpec = tween(durationMillis = 260, easing = LinearEasing),
            label = "single_post_image_fade_in"
        )
        val drawable = successState?.result?.drawable
        val intrinsicWidth = drawable?.intrinsicWidth?.takeIf { it > 0 } ?: 1
        val intrinsicHeight = drawable?.intrinsicHeight?.takeIf { it > 0 } ?: 1
        val aspectRatio = intrinsicWidth.toFloat() / intrinsicHeight.toFloat()
        val isLongImage = intrinsicHeight.toFloat() / intrinsicWidth.toFloat() > 2.2f
        val targetHeight = 112.dp * 2 + 4.dp
        val screenPreviewRatio = 9f / 16f
        val targetWidth = if (isLongImage) {
            targetHeight * screenPreviewRatio
        } else {
            targetHeight * aspectRatio
        }
        val displayWidth = targetWidth.coerceAtMost(maxWidth)
        val displayHeight = if (!isLongImage && targetWidth > maxWidth) maxWidth / aspectRatio else targetHeight

        Box(
            modifier = Modifier
                .size(width = displayWidth, height = displayHeight)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFF3F3F3))
                .then(
                    if (onImageClick != null) {
                        Modifier.clickable { onImageClick(imageUrls, 0) }
                    } else {
                        Modifier
                    }
                ),
        ) {
            if (successState == null) {
                ImageLoadingShimmer(modifier = Modifier.fillMaxSize())
            }
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(imageAlpha),
                contentScale = if (isLongImage) ContentScale.Crop else ContentScale.Fit
            )
        }
    }
}

private fun formatPostTime(createTime: String): String {
    return runCatching {
        val time = LocalDateTime.parse(createTime.substringBefore("."))
        time.format(DateTimeFormatter.ofPattern("MM月dd日 HH:mm"))
    }.getOrElse {
        createTime.replace("T", " ").take(16)
    }
}

@Composable
fun MarketPlaceholder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = "云市板块开发中...", color = Color.Gray)
    }
}

private val CommunityPaperRed = Color(0xFFAE2524)


