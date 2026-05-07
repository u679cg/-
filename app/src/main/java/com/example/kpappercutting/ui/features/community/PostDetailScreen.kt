package com.example.kpappercutting.ui.features.community


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.Comment
import com.example.kpappercutting.data.model.Post

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    post: Post,
    viewModel: CommunityViewModel,
    onBack: () -> Unit
) {
    var commentText by remember { mutableStateOf("") }
    // 注意：这里的 comments 必须观察 viewModel 中的状态
    val comments = viewModel.currentComments
    val currentUserId = UserSession.currentUser?.id

    // 进入页面时，根据当前动态 ID 加载评论列表
    LaunchedEffect(post.id) {
        viewModel.loadComments(post.id)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("动态详情", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    // 如果当前登录用户是发布者，显示更多菜单（删除功能）
                    if (post.author.id == currentUserId) {
                        var showMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "更多")
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("删除动态", color = Color.Red) },
                                    onClick = {
                                        showMenu = false
                                        viewModel.deletePost(post.id) {
                                            onBack() // 删除成功后返回列表页
                                        }
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            // 底部评论输入框
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp,
                color = Color.White
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .navigationBarsPadding() // 适配全面屏底部遮挡
                        .imePadding(), // 适配键盘弹出
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("发表你的评论...", fontSize = 14.sp) },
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
                                viewModel.addComment(post.id, commentText) {
                                    commentText = "" // 发送成功清空输入框
                                }
                            }
                        },
                        enabled = commentText.isNotBlank()
                    ) {
                        Text("发送", color = Color(0xFFB02621), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFFFDF8F2))
        ) {
            // 1. 动态详情头部（直接复用之前的 PostItemCard）
            item {
                PostItemCard(
                    post = post,
                    onLikeClick = { viewModel.toggleLike(post.id) }
                )

                // 分割线
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(thickness = 1.dp, color = Color(0xFFEEEEEE))

                Text(
                    text = "全部评论 (${comments.size})",
                    modifier = Modifier.padding(16.dp),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )
            }

            // 2. 评论列表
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
                        onDelete = { viewModel.deleteComment(comment.id, post.id) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = Color(0xFFF0F0F0)
                    )
                }
            }

            // 底部留白，防止内容被输入框遮挡
            item { Spacer(modifier = Modifier.height(16.dp)) }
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
        // 评论者头像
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

                // 如果是自己的评论，显示删除小图标
                if (isMine) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(24.dp)
                    ) {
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