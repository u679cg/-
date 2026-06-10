package com.example.kpappercutting.ui.features.community

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUpOffAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.kpappercutting.ui.components.AppAsyncImage
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.Comment
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.ui.theme.BackgroundCream
import com.example.kpappercutting.ui.theme.PaperRed
import com.example.kpappercutting.R
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    post: Post,
    viewModel: CommunityViewModel,
    onBack: () -> Unit,
    onOpenDraftPost: (Post) -> Unit = {},
    targetCommentId: Long? = null,
    onAuthorClick: (UserProfile) -> Unit,
    autoFocusCommentInput: Boolean = false,
    onCommentInputFocusHandled: () -> Unit = {}
) {
    // 实时获取最新状态
    val postFromState = viewModel.resolvePost(post)
    var commentText by remember { mutableStateOf("") }
    val comments = viewModel.currentComments
    val topLevelComments = comments.filter { it.parentId == null }
    val repliesByParentId = comments.filter { it.parentId != null }.groupBy { it.parentId }
    val displayedComments = topLevelComments.flatMap { comment ->
        listOf(comment) + repliesByParentId[comment.id].orEmpty()
    }
    val listState = rememberLazyListState()
    val replyTarget = viewModel.replyTarget
    val currentUserId = UserSession.currentUser?.id
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val isEditing = commentText.isNotBlank()
    var previewImages by remember { mutableStateOf<List<String>?>(null) }
    var previewStartIndex by remember { mutableIntStateOf(0) }
    var showReportSheet by remember { mutableStateOf(false) }
    var reportCommentTarget by remember { mutableStateOf<Comment?>(null) }
    var highlightedCommentId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(post.id) {
        viewModel.clearReplyTarget()
        viewModel.loadComments(post.id)
    }

    LaunchedEffect(targetCommentId, displayedComments.size, viewModel.loadedCommentsPostId) {
        val targetId = targetCommentId ?: return@LaunchedEffect
        if (viewModel.loadedCommentsPostId != post.id) return@LaunchedEffect
        val targetIndex = displayedComments.indexOfFirst { it.id == targetId }
        if (targetIndex >= 0) {
            listState.animateScrollToItem((targetIndex + 1).coerceAtLeast(0))
            highlightedCommentId = targetId
            delay(1600)
            if (highlightedCommentId == targetId) highlightedCommentId = null
        } else {
            Toast.makeText(context, "目标评论已被删除", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(autoFocusCommentInput, post.id) {
        if (!autoFocusCommentInput) return@LaunchedEffect
        delay(250)
        focusRequester.requestFocus()
        keyboardController?.show()
        onCommentInputFocusHandled()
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
                            Icon(painter = painterResource(id = R.drawable.ic_back), "返回")
                        }
                    },
                    actions = {
                        var showMenu by remember { mutableStateOf(false) }
                        val isOwnPost = postFromState.author.id == currentUserId
                        Box {
                            IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, "更多") }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = Color(0xFFFFFBF7),
                                tonalElevation = 0.dp,
                                shadowElevation = 8.dp,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                if (isOwnPost) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "删除动态",
                                                color = Color(0xFF9D2520),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = Color(0xFF9D2520)
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            viewModel.deletePost(postFromState.id) { onBack() }
                                        }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "举报动态",
                                                color = Color(0xFF5D4E44),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Outlined.Flag,
                                                contentDescription = null,
                                                tint = PaperRed
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            showReportSheet = true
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
                state = listState,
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
                        onDraftClick = { onOpenDraftPost(postFromState) },
                        onImageClick = { urls, index ->
                            previewImages = urls
                            previewStartIndex = index
                        },
                        showCommentAction = false,
                        showLikeAction = false,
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
                    items(displayedComments, key = { it.id }) { comment ->
                        CommentItem(
                            comment = comment,
                            isReply = comment.parentId != null,
                            isHighlighted = highlightedCommentId == comment.id,
                            isMine = comment.author.id == currentUserId,
                            onReply = {
                                viewModel.startReply(comment)
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            },
                            onLike = { viewModel.toggleCommentLike(comment) },
                            onReport = { reportCommentTarget = comment },
                            onDelete = { viewModel.deleteComment(comment.id, postFromState.id) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = if (comment.parentId == null) 16.dp else 64.dp, end = 16.dp),
                            thickness = 0.5.dp,
                            color = Color(0xFFF0F0F0)
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding(),
            shadowElevation = 16.dp,
            color = Color.White
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .navigationBarsPadding()
            ) {
                val actionGroupWidth = 128.dp
                val sendButtonWidth = 58.dp
                val gap = 8.dp
                val animationSpec = tween<androidx.compose.ui.unit.Dp>(
                    durationMillis = 220,
                    easing = FastOutSlowInEasing
                )
                val inputWidth by animateDpAsState(
                    targetValue = if (isEditing) maxWidth - sendButtonWidth - gap else maxWidth - actionGroupWidth,
                    animationSpec = animationSpec,
                    label = "commentInputWidth"
                )
                val sendOffset by animateDpAsState(
                    targetValue = if (isEditing) inputWidth + gap else maxWidth,
                    animationSpec = animationSpec,
                    label = "sendButtonOffset"
                )
                val actionOffset by animateDpAsState(
                    targetValue = if (isEditing) maxWidth + 24.dp else maxWidth - actionGroupWidth,
                    animationSpec = animationSpec,
                    label = "detailActionOffset"
                )

                Box(modifier = Modifier.fillMaxWidth().height(40.dp)) {
                    BasicTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        modifier = Modifier
                            .width(inputWidth)
                            .height(40.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFFF5F5F5))
                            .focusRequester(focusRequester),
                        textStyle = TextStyle(
                            color = Color(0xFF333333),
                            fontSize = 14.sp
                        ),
                        singleLine = true,
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 18.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (commentText.isBlank()) {
                                    Text(
                                        text = replyTarget?.let { "回复 @${it.nickname}" } ?: "发表你的评论...",
                                        color = Color.Gray,
                                        fontSize = 14.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    TextButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                val target = replyTarget
                                viewModel.addComment(
                                    postId = postFromState.id,
                                    content = commentText,
                                    parentCommentId = target?.parentCommentId,
                                    replyToCommentId = target?.commentId
                                ) {
                                    commentText = ""
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            }
                        },
                        enabled = commentText.isNotBlank(),
                        modifier = Modifier
                            .offset(x = sendOffset)
                            .width(sendButtonWidth)
                            .height(40.dp)
                            .graphicsLayer { alpha = if (isEditing) 1f else 0f },
                        contentPadding = PaddingValues(horizontal = 0.dp)
                    ) {
                        Text("发送", color = PaperRed, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier
                            .offset(x = actionOffset)
                            .width(actionGroupWidth)
                            .height(40.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DetailActionButton(
                            icon = if (postFromState.isLiked) Icons.Outlined.ThumbUp else Icons.Outlined.ThumbUpOffAlt,
                            count = postFromState.likeCount.toString(),
                            tint = if (postFromState.isLiked) PaperRed else Color(0xFF777777),
                            onClick = { viewModel.toggleLike(postFromState) }
                        )
                        DetailActionButton(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            count = postFromState.commentCount.toString(),
                            onClick = {
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            }
                        )
                        DetailActionButton(
                            icon = Icons.Outlined.Share,
                            count = "0",
                            onClick = {}
                        )
                    }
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

        if (showReportSheet) {
            ReportPostSheet(
                post = postFromState,
                onDismissRequest = { showReportSheet = false },
                onSubmit = { reason, description ->
                    viewModel.reportPost(
                        postId = postFromState.id,
                        reason = reason,
                        description = description,
                        onSuccess = {
                            showReportSheet = false
                            Toast.makeText(context, "举报已提交，我们会尽快复审", Toast.LENGTH_SHORT).show()
                        },
                        onError = { message ->
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            )
        }

        reportCommentTarget?.let { comment ->
            ReportCommentSheet(
                comment = comment,
                onDismissRequest = { reportCommentTarget = null },
                onSubmit = { reason, description ->
                    viewModel.reportComment(
                        commentId = comment.id,
                        reason = reason,
                        description = description,
                        onSuccess = {
                            reportCommentTarget = null
                            Toast.makeText(context, "举报已提交，我们会尽快复审", Toast.LENGTH_SHORT).show()
                        },
                        onError = { message ->
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReportPostSheet(
    post: Post,
    onDismissRequest: () -> Unit,
    onSubmit: (reason: String, description: String) -> Unit
) {
    val reasons = listOf("垃圾广告", "违法违规", "侵权抄袭", "恶意攻击", "虚假内容", "其他")
    var selectedReason by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color(0xFFFFFBF7),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(42.dp)
                    .height(5.dp)
                    .background(Color(0xFFD7D0C9), CircleShape)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "举报动态",
                color = Color(0xFF2A211D),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "请选择最符合的原因，平台会结合动态内容进行复审。",
                color = Color(0xFF7D6E66),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = BackgroundCream,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFFE8D9CC))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = post.author.nickname,
                        color = Color(0xFF5D4E44),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = post.content.ifBlank { "该动态暂无文字内容" },
                        color = Color(0xFF4D4038),
                        fontSize = 13.sp,
                        maxLines = 3
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text("举报原因", color = Color(0xFF2A211D), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reasons.forEach { reason ->
                    FilterChip(
                        selected = selectedReason == reason,
                        onClick = { selectedReason = reason },
                        label = { Text(reason) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PaperRed.copy(alpha = 0.12f),
                            selectedLabelColor = PaperRed,
                            containerColor = Color.White,
                            labelColor = Color(0xFF5D4E44)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedReason == reason,
                            borderColor = Color(0xFFE8D9CC),
                            selectedBorderColor = PaperRed
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(500) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                maxLines = 6,
                placeholder = { Text("补充说明（选填）", color = Color(0xFF9D9188)) },
                supportingText = { Text("${description.length}/500") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PaperRed,
                    unfocusedBorderColor = Color(0xFFE1D3C6),
                    focusedTextColor = Color(0xFF2A211D),
                    unfocusedTextColor = Color(0xFF2A211D),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF5D4E44)),
                    border = BorderStroke(1.dp, Color(0xFFE1D3C6))
                ) {
                    Text("取消")
                }
                Button(
                    onClick = { onSubmit(selectedReason, description) },
                    enabled = selectedReason.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaperRed,
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFFE1D3C6),
                        disabledContentColor = Color(0xFF9D9188)
                    )
                ) {
                    Text("提交举报")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReportCommentSheet(
    comment: Comment,
    onDismissRequest: () -> Unit,
    onSubmit: (reason: String, description: String) -> Unit
) {
    val reasons = listOf("垃圾广告", "违法违规", "恶意攻击", "引战刷屏", "不友善内容", "其他")
    var selectedReason by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color(0xFFFFFBF7),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(42.dp)
                    .height(5.dp)
                    .background(Color(0xFFD7D0C9), CircleShape)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text("举报评论", color = Color(0xFF2A211D), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("请选择最符合的原因，平台会结合评论上下文进行复审。", color = Color(0xFF7D6E66), fontSize = 13.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = BackgroundCream,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFFE8D9CC))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(comment.author.nickname, color = Color(0xFF5D4E44), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(comment.content, color = Color(0xFF4D4038), fontSize = 13.sp, maxLines = 4)
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text("举报原因", color = Color(0xFF2A211D), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reasons.forEach { reason ->
                    FilterChip(
                        selected = selectedReason == reason,
                        onClick = { selectedReason = reason },
                        label = { Text(reason) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PaperRed.copy(alpha = 0.12f),
                            selectedLabelColor = PaperRed,
                            containerColor = Color.White,
                            labelColor = Color(0xFF5D4E44)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedReason == reason,
                            borderColor = Color(0xFFE8D9CC),
                            selectedBorderColor = PaperRed
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(500) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                maxLines = 6,
                placeholder = { Text("补充说明（选填）", color = Color(0xFF9D9188)) },
                supportingText = { Text("${description.length}/500") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PaperRed,
                    unfocusedBorderColor = Color(0xFFE1D3C6),
                    focusedTextColor = Color(0xFF2A211D),
                    unfocusedTextColor = Color(0xFF2A211D),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF5D4E44)),
                    border = BorderStroke(1.dp, Color(0xFFE1D3C6))
                ) {
                    Text("取消")
                }
                Button(
                    onClick = { onSubmit(selectedReason, description) },
                    enabled = selectedReason.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaperRed,
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFFE1D3C6),
                        disabledContentColor = Color(0xFF9D9188)
                    )
                ) {
                    Text("提交举报")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DetailActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: String,
    tint: Color = Color(0xFF777777),
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .padding(start = 8.dp)
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(text = count, color = tint, fontSize = 12.sp)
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
                AppAsyncImage(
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
    isReply: Boolean,
    isHighlighted: Boolean,
    isMine: Boolean,
    onReply: () -> Unit,
    onLike: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit
) {
    val containerColor = if (isHighlighted) Color(0xFFFFF1D6) else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor)
            .padding(start = if (isReply) 64.dp else 16.dp, top = 14.dp, end = 16.dp, bottom = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        AppAsyncImage(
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = comment.author.nickname,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF555555)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = comment.createTime.replace("T", " ").substring(0, 16),
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.weight(1f)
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
                } else {
                    IconButton(onClick = onReport, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = "举报评论",
                            tint = Color.LightGray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Text(
                text = comment.replyToUser?.takeIf { isReply }?.let { "回复 @${it.nickname}：${comment.content}" } ?: comment.content,
                fontSize = 14.sp,
                color = Color(0xFF333333),
                modifier = Modifier.padding(top = 4.dp),
                lineHeight = 20.sp
            )

            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onReply,
                    modifier = Modifier.height(28.dp),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
                ) {
                    Text("回复", color = Color(0xFF777777), fontSize = 12.sp)
                }
                TextButton(
                    onClick = onLike,
                    modifier = Modifier.height(28.dp),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = if (comment.isLiked) Icons.Outlined.ThumbUp else Icons.Outlined.ThumbUpOffAlt,
                        contentDescription = null,
                        tint = if (comment.isLiked) PaperRed else Color(0xFF777777),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = comment.likeCount.toString(),
                        color = if (comment.isLiked) PaperRed else Color(0xFF777777),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
