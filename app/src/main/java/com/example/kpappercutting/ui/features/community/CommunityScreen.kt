//// java/com/example/kpappercutting/ui/features/community/CommunityScreen.kt
//package com.example.kpappercutting.ui.features.community
//
//import androidx.compose.foundation.background
//import androidx.compose.foundation.clickable
//import androidx.compose.foundation.layout.*
//import androidx.compose.foundation.lazy.LazyColumn
//import androidx.compose.foundation.lazy.items
//import androidx.compose.foundation.shape.CircleShape
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.filled.Add
//import androidx.compose.material3.*
//import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
//import androidx.compose.runtime.*
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.layout.ContentScale
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//import androidx.lifecycle.viewmodel.compose.viewModel
//import coil.compose.AsyncImage
//import com.example.kpappercutting.data.model.Post
//import com.example.kpappercutting.ui.ambientShadow
//
//@Composable
//fun CommunityScreen(
//    viewModel: CommunityViewModel = viewModel(),
//    //增加回调
//    onNavigateToPublish: () -> Unit
//) {
//    val uiState = viewModel.uiState
//
//    Box(modifier = Modifier.fillMaxSize()) {
//        Column(
//            modifier = Modifier.fillMaxSize().background(Color(0xFFFDF8F2))
//        ) {
//            // 1. TabBar
//            TabRow(
//                selectedTabIndex = uiState.selectedTabIndex,
//                containerColor = Color.Transparent,
//                contentColor = Color(0xFFB02621),
//                divider = {},
//                indicator = { tabPositions ->
//                    if (uiState.selectedTabIndex < tabPositions.size) {
//                        TabRowDefaults.SecondaryIndicator(
//                            modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTabIndex]).padding(horizontal = 60.dp),
//                            color = Color(0xFFB02621), height = 3.dp
//                        )
//                    }
//                }
//            ) {
//                uiState.tabs.forEachIndexed { index, title ->
//                    Tab(
//                        selected = uiState.selectedTabIndex == index,
//                        onClick = { viewModel.selectTab(index) },
//                        text = {
//                            Text(text = title, fontSize = 18.sp, color = if (uiState.selectedTabIndex == index) Color(0xFF333333) else Color.Gray,
//                                fontWeight = if (uiState.selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal)
//                        }
//                    )
//                }
//            }
//
//            // 2. 内容列表
//            Box(modifier = Modifier.fillMaxSize()) {
//                when (uiState.selectedTabIndex) {
//                    0 -> TrendsList(posts = uiState.postList)
//                    1 -> MarketPlaceholder()
//                }
//            }
//        }
//
//        // 3. 发布按钮 (FAB)
//        if (uiState.selectedTabIndex == 0) {
//            FloatingActionButton(
//                onClick = onNavigateToPublish, // 绑定跳转
//                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 32.dp).size(56.dp),
//                shape = CircleShape,
//                containerColor = Color(0xFFB02621),
//                contentColor = Color.White
//            ) {
//                Icon(Icons.Default.Add, contentDescription = "发布", modifier = Modifier.size(30.dp))
//            }
//        }
//    }
//}
//
//@Composable
//fun TrendsList(posts: List<Post>) {
//    LazyColumn(
//        modifier = Modifier.fillMaxSize(),
//        contentPadding = PaddingValues(16.dp),
//        verticalArrangement = Arrangement.spacedBy(16.dp)
//    ) {
//        items(posts) { post -> PostItemCard(post) }
//        item { Spacer(modifier = Modifier.height(100.dp)) }
//    }
//}
//
//@Composable
//fun PostItemCard(
//    post: Post,
//    onLikeClick: () -> Unit = {} // 【新增】回调
//) {
//    Card(
//        modifier = Modifier.fillMaxWidth().ambientShadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp)),
//        colors = CardDefaults.cardColors(containerColor = Color.White),
//        shape = RoundedCornerShape(16.dp)
//    ) {
//        Column(modifier = Modifier.padding(16.dp)) {
//            Row(verticalAlignment = Alignment.CenterVertically) {
//                // 修改点：从 post.author 中获取头像和昵称
//                AsyncImage(
//                    model = post.author.avatarUrl,
//                    contentDescription = null,
//                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFE0E0E0)),
//                    contentScale = ContentScale.Crop
//                )
//                Spacer(modifier = Modifier.width(12.dp))
//                Column {
//                    Text(text = post.author.nickname, fontWeight = FontWeight.Bold, fontSize = 14.sp)
//                    Text(text = "来自剪纸社区", color = Color.Gray, fontSize = 12.sp)
//                }
//            }
//            Spacer(modifier = Modifier.height(12.dp))
//            Text(text = post.content, fontSize = 14.sp, lineHeight = 20.sp, color = Color(0xFF333333))
//            if (!post.imageUrl.isNullOrEmpty()) {
//                Spacer(modifier = Modifier.height(12.dp))
//                AsyncImage(
//                    model = post.imageUrl, contentDescription = null,
//                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).clip(RoundedCornerShape(8.dp)),
//                    contentScale = ContentScale.FillWidth
//                )
//            }
//            Spacer(modifier = Modifier.height(16.dp))
//            // --- 互动栏 ---
//            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
//                InteractionButton(icon = "💬", count = post.commentCount.toString())
//
//                // 【修改】点赞按钮
//                InteractionButton(
//                    icon = if (post.isLiked) "❤️" else "🤍",
//                    count = post.likeCount.toString(),
//                    textColor = if (post.isLiked) Color(0xFFB02621) else Color.Gray,
//                    onClick = onLikeClick
//                )
//
//                InteractionButton(icon = "📤", count = "分享")
//            }
//        }
//    }
//}
//
//@Composable
//fun InteractionButton(
//    icon: String,
//    count: String,
//    textColor: Color = Color.Gray,
//    onClick: () -> Unit = {}
//) {
//    Row(
//        verticalAlignment = Alignment.CenterVertically,
//        modifier = Modifier.clickable { onClick() }.padding(4.dp) // 增加点击区域
//    ) {
//        Text(text = icon, fontSize = 16.sp)
//        Spacer(modifier = Modifier.width(4.dp))
//        Text(text = count, fontSize = 13.sp, color = textColor)
//    }
//}
//
//@Composable
//fun MarketPlaceholder() {
//    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
//        Text(text = "云市板块开发中...", color = Color.Gray)
//    }
//}

package com.example.kpappercutting.ui.features.community

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import com.example.kpappercutting.ui.ambientShadow

@Composable
fun CommunityScreen(
    viewModel: CommunityViewModel = viewModel(),
    onNavigateToPublish: () -> Unit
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
                    // 【修正点】：将 viewModel 传入 TrendsList
                    0 -> TrendsList(posts = uiState.postList, viewModel = viewModel)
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
fun TrendsList(posts: List<Post>, viewModel: CommunityViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(posts) { post ->
            // 【修正点】：在这里给 PostItemCard 绑定具体的点击逻辑
            PostItemCard(
                post = post,
                onLikeClick = { viewModel.toggleLike(post.id) }
            )
        }
        item { Spacer(modifier = Modifier.height(100.dp)) }
    }
}

@Composable
fun PostItemCard(
    post: Post,
    onLikeClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth().ambientShadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = post.author.avatarUrl,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFE0E0E0)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(text = post.author.nickname, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(text = "来自剪纸社区", color = Color.Gray, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = post.content, fontSize = 14.sp, lineHeight = 20.sp, color = Color(0xFF333333))
            if (!post.imageUrl.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                AsyncImage(
                    model = post.imageUrl, contentDescription = null,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).clip(RoundedCornerShape(8.dp)),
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