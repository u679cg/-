package com.example.kpappercutting.ui.features.profile

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(onBack: () -> Unit) {
    val user = UserSession.currentUser ?: return
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val apiService = remember { ApiService.create() }

    var nickname by remember { mutableStateOf(user.nickname) }
    var region by remember { mutableStateOf(user.region) }
    var bio by remember { mutableStateOf(user.bio) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("编辑资料") },
                navigationIcon = {
                    // --- 修复点 1：取消按钮必须调用 onBack() ---
                    TextButton(onClick = onBack) { Text("取消", color = MaterialTheme.colorScheme.error) }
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
                                    UserSession.currentUser = response.body() // 更新全局 Session
                                    Toast.makeText(context, "修改成功", Toast.LENGTH_SHORT).show()
                                    // --- 修复点 3：保存成功后必须调用 onBack() 返回个人页 ---
                                    onBack()
                                } else {
                                    Toast.makeText(context, "保存失败", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) { Text("保存") }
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