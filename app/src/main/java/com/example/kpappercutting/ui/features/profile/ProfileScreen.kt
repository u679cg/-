package com.example.kpappercutting.ui.features.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kpappercutting.data.PrefsHelper
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.ui.features.community.PostItemCard
import com.example.kpappercutting.ui.features.creation.SavedCreationDraftSummary
import com.example.kpappercutting.ui.features.creation.toBitmapOrNull
import com.example.kpappercutting.ui.theme.ProfileDarkBg
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onNavigateToEdit: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToFollowList: (FollowListTab) -> Unit,
    onNavigateToDetail: (Post) -> Unit,
    onOpenLocalDraft: (String) -> Unit,
    onToggleLike: (Post) -> Unit,
    resolvePost: (Post) -> Post = { it },
    refreshKey: Int
) {
    val uiState = viewModel.uiState
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val density = LocalDensity.current
    val apiService = remember { ApiService.create() }
    val prefsHelper = remember { PrefsHelper(context) }

    // --- 核心尺寸参数 ---
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val toolbarHeight = 56.dp
    val maxHeaderHeight = 240.dp + statusBarHeight // Header 完全展开的总高度
    val minHeaderHeight = toolbarHeight + statusBarHeight // Header 折叠后的吸顶高度

    val maxHeaderHeightPx = with(density) { maxHeaderHeight.toPx() }
    val minHeaderHeightPx = with(density) { minHeaderHeight.toPx() }
    val scrollRange = maxHeaderHeightPx - minHeaderHeightPx // 可滑动的总范围

    // 记录当前的折叠偏移量 (0f 代表完全展开，-scrollRange 代表完全折叠)
    val headerOffsetHeightPx = remember { mutableFloatStateOf(0f) }

    // --- 嵌套滚动逻辑优化 ---
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            // 在子组件（LazyColumn）滚动之前调用
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                // 向上滑 (delta < 0)：优先由 Header 消费，执行折叠动画
                return if (delta < 0) {
                    val oldOffset = headerOffsetHeightPx.floatValue
                    val newOffset = (oldOffset + delta).coerceIn(-scrollRange, 0f)
                    headerOffsetHeightPx.floatValue = newOffset
                    // 返回消费掉的位移（即 Header 移动了多少）
                    Offset(x = 0f, y = newOffset - oldOffset)
                } else {
                    // 向下滑时，PreScroll 不处理，让列表先自己滚动回到顶部
                    Offset.Zero
                }
            }

            // 在子组件（LazyColumn）滚动之后调用
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                // 向下滑 (delta > 0)：当列表已经滚动到顶部无法再滑时（available.y 还有剩余），再由 Header 消费去执行展开
                return if (delta > 0) {
                    val oldOffset = headerOffsetHeightPx.floatValue
                    val newOffset = (oldOffset + delta).coerceIn(-scrollRange, 0f)
                    headerOffsetHeightPx.floatValue = newOffset
                    Offset(x = 0f, y = newOffset - oldOffset)
                } else {
                    Offset.Zero
                }
            }
        }
    }

    // 图片上传逻辑（保持原样）
    fun upload(uri: Uri, type: String) {
        scope.launch {
            try {
                val file = uriToFile(context, uri)
                val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                val imagePart = MultipartBody.Part.createFormData("image", file.name, requestFile)
                val typePart = type.toRequestBody("text/plain".toMediaTypeOrNull())
                val response = apiService.uploadImage(UserSession.currentUser!!.id, typePart, imagePart)
                if (response.isSuccessful) {
                    val updatedUser = response.body()
                    UserSession.currentUser = updatedUser
                    if (updatedUser != null) prefsHelper.saveUser(updatedUser)
                    viewModel.refreshState()
                    Toast.makeText(context, "${if(type=="avatar") "头像" else "背景"}上传成功", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "上传错误", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val avatarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { upload(it, "avatar") }
    }
    val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { upload(it, "background") }
    }

    LaunchedEffect(refreshKey) {
        viewModel.refreshState()
        viewModel.refreshDrafts(context)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshDrafts(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDF8F2))
            .nestedScroll(nestedScrollConnection) // 挂载滚动监听
    ) {
        // 1. 背景层 (随位移平移)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(maxHeaderHeight)
                .offset { IntOffset(0, headerOffsetHeightPx.floatValue.roundToInt()) }
        ) {
            Box(modifier = Modifier
                .fillMaxSize()
                .background(ProfileDarkBg)
                .clickable { backgroundLauncher.launch("image/*") }
            ) {
                if (uiState.backgroundUrl.isNotEmpty()) {
                    AsyncImage(
                        model = uiState.backgroundUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Box(modifier = Modifier.matchParentSize().background(
                    Brush.verticalGradient(listOf(Color.Black.copy(0.5f), Color.Transparent, Color.Black.copy(0.5f)))
                ))
            }
        }

        // 2. 个人信息内容层 (随位移变淡消失)
        val infoAlpha = 1f + (headerOffsetHeightPx.floatValue / scrollRange)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(maxHeaderHeight)
                .offset { IntOffset(0, headerOffsetHeightPx.floatValue.roundToInt()) }
                .graphicsLayer { alpha = infoAlpha.coerceIn(0f, 1f) }
        ) {
            ProfileHeaderSection(
                viewModel = viewModel,
                onNavigateToEdit = onNavigateToEdit,
                onNavigateToFollowList = onNavigateToFollowList,
                onAvatarClick = { avatarLauncher.launch("image/*") },
                onNavigateToSettings = onNavigateToSettings
            )
        }

        // 3. 作品列表及 Tab 区域 (核心修改点：起始 Y 始终紧贴 Header 底部)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset {
                    IntOffset(
                        x = 0,
                        y = (maxHeaderHeightPx + headerOffsetHeightPx.floatValue).roundToInt()
                    )
                }
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(Color(0xFFFDF8F2))
        ) {
            ProfileContentSection(
                viewModel = viewModel,
                onNavigateToDetail = onNavigateToDetail,
                onOpenLocalDraft = onOpenLocalDraft,
                onDeleteDraft = { draftId -> viewModel.deleteDraft(context, draftId) },
                onToggleLike = onToggleLike,
                resolvePost = resolvePost
            )
        }

        // 4. 顶部常驻状态栏 (折叠后显示)
        val topBarAlpha = (-headerOffsetHeightPx.floatValue / scrollRange).coerceIn(0f, 1f)
        if (topBarAlpha > 0.1f) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = topBarAlpha },
                color = Color(0xFFFDF8F2),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .height(toolbarHeight)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = uiState.avatarUrl,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(text = uiState.nickname, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5D4037))
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, null, tint = Color(0xFF5D4037))
                    }
                }
            }
        }
    }
}

