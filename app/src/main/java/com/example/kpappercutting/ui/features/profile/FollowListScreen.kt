package com.example.kpappercutting.ui.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.ui.components.AppAsyncImage
import com.example.kpappercutting.R
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.theme.PaperRed
import kotlinx.coroutines.launch

@Composable
fun FollowListScreen(
    profileUser: UserProfile,
    initialTab: FollowListTab,
    onBack: () -> Unit,
    onUserClick: (UserProfile) -> Unit,
    onRelationsChanged: () -> Unit,
    viewModel: FollowListViewModel = viewModel()
) {
    val uiState = viewModel.uiState
    val tabs = listOf("关注", "粉丝")
    val initialPage = if (initialTab == FollowListTab.Following) 0 else 1
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(profileUser.id) {
        viewModel.load(profileUser)
    }

    LaunchedEffect(profileUser.id, initialTab) {
        val targetPage = if (initialTab == FollowListTab.Following) 0 else 1
        if (pagerState.currentPage != targetPage) {
            pagerState.scrollToPage(targetPage)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDF8F2))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back),
                    contentDescription = "返回",
                    tint = Color(0xFF5D4037)
                )
            }
            Text(
                text = profileUser.nickname.ifEmpty { profileUser.username },
                color = Color(0xFF333333),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = viewModel::refresh) {
                Text("刷新", color = PaperRed, fontSize = 14.sp)
            }
        }

        TabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = Color.Transparent,
            contentColor = PaperRed,
            divider = {},
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier
                        .tabIndicatorOffset(tabPositions[pagerState.currentPage])
                        .padding(horizontal = 64.dp),
                    color = PaperRed,
                    height = 3.dp
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    text = {
                        Text(
                            text = title,
                            fontSize = 17.sp,
                            fontWeight = if (pagerState.currentPage == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (pagerState.currentPage == index) Color(0xFF333333) else Color.Gray
                        )
                    }
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            if (page == 0) {
                FollowUserList(
                    users = uiState.followingUsers,
                    isLoading = uiState.isFollowingLoading,
                    emptyText = "暂无关注",
                    mode = FollowListTab.Following,
                    viewingOwnList = profileUser.id == UserSession.currentUser?.id,
                    updatingUserIds = uiState.updatingUserIds,
                    onUserClick = onUserClick,
                    onToggleFollow = { user ->
                        viewModel.toggleFollow(
                            targetUser = user,
                            onChanged = onRelationsChanged
                        )
                    }
                )
            } else {
                FollowUserList(
                    users = uiState.followerUsers,
                    isLoading = uiState.isFollowersLoading,
                    emptyText = "暂无粉丝",
                    mode = FollowListTab.Followers,
                    viewingOwnList = profileUser.id == UserSession.currentUser?.id,
                    updatingUserIds = uiState.updatingUserIds,
                    onUserClick = onUserClick,
                    onToggleFollow = { user ->
                        viewModel.toggleFollow(
                            targetUser = user,
                            onChanged = onRelationsChanged
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun FollowUserList(
    users: List<UserProfile>,
    isLoading: Boolean,
    emptyText: String,
    mode: FollowListTab,
    viewingOwnList: Boolean,
    updatingUserIds: Set<Long>,
    onUserClick: (UserProfile) -> Unit,
    onToggleFollow: (UserProfile) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            isLoading -> CircularProgressIndicator(
                color = PaperRed,
                modifier = Modifier.align(Alignment.Center)
            )

            users.isEmpty() -> Text(
                text = emptyText,
                color = Color.Gray,
                fontSize = 14.sp,
                modifier = Modifier.align(Alignment.Center)
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(users, key = { it.id }) { user ->
                    FollowUserRow(
                        user = user,
                        mode = mode,
                        viewingOwnList = viewingOwnList,
                        isUpdating = user.id in updatingUserIds,
                        onUserClick = { onUserClick(user) },
                        onToggleFollow = { onToggleFollow(user) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FollowUserRow(
    user: UserProfile,
    mode: FollowListTab,
    viewingOwnList: Boolean,
    isUpdating: Boolean,
    onUserClick: () -> Unit,
    onToggleFollow: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .ambientShadow(elevation = 1.dp, shape = RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppAsyncImage(
                model = user.fullAvatarUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE0E0E0))
                    .clickable { onUserClick() },
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
                    .clickable { onUserClick() }
            ) {
                Text(
                    text = user.nickname.ifEmpty { user.username },
                    color = Color(0xFF333333),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                if (user.bio.isNotBlank()) {
                    Text(
                        text = user.bio,
                        color = Color.Gray,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            if (user.id != UserSession.currentUser?.id) {
                val label = when {
                    mode == FollowListTab.Following && viewingOwnList -> "取消关注"
                    mode == FollowListTab.Following && user.isFollowing -> "已关注"
                    mode == FollowListTab.Following -> "关注"
                    user.isFollowing -> "互相关注"
                    else -> "回关"
                }

                Button(
                    onClick = onToggleFollow,
                    enabled = !isUpdating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (user.isFollowing) Color(0xFFF4E8E2) else PaperRed,
                        contentColor = if (user.isFollowing) Color(0xFF8A3A32) else Color.White,
                        disabledContainerColor = Color(0xFFE6E0DC),
                        disabledContentColor = Color.Gray
                    ),
                    modifier = Modifier.height(34.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
