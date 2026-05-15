package com.example.kpappercutting.ui.features.community

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.Comment
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.model.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    post: Post,
    viewModel: CommunityViewModel,
    onBack: () -> Unit,
    onAuthorClick: (UserProfile) -> Unit
) {
    // 实时获取最新状态
    val postFromState = viewModel.resolvePost(post)
    var commentText by remember { mutableStateOf("") }
    val comments = viewModel.currentComments
    val currentUserId = UserSession.currentUser?.id
    val keyboardController = LocalSoftwareKeyboardController.current
    var previewImages by remember { mutableStateOf<List<String>?>(null) }
    var previewStartIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(post.id) {
        viewModel.loadComments(post.id)
    }

    // 整个页面的根容器
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(postFromState.author.id) {
                var horizontalDragAmount = 0f
                detectHorizontalDragGestures(
                    onDragStart = { horizontalDragAmount = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        horizontalDragAmount += dragAmount
                    },
                    onDragEnd = {
                        if (horizontalDragAmount < -120f) {
                            onAuthorClick(postFromState.author)
                        }
                    }
                )
            }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("动态详情", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            // 使用推荐的 AutoMirrored 版本
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                        }
                    },
                    actions = {
                        if (postFromState.author.id == currentUserId) {
                            var showMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, "更多") }
                                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("删除动态", color = Color.Red) },
                                        onClick = {
                                            showMenu = false
                                            viewModel.deletePost(postFromState.id) { onBack() }
                                        }
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
            }
        ) { paddingValues ->
            // 列表内容
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(Color(0xFFFDF8F2))
                    .padding(bottom = 80.dp) // 给底部悬浮输入框留出空间
            ) {
                item {
                    PostItemCard(
                        post = postFromState,
                        onAuthorClick = onAuthorClick,
                        onImageClick = { urls, index ->
                            previewImages = urls
                            previewStartIndex = index
                        },
                        onLikeClick = { viewModel.toggleLike(postFromState) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(thickness = 1.dp, color = Color(0xFFEEEEEE))
                    Text(
                        text = "全部评论 (${comments.size})",
                        modifier = Modifier.padding(16.dp),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (comments.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            Text("暂无评论，快来抢沙发吧~", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                } else {
                    items(comments) { comment ->
                        CommentItem(
                            comment = comment,
                            isMine = comment.author.id == currentUserId,
                            onDelete = { viewModel.deleteComment(comment.id, postFromState.id) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = Color(0xFFF0F0F0)
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }

        // 悬浮在底部的输入框，处于 BoxScope 中，align 才能生效
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter) // 必须在 Box 内部
                .fillMaxWidth()
                .imePadding(),
            shadowElevation = 16.dp,
            color = Color.White
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("发表你的评论...", fontSize = 14.sp) },
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFF5F5F5),
                        unfocusedContainerColor = Color(0xFFF5F5F5),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            viewModel.addComment(postFromState.id, commentText) {
                                commentText = ""
                                keyboardController?.hide()
                            }
                        }
                    },
                    enabled = commentText.isNotBlank()
                ) {
                    Text("发送", color = Color(0xFFB02621), fontWeight = FontWeight.Bold)
                }
            }
        }

        previewImages?.let { images ->
            ImagePreviewDialog(
                imageUrls = images,
                initialPage = previewStartIndex,
                onDismiss = { previewImages = null }
            )
        }
    }
}

@Composable
private fun ImagePreviewDialog(
    imageUrls: List<String>,
    initialPage: Int,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, imageUrls.lastIndex),
        pageCount = { imageUrls.size }
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                AsyncImage(
                    model = imageUrls[page],
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    contentScale = ContentScale.Fit
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.White)
            }

            Text(
                text = "${pagerState.currentPage + 1}/${imageUrls.size}",
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 20.dp)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun CommentItem(
    comment: Comment,
    isMine: Boolean,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        AsyncImage(
            model = comment.author.fullAvatarUrl,
            contentDescription = null,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.LightGray),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = comment.author.nickname,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF555555)
                )

                if (isMine) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "删除评论",
                            tint = Color.LightGray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Text(
                text = comment.content,
                fontSize = 14.sp,
                color = Color(0xFF333333),
                modifier = Modifier.padding(top = 4.dp),
                lineHeight = 20.sp
            )

            Text(
                text = comment.createTime.replace("T", " ").substring(0, 16),
                fontSize = 11.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