// 以下组件保持你的逻辑，优化了局部间距和滚动内边距
@Composable
fun ProfileHeaderSection(
    viewModel: ProfileViewModel,
    onNavigateToEdit: () -> Unit,
    onNavigateToFollowList: (FollowListTab) -> Unit,
    onAvatarClick: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val uiState = viewModel.uiState
    Column(modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier
                .size(80.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.2f))
                .clickable { onAvatarClick() },
                contentAlignment = Alignment.Center
            ) {
                if (uiState.avatarUrl.isNotEmpty()) {
                    AsyncImage(model = uiState.avatarUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = uiState.nickname, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onNavigateToEdit() })
                Text(text = "账号：${uiState.username}", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                if (uiState.region.isNotEmpty()) {
                    Text(text = "地区：${uiState.region}", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = uiState.bio.ifEmpty { "点击填写简介" }, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, modifier = Modifier.clickable { onNavigateToEdit() })
        Spacer(modifier = Modifier.height(24.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row {
                StatItem(
                    count = uiState.followingCount.toString(),
                    label = "关注",
                    onClick = { onNavigateToFollowList(FollowListTab.Following) }
                )
                Spacer(modifier = Modifier.width(20.dp))
                StatItem(
                    count = uiState.followerCount.toString(),
                    label = "粉丝",
                    onClick = { onNavigateToFollowList(FollowListTab.Followers) }
                )
                Spacer(modifier = Modifier.width(20.dp))
                StatItem(uiState.likedCount.toString(), "获赞")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onNavigateToEdit, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)), modifier = Modifier.height(32.dp)) {
                    Text("编辑资料", fontSize = 12.sp, color = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(modifier = Modifier.size(32.dp).clip(CircleShape).clickable { onNavigateToSettings() }, color = Color.White.copy(alpha = 0.2f)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Settings, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }
}

@Composable
fun ProfileContentSection(
    viewModel: ProfileViewModel,
    onNavigateToDetail: (Post) -> Unit,
    onOpenLocalDraft: (String) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onToggleLike: (Post) -> Unit,
    resolvePost: (Post) -> Post = { it }
) {
    val uiState = viewModel.uiState
    val tabs = listOf("草稿", "作品", "我的喜欢")
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = uiState.selectedTabIndex,
            containerColor = Color.Transparent,
            contentColor = Color(0xFF5D4037),
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTabIndex]).padding(horizontal = 60.dp),
                    color = Color(0xFFB02621), height = 2.dp
                )
            },
            divider = {}
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = uiState.selectedTabIndex == index,
                    onClick = { viewModel.selectTab(index) },
                    text = { Text(text = title, fontSize = 16.sp, fontWeight = if (uiState.selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            when (uiState.selectedTabIndex) {
                0 -> DraftList(
                    drafts = viewModel.drafts,
                    onOpenLocalDraft = onOpenLocalDraft,
                    onDeleteDraft = onDeleteDraft
                )
                else -> {
                    val currentList = if (uiState.selectedTabIndex == 1) viewModel.userPosts else viewModel.likedPosts
                    if (currentList.isEmpty()) {
                        Text("暂无数据", modifier = Modifier.align(Alignment.Center).padding(top = 100.dp), color = Color.Gray)
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            // 底部内边距留出底部导航栏的空间
                            contentPadding = PaddingValues(bottom = 100.dp, start = 16.dp, end = 16.dp, top = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(currentList) { post ->
                                val resolvedPost = resolvePost(post)
                                PostItemCard(
                                    post = resolvedPost,
                                    modifier = Modifier.clickable { onNavigateToDetail(resolvedPost) },
                                    onLikeClick = { onToggleLike(resolvedPost) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DraftList(
    drafts: List<SavedCreationDraftSummary>,
    onOpenLocalDraft: (String) -> Unit,
    onDeleteDraft: (String) -> Unit
) {
    if (drafts.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("暂无草稿", color = Color.Gray)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp, start = 16.dp, end = 16.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(drafts, key = { it.id }) { draft ->
            DraftItemCard(
                draft = draft,
                onOpen = { onOpenLocalDraft(draft.id) },
                onDelete = { onDeleteDraft(draft.id) }
            )
        }
    }
}

@Composable
private fun DraftItemCard(
    draft: SavedCreationDraftSummary,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val previewBitmap = remember(draft.previewImageBase64) {
        draft.previewImageBase64.toBitmapOrNull()
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpen() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF4ECE4)),
                contentAlignment = Alignment.Center
            ) {
                if (previewBitmap != null) {
                    AsyncImage(
                        model = previewBitmap,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("草稿", color = Color(0xFFB02621), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = draft.title,
                    color = Color(0xFF3E3028),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "更新于 ${formatDraftTime(draft.updatedAtMillis)}",
                    color = Color(0xFF8F8178),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "继续剪刻",
                    color = Color(0xFFB02621),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "删除草稿", tint = Color(0xFF9D2520))
            }
        }
    }
}

private fun formatDraftTime(timestamp: Long): String {
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
}

@Composable
fun StatItem(count: String, label: String, onClick: (() -> Unit)? = null) {
    Column(
        modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = count, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(text = label, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
    }
}

fun uriToFile(context: android.content.Context, uri: Uri): File {
    val file = File(context.cacheDir, "temp_image_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        val bitmap = BitmapFactory.decodeStream(input) ?: return@use
        val whiteBackgroundBitmap = Bitmap.createBitmap(
            bitmap.width,
            bitmap.height,
            Bitmap.Config.ARGB_8888
        )
        Canvas(whiteBackgroundBitmap).apply {
            drawColor(AndroidColor.WHITE)
            drawBitmap(bitmap, 0f, 0f, null)
        }
        FileOutputStream(file).use { output ->
            whiteBackgroundBitmap.compress(Bitmap.CompressFormat.JPEG, 70, output)
        }
        bitmap.recycle()
        whiteBackgroundBitmap.recycle()
    }
    return file
}
