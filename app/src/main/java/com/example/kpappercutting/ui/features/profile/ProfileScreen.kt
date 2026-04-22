package com.example.kpappercutting.ui.features.profile

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.ui.theme.ProfileDarkBg
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody // 必须引入
import java.io.File
import java.io.FileOutputStream

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onNavigateToEdit: () -> Unit
) {
    val uiState = viewModel.uiState
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val apiService = remember { ApiService.create() }

    // 通用上传逻辑封装
    fun upload(uri: Uri, type: String) {
        scope.launch {
            try {
                val file = uriToFile(context, uri)
                val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                val imagePart = MultipartBody.Part.createFormData("image", file.name, requestFile)

                // 将字符串包装成 RequestBody，防止 Retrofit 自动加引号导致后端判断失效
                val typePart = type.toRequestBody("text/plain".toMediaTypeOrNull())

                val response = apiService.uploadImage(UserSession.currentUser!!.id, typePart, imagePart)
                if (response.isSuccessful) {
                    UserSession.currentUser = response.body()
                    viewModel.refreshState() // 通知UI更新数据
                    Toast.makeText(context, "${if(type=="avatar") "头像" else "背景"}上传成功", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "上传失败: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "错误: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 分离两个启动器，从源头上解决“猜错点击位置”的问题
    val avatarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { upload(it, "avatar") }
    }
    val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { upload(it, "background") }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部图片/信息区域
        Box(modifier = Modifier.fillMaxWidth().height(260.dp)) {
            // 1. 底层：背景图
            Box(modifier = Modifier
                .fillMaxSize()
                .background(ProfileDarkBg)
                .clickable { backgroundLauncher.launch("image/*") } // 专门处理背景
            ) {
                if (uiState.backgroundUrl.isNotEmpty()) {
                    AsyncImage(
                        model = uiState.backgroundUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // 2. 顶层：个人信息（包括小房子头像）
            ProfileHeaderSection(
                viewModel = viewModel,
                onNavigateToEdit = onNavigateToEdit,
                onAvatarClick = { avatarLauncher.launch("image/*") } // 物理隔离：点击小房子必传 avatar
            )
        }

        // 下部作品集
        Box(modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .background(Color(0xFFFDF8F2))
        ) {
            ProfileContentSection(viewModel)
        }
    }
}

@Composable
fun ProfileHeaderSection(
    viewModel: ProfileViewModel,
    onNavigateToEdit: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val uiState = viewModel.uiState
    Column(modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // --- 🏠 头像区域 ---
            Box(modifier = Modifier
                .size(80.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.2f))
                .clickable { onAvatarClick() }, // 处理点击头像动作
                contentAlignment = Alignment.Center
            ) {
                if (uiState.avatarUrl.isNotEmpty()) {
                    AsyncImage(
                        model = uiState.avatarUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("🏠", fontSize = 40.sp)
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = uiState.nickname,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateToEdit() }
                )
                Text(
                    text = "账号：${uiState.username}",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (uiState.region.isNotEmpty()) {
                    Text(text = "地区：${uiState.region}", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = if (uiState.bio.isEmpty()) "点击填写简介" else uiState.bio,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 14.sp,
            modifier = Modifier.clickable { onNavigateToEdit() }
        )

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
                Button(
                    onClick = onNavigateToEdit,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text("编辑资料", fontSize = 12.sp, color = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(modifier = Modifier.size(32.dp), shape = CircleShape, color = Color.White.copy(alpha = 0.2f)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Settings, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileContentSection(viewModel: ProfileViewModel) {
    val uiState = viewModel.uiState
    val tabs = listOf("作品", "收藏夹")
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = uiState.selectedTabIndex,
            containerColor = Color.Transparent,
            contentColor = Color(0xFF5D4037),
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTabIndex]).padding(horizontal = 60.dp),
                    color = Color(0xFFB02621),
                    height = 2.dp
                )
            },
            divider = {}
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = uiState.selectedTabIndex == index,
                    onClick = { viewModel.selectTab(index) },
                    text = { Text(text = title, fontSize = 16.sp, fontWeight = if (uiState.selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal, color = if (uiState.selectedTabIndex == index) Color(0xFF5D4037) else Color.Gray) }
                )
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
        FileOutputStream(file).use { output -> input.copyTo(output) }
    }
    return file
}