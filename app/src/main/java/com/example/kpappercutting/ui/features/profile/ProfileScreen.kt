//package com.example.kpappercutting.ui.features.profile
//
//import android.net.Uri
//import android.widget.Toast
//import androidx.activity.compose.rememberLauncherForActivityResult
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.compose.foundation.*
//import androidx.compose.foundation.layout.*
//import androidx.compose.foundation.lazy.LazyColumn
//import androidx.compose.foundation.shape.CircleShape
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.filled.Settings
//import androidx.compose.material3.*
//import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
//import androidx.compose.runtime.*
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.graphics.Brush
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.layout.ContentScale
//import androidx.compose.ui.platform.LocalContext
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//import androidx.lifecycle.viewmodel.compose.viewModel
//import coil.compose.AsyncImage
//import com.example.kpappercutting.data.UserSession
//import com.example.kpappercutting.data.network.ApiService
//import com.example.kpappercutting.ui.features.community.PostItemCard
//import com.example.kpappercutting.ui.theme.ProfileDarkBg
//import kotlinx.coroutines.launch
//import okhttp3.MediaType.Companion.toMediaTypeOrNull
//import okhttp3.MultipartBody
//import okhttp3.RequestBody.Companion.asRequestBody
//import okhttp3.RequestBody.Companion.toRequestBody
//import java.io.File
//import java.io.FileOutputStream
//import androidx.compose.foundation.lazy.items
//import com.example.kpappercutting.data.PrefsHelper
//
//@Composable
//fun ProfileScreen(
//    viewModel: ProfileViewModel = viewModel(),
//    onNavigateToEdit: () -> Unit,
//    onNavigateToSettings: () -> Unit // 【修复1】添加正确的参数类型定义
//) {
//    val uiState = viewModel.uiState
//    val scope = rememberCoroutineScope()
//    val context = LocalContext.current
//    val apiService = remember { ApiService.create() }
//    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
//    val headerHeight = 260.dp + statusBarHeight
//    //【关键新增：初始化 PrefsHelper】
//    val prefsHelper = remember { PrefsHelper(context) }
//
//    fun upload(uri: Uri, type: String) {
//        scope.launch {
//            try {
//                val file = uriToFile(context, uri)
//                val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
//                val imagePart = MultipartBody.Part.createFormData("image", file.name, requestFile)
//                val typePart = type.toRequestBody("text/plain".toMediaTypeOrNull())
//
//                val response = apiService.uploadImage(UserSession.currentUser!!.id, typePart, imagePart)
//                if (response.isSuccessful) {
//                    val updatedUser = response.body()
//
//                    // 1. 更新内存
//                    UserSession.currentUser = updatedUser
//
//                    // 2. 【关键修复：同步更新磁盘缓存】
//                    if (updatedUser != null) {
//                        prefsHelper.saveUser(updatedUser)
//                    }
//
//                    viewModel.refreshState()
//                    Toast.makeText(context, "${if(type=="avatar") "头像" else "背景"}上传成功", Toast.LENGTH_SHORT).show()
//                } else {
//                    Toast.makeText(context, "上传失败: ${response.code()}", Toast.LENGTH_SHORT).show()
//                }
//            } catch (e: Exception) {
//                Toast.makeText(context, "错误: ${e.message}", Toast.LENGTH_SHORT).show()
//            }
//        }
//    }
//
//    val avatarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
//        uri?.let { upload(it, "avatar") }
//    }
//    val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
//        uri?.let { upload(it, "background") }
//    }
//
//    Column(modifier = Modifier.fillMaxSize()) {
//        Box(modifier = Modifier.fillMaxWidth().height(headerHeight)) {
//            Box(modifier = Modifier
//                .fillMaxSize()
//                .background(ProfileDarkBg)
//                .clickable { backgroundLauncher.launch("image/*") }
//            ) {
//                if (uiState.backgroundUrl.isNotEmpty()) {
//                    AsyncImage(
//                        model = uiState.backgroundUrl,
//                        contentDescription = null,
//                        modifier = Modifier.fillMaxSize(),
//                        contentScale = ContentScale.Crop
//                    )
//                }
//
//                Box(
//                    modifier = Modifier
//                        .matchParentSize()
//                        .background(
//                            Brush.verticalGradient(
//                                colors = listOf(
//                                    Color.Black.copy(alpha = 0.56f),
//                                    Color.Black.copy(alpha = 0.28f),
//                                    Color.Black.copy(alpha = 0.56f)
//                                )
//                            )
//                        )
//                )
//            }
//
//            // 【修复2】在这里调用时，必须把从上面传下来的 onNavigateToSettings 传给子组件
//            ProfileHeaderSection(
//                viewModel = viewModel,
//                onNavigateToEdit = onNavigateToEdit,
//                onAvatarClick = { avatarLauncher.launch("image/*") },
//                onNavigateToSettings = onNavigateToSettings
//            )
//        }
//
//        Box(modifier = Modifier
//            .fillMaxSize()
//            .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
//            .background(Color(0xFFFDF8F2))
//        ) {
//            ProfileContentSection(viewModel)
//        }
//    }
//}
//
//@Composable
//fun ProfileHeaderSection(
//    viewModel: ProfileViewModel,
//    onNavigateToEdit: () -> Unit,
//    onAvatarClick: () -> Unit,
//    onNavigateToSettings: () -> Unit
//) {
//    val uiState = viewModel.uiState
//    Column(modifier = Modifier
//        .fillMaxWidth()
//        .statusBarsPadding()
//        .padding(horizontal = 24.dp, vertical = 24.dp)
//    ) {
//        Row(verticalAlignment = Alignment.CenterVertically) {
//            Box(modifier = Modifier
//                .size(80.dp)
//                .clip(RoundedCornerShape(20.dp))
//                .background(Color.White.copy(alpha = 0.2f))
//                .clickable { onAvatarClick() },
//                contentAlignment = Alignment.Center
//            ) {
//                if (uiState.avatarUrl.isNotEmpty()) {
//                    AsyncImage(model = uiState.avatarUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
//                } else {
//                    Text("🏠", fontSize = 40.sp)
//                }
//            }
//
//            Spacer(modifier = Modifier.width(16.dp))
//
//            Column(modifier = Modifier.weight(1f)) {
//                Text(text = uiState.nickname, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onNavigateToEdit() })
//                Text(text = "账号：${uiState.username}", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
//                if (uiState.region.isNotEmpty()) {
//                    Text(text = "地区：${uiState.region}", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
//                }
//            }
//        }
//
//        Spacer(modifier = Modifier.height(20.dp))
//        Text(text = uiState.bio.ifEmpty { "点击填写简介" }, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, modifier = Modifier.clickable { onNavigateToEdit() })
//        Spacer(modifier = Modifier.height(24.dp))
//
//        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
//            Row {
//                StatItem(uiState.followingCount.toString(), "关注")
//                Spacer(modifier = Modifier.width(20.dp))
//                StatItem(uiState.followerCount.toString(), "粉丝")
//                Spacer(modifier = Modifier.width(20.dp))
//                StatItem(uiState.likedCount.toString(), "获赞")
//            }
//            Row(verticalAlignment = Alignment.CenterVertically) {
//                Button(
//                    onClick = onNavigateToEdit,
//                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)),
//                    modifier = Modifier.height(32.dp),
//                    contentPadding = PaddingValues(horizontal = 12.dp)
//                ) {
//                    Text("编辑资料", fontSize = 12.sp, color = Color.White)
//                }
//                Spacer(modifier = Modifier.width(8.dp))
//
//                // 设置图标按钮
//                Surface(
//                    modifier = Modifier
//                        .size(32.dp)
//                        .clip(CircleShape)
//                        .clickable { onNavigateToSettings() }, // 使用传进来的回调
//                    shape = CircleShape,
//                    color = Color.White.copy(alpha = 0.2f)
//                ) {
//                    Box(contentAlignment = Alignment.Center) {
//                        Icon(Icons.Default.Settings, null, tint = Color.White, modifier = Modifier.size(18.dp))
//                    }
//                }
//            }
//        }
//    }
//}
//
//// 其余 StatItem, ProfileContentSection, uriToFile 保持原样...
//@Composable
//fun ProfileContentSection(viewModel: ProfileViewModel) {
//    val uiState = viewModel.uiState
//    val tabs = listOf("作品", "我的喜欢")
//
//    Column(modifier = Modifier.fillMaxSize()) {
//        TabRow(
//            selectedTabIndex = uiState.selectedTabIndex,
//            containerColor = Color.Transparent,
//            contentColor = Color(0xFF5D4037),
//            indicator = { tabPositions ->
//                TabRowDefaults.SecondaryIndicator(
//                    modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTabIndex]).padding(horizontal = 60.dp),
//                    color = Color(0xFFB02621), height = 2.dp
//                )
//            },
//            divider = {}
//        ) {
//            tabs.forEachIndexed { index, title ->
//                Tab(
//                    selected = uiState.selectedTabIndex == index,
//                    onClick = { viewModel.selectTab(index) }, // 此方法已在 ViewModel 增强：切换时加载数据
//                    text = { Text(text = title, fontSize = 16.sp, fontWeight = if (uiState.selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal, color = if (uiState.selectedTabIndex == index) Color(0xFF5D4037) else Color.Gray) }
//                )
//            }
//        }
//
//        Box(modifier = Modifier.fillMaxSize()) {
//            when (uiState.selectedTabIndex) {
//                0 -> { // 作品栏
//                    if (viewModel.userPosts.isEmpty()) {
//                        Text("还没有作品", modifier = Modifier.align(Alignment.Center), color = Color.Gray)
//                    } else {
//                        LazyColumn(
//                            modifier = Modifier.fillMaxSize(),
//                            contentPadding = PaddingValues(16.dp),
//                            verticalArrangement = Arrangement.spacedBy(16.dp)
//                        ) {
//                            items(viewModel.userPosts) { post ->
//                                PostItemCard(post) // 作品页通常只需展示
//                            }
//                            item { Spacer(Modifier.height(80.dp)) }
//                        }
//                    }
//                }
//                1 -> { // 我的喜欢栏
//                    if (viewModel.likedPosts.isEmpty()) {
//                        Text("暂无喜欢的作品", modifier = Modifier.align(Alignment.Center), color = Color.Gray)
//                    } else {
//                        LazyColumn(
//                            modifier = Modifier.fillMaxSize(),
//                            contentPadding = PaddingValues(16.dp),
//                            verticalArrangement = Arrangement.spacedBy(16.dp)
//                        ) {
//                            items(viewModel.likedPosts) { post ->
//                                // 【注意】：这里展示的是用户点过赞的所有帖子
//                                PostItemCard(post)
//                            }
//                            item { Spacer(Modifier.height(80.dp)) }
//                        }
//                    }
//                }
//            }
//        }
//    }
//}
//
//@Composable
//fun StatItem(count: String, label: String) {
//    Column(horizontalAlignment = Alignment.CenterHorizontally) {
//        Text(text = count, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
//        Text(text = label, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
//    }
//}
//
//fun uriToFile(context: android.content.Context, uri: Uri): File {
//    val file = File(context.cacheDir, "temp_image_${System.currentTimeMillis()}.jpg")
//    context.contentResolver.openInputStream(uri)?.use { input ->
//        val bitmap = android.graphics.BitmapFactory.decodeStream(input)
//        FileOutputStream(file).use { output ->
//            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, output)
//        }
//    }
//    return file
//}



