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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kpappercutting.data.PrefsHelper
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.ui.theme.KPappercuttingTheme
import com.example.kpappercutting.ui.theme.ProfileDarkBg
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onNavigateToEdit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val apiService = remember { ApiService.create() }
    val prefsHelper = remember(context) { PrefsHelper(context) }
    val uiState = viewModel.uiState

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            scope.launch {
                val currentUser = UserSession.currentUser
                if (currentUser == null) {
                    Toast.makeText(context, "登录状态已失效，请重新登录", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                // 这里的 uploadType 需要在点击时实时确定
                val type = viewModel.currentUploadType
                val file = uriToFile(context, it)
                val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                val body = MultipartBody.Part.createFormData("image", file.name, requestFile)

                val response = apiService.uploadImage(currentUser.id, type, body)
                if (response.isSuccessful) {
                    val updatedUser = response.body()
                    if (updatedUser != null) {
                        UserSession.currentUser = updatedUser
                        prefsHelper.saveUser(updatedUser)
                        Toast.makeText(context, "上传成功", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "上传成功，但返回数据为空", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "上传失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ProfileScreenContent(
        uiState = uiState,
        onNavigateToEdit = onNavigateToEdit,
        onAvatarClick = {
            viewModel.currentUploadType = "avatar"
            launcher.launch("image/*")
        },
        onBackgroundClick = {
            viewModel.currentUploadType = "background"
            launcher.launch("image/*")
        },
        onTabSelected = viewModel::selectTab
    )
}

@Composable
private fun ProfileScreenContent(
    uiState: ProfileUiState,
    onNavigateToEdit: () -> Unit,
    onAvatarClick: () -> Unit = {},
    onBackgroundClick: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().height(260.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ProfileDarkBg)
                    .clickable { onBackgroundClick() }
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

            ProfileHeaderSection(
                uiState = uiState,
                onNavigateToEdit = onNavigateToEdit,
                onAvatarClick = onAvatarClick
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(Color(0xFFFDF8F2))
        ) {
            ProfileContentSection(
                uiState = uiState,
                onTabSelected = onTabSelected
            )
        }
    }
}

@Composable
fun ProfileHeaderSection(uiState: ProfileUiState, onNavigateToEdit: () -> Unit, onAvatarClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(24.dp).statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(80.dp).clip(RoundedCornerShape(20.dp))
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
            Column {
                Text(text = uiState.nickname, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onNavigateToEdit() })
                Text(text = "账号：${uiState.username}", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                if (uiState.region.isNotEmpty()) {
                    Text(text = "地区：${uiState.region}", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = if (uiState.bio.isEmpty()) "点击填写简介" else uiState.bio, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, modifier = Modifier.clickable { onNavigateToEdit() })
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
                Surface(modifier = Modifier.size(32.dp), shape = CircleShape, color = Color.White.copy(alpha = 0.2f)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Settings, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }
}

@Composable
fun ProfileContentSection(uiState: ProfileUiState, onTabSelected: (Int) -> Unit) {
    val tabs = listOf("作品", "收藏夹")
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = uiState.selectedTabIndex, containerColor = Color.Transparent, contentColor = Color(0xFF5D4037),
            indicator = { tabPositions -> TabRowDefaults.SecondaryIndicator(modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTabIndex]).padding(horizontal = 60.dp), color = Color(0xFFB02621), height = 2.dp) },
            divider = {}
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(selected = uiState.selectedTabIndex == index, onClick = { onTabSelected(index) },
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

// --- 修复点：函数移到了所有 Composable 之外的最外层 ---
fun uriToFile(context: android.content.Context, uri: Uri): File {
    val file = File(context.cacheDir, "temp_image.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(file).use { output -> input.copyTo(output) }
    }
    return file
}

private fun previewProfileUiState(selectedTabIndex: Int = 0) = ProfileUiState(
    nickname = "纸语",
    username = "papercut_001",
    region = "陕西·延安",
    bio = "热爱非遗剪纸，正在整理自己的作品与灵感。",
    followingCount = 128,
    followerCount = 342,
    likedCount = 1560,
    selectedTabIndex = selectedTabIndex
)

@Preview(showBackground = true, backgroundColor = 0xFFF6EFE6)
@Composable
private fun ProfileScreenPreview() {
    KPappercuttingTheme {
        ProfileScreenContent(
            uiState = previewProfileUiState(),
            onNavigateToEdit = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF6EFE6)
@Composable
private fun ProfileScreenFavoritesPreview() {
    KPappercuttingTheme {
        ProfileScreenContent(
            uiState = previewProfileUiState(selectedTabIndex = 1),
            onNavigateToEdit = {}
        )
    }
}
