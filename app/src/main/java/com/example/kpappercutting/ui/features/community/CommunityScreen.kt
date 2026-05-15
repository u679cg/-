package com.example.kpappercutting.ui.features.community

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.ui.ambientShadow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    viewModel: CommunityViewModel = viewModel(),
    onNavigateToPublish: () -> Unit,
    onNavigateToDetail: (Post) -> Unit,
    onAuthorClick: (UserProfile) -> Unit
) {
    val uiState = viewModel.uiState

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFFFDF8F2))) {
            TabRow(
                selectedTabIndex = uiState.selectedTabIndex,
                containerColor = Color.Transparent,
                contentColor = Color(0xFFB02621),
                divider = {},
                indicator = { tabPositions ->
                    if (uiState.selectedTabIndex < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTabIndex]).padding(horizontal = 60.dp),
                            color = Color(0xFFB02621), height = 3.dp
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
                            onAuthorClick = onAuthorClick,
                            scrollState = viewModel.listState // 传递状态，滚动状态保留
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
                shape = CircleShape, containerColor = Color(0xFFB02621), contentColor = Color.White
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
    onAuthorClick: (UserProfile) -> Unit,
    scrollState: LazyListState // 【新增参数】滚动状态保留
) {
    LazyColumn(
        state = scrollState,// 【关键修复】：指定 state 为我们传入的持久化状态，滚动状态保留
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(posts) { post ->
            // 【修改点】：为卡片绑定点击跳转逻辑，传递 Modifier.clickable,
            PostItemCard(
                post = post,
                modifier = Modifier.clickable { onNavigateToDetail(post) },
                onAuthorClick = onAuthorClick,
                onLikeClick = { viewModel.toggleLike(post) }
            )
        }
        item { Spacer(modifier = Modifier.height(100.dp)) }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun PostItemCard(
    post: Post,
    modifier: Modifier = Modifier, // 【新增参数】：支持外部传递 Modifier 以便绑定点击事件
    onAuthorClick: (UserProfile) -> Unit = {},
    onLikeClick: () -> Unit = {}
) {
    Card(
        // 【修改点】：将外层 modifier 融入到 Card 的 modifier 链中
        modifier = modifier.fillMaxWidth().ambientShadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // --- 【新增：状态提示标签】 ---
            if (post.status != 1) {
                Surface(
                    // 审核中用橙色背景，失败用红色背景
                    color = if (post.status == 0) Color(0xFFFFF7E6) else Color(0xFFFFECEC),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Text(
                        text = if (post.status == 0) "🕒 作品审核中..." else "❌ 审核失败，仅自己可见",
                        color = if (post.status == 0) Color(0xFFFA8C16) else Color(0xFFF5222D),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = post.author.fullAvatarUrl,  // 使用 fullAvatarUrl
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0E0E0))
                        .clickable { onAuthorClick(post.author) },
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = post.author.nickname,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.clickable { onAuthorClick(post.author) }
                    )
                    Text(text = "来自剪纸社区", color = Color.Gray, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = post.content, fontSize = 14.sp, lineHeight = 20.sp, color = Color(0xFF333333))
            val categories = post.category.orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (categories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFFFF1EE)
                        ) {
                            Text(
                                text = category,
                                color = Color(0xFFB02621),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            if (!post.imageUrl.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                AsyncImage(
                    model = post.fullImageUrl, contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White),
                    contentScale = ContentScale.FillWidth
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                InteractionButton(icon = "💬", count = post.commentCount.toString())

                // 点赞按钮
                InteractionButton(
                    icon = if (post.isLiked) "❤️" else "🤍",
                    count = post.likeCount.toString(),
                    textColor = if (post.isLiked) Color(0xFFB02621) else Color.Gray,
                    onClick = onLikeClick
                )

                InteractionButton(icon = "📤", count = "分享")
            }
        }
    }
}

@Composable
fun InteractionButton(
    icon: String,
    count: String,
    textColor: Color = Color.Gray,
    onClick: () -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { onClick() }.padding(4.dp)
    ) {
        Text(text = icon, fontSize = 16.sp)
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = count, fontSize = 13.sp, color = textColor)
    }
}

@Composable
fun MarketPlaceholder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = "云市板块开发中...", color = Color.Gray)
    }
}