package com.example.kpappercutting.ui.features.profile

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
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.ui.features.community.PostItemCard
import com.example.kpappercutting.ui.theme.ProfileDarkBg
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onNavigateToEdit: () -> Unit,
    onNavigateToSettings: () -> Unit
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
    val maxHeaderHeight = 280.dp + statusBarHeight // Header 完全展开的总高度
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
            ProfileContentSection(viewModel)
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
    onAvatarClick: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val uiState = viewModel.uiState
    Column(modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 24.dp, vertical = 24.dp)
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
                    Text("🏠", fontSize = 40.sp)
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
                StatItem(uiState.followingCount.toString(), "关注")
                Spacer(modifier = Modifier.width(20.dp))
                StatItem(uiState.followerCount.toString(), "粉丝")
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
fun ProfileContentSection(viewModel: ProfileViewModel) {
    val uiState = viewModel.uiState
    val tabs = listOf("作品", "我的喜欢")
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
            val currentList = if (uiState.selectedTabIndex == 0) viewModel.userPosts else viewModel.likedPosts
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
                        PostItemCard(post)
                    }
                }
            }
        }
    }
}

@Composable
fun StatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = count, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(text = label, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
    }
}

fun uriToFile(context: android.content.Context, uri: Uri): File {
    val file = File(context.cacheDir, "temp_image_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        val bitmap = android.graphics.BitmapFactory.decodeStream(input)
        FileOutputStream(file).use { output ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, output)
        }
    }
    return file
}