package com.example.kpappercutting.ui.features.home

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kpappercutting.ui.components.AppAsyncImage
import com.example.kpappercutting.R
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.InteractionNotification
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.ui.theme.BackgroundCream
import com.example.kpappercutting.ui.theme.PaperRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun NotificationMessageScreen(
    onBack: () -> Unit,
    onReadStateChanged: () -> Unit = {},
    onNotificationClick: (InteractionNotification) -> Unit = {}
) {
    val context = LocalContext.current
    val apiService = remember { ApiService.create() }
    var messages by remember { mutableStateOf<List<InteractionNotification>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableStateOf(NotificationFilter.All) }
    val visibleMessages = messages.filter { message ->
        selectedFilter.matches(message.type)
    }

    LaunchedEffect(UserSession.currentUser?.id) {
        val userId = UserSession.currentUser?.id ?: return@LaunchedEffect
        isLoading = true
        val result = runCatching {
            withContext(Dispatchers.IO) {
                val response = apiService.getNotifications(userId)
                if (!response.isSuccessful) {
                    throw IllegalStateException("消息加载失败：${response.code()}")
                }
                response.body().orEmpty()
            }
        }
        result.fold(
            onSuccess = { loadedMessages -> messages = loadedMessages },
            onFailure = { throwable ->
                Toast.makeText(context, throwable.message ?: "消息加载失败", Toast.LENGTH_SHORT).show()
            }
        )
        isLoading = false
        if (result.isSuccess) {
            withContext(Dispatchers.IO) {
                apiService.markNotificationsRead(userId)
            }
            onReadStateChanged()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back),
                    contentDescription = "返回",
                    tint = Color(0xFF2A211D)
                )
            }
            Text(
                text = "互动消息",
                color = Color(0xFF2A211D),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (!isLoading && messages.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotificationFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PaperRed.copy(alpha = 0.12f),
                            selectedLabelColor = PaperRed,
                            containerColor = Color.White,
                            labelColor = Color(0xFF6E5C50)
                        )
                    )
                }
            }
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PaperRed)
                }
            }

            messages.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("暂无互动消息", color = Color(0xFF8A7A68), fontSize = 15.sp)
                }
            }

            visibleMessages.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("当前分类暂无消息", color = Color(0xFF8A7A68), fontSize = 15.sp)
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(visibleMessages, key = { it.id }) { message ->
                        NotificationMessageItem(
                            message = message,
                            onClick = { onNotificationClick(message) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationMessageItem(
    message: InteractionNotification,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .clickable(enabled = message.postId != null, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppAsyncImage(
            model = message.actor?.fullAvatarUrl,
            contentDescription = null,
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(Color(0xFFEFE8DE)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = message.actor?.nickname?.takeIf { it.isNotBlank() } ?: "用户",
                color = Color(0xFF222222),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = messageText(message),
                color = Color(0xFF333333),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                maxLines = if (message.type == "COMMENT") 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        AppAsyncImage(
            model = message.fullPostImageUrl,
            contentDescription = null,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFF3E9DD)),
            contentScale = ContentScale.Crop
        )
    }
    HorizontalDivider(color = Color(0xFFECE6DF), thickness = 0.7.dp)
}

private fun messageText(message: InteractionNotification): String {
    val date = formatMessageDate(message.createTime)
    return when (message.type) {
        "COMMENT" -> "评论了你的作品：${message.commentContent.orEmpty()} $date"
        "COMMENT_REPLY" -> "回复了你：${message.commentContent.orEmpty()} $date"
        "COMMENT_LIKE" -> "赞了你的评论 $date"
        else -> "赞了你的作品 $date"
    }
}

private enum class NotificationFilter(val label: String) {
    All("全部"),
    PostLike("作品赞"),
    Comment("评论"),
    Reply("回复"),
    CommentLike("评论赞");

    fun matches(type: String): Boolean {
        return when (this) {
            All -> true
            PostLike -> type == "LIKE"
            Comment -> type == "COMMENT"
            Reply -> type == "COMMENT_REPLY"
            CommentLike -> type == "COMMENT_LIKE"
        }
    }
}

private fun formatMessageDate(createTime: String): String {
    return runCatching {
        val parsed = LocalDateTime.parse(createTime.substringBefore("."))
        parsed.format(DateTimeFormatter.ofPattern("MM月dd日"))
    }.getOrElse {
        createTime.replace("T", " ").take(10)
    }
}
