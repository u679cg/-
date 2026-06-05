package com.example.kpappercutting.ui.features.profile

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kpappercutting.data.PrefsHelper
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch
import com.example.kpappercutting.R
import com.example.kpappercutting.ui.theme.PaperRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(onBack: () -> Unit) {
    val user = UserSession.currentUser ?: return
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val apiService = remember { ApiService.create() }
    val prefsHelper = remember(context) { PrefsHelper(context) }

    var nickname by rememberSaveable(user.id) { mutableStateOf(user.nickname) }
    var region by rememberSaveable(user.id) { mutableStateOf(user.region) }
    var bio by rememberSaveable(user.id) { mutableStateOf(user.bio) }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.padding(horizontal = 16.dp),
                title = { Text("编辑资料",fontSize = 18.sp, fontWeight = FontWeight.Bold,color = Color(0xFF5D4037),modifier = Modifier.padding(start = 16.dp))},
                navigationIcon = {
                    // --- 修复点 1：取消按钮必须调用 onBack() ---
                    Icon(
                        painter = painterResource(id = R.drawable.ic_back),
                        contentDescription = "返回",
                        modifier = Modifier.size(20.dp).clickable { onBack() },
                        tint = Color(0xFF5D4037)
                    )
                },
                actions = {
                    // --- 修复点 2：保存按钮 ---
                    Button(onClick = {
                        scope.launch {
                            try {
                                val response = apiService.updateProfile(user.copy(
                                    nickname = nickname, region = region, bio = bio
                                ))
                                if (response.isSuccessful) {
                                    val updatedUser = response.body()
                                    if (updatedUser != null) {
                                        UserSession.currentUser = updatedUser // 更新全局 Session
                                        prefsHelper.saveUser(updatedUser)
                                        Toast.makeText(context, "修改成功", Toast.LENGTH_SHORT).show()
                                        // --- 修复点 3：保存成功后必须调用 onBack() 返回个人页 ---
                                        onBack()
                                    } else {
                                        Toast.makeText(context, "保存成功，但返回数据为空", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    Toast.makeText(context, "保存失败", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                        modifier = Modifier
                            .width(64.dp)
                            .height(30.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Text("保存")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
            OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("昵称") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = region, onValueChange = { region = it }, label = { Text("地区 (可不填)") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("简介") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
        }
    }
}
