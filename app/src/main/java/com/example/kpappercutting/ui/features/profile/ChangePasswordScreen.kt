package com.example.kpappercutting.ui.features.profile

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch
import com.example.kpappercutting.R

@Composable
fun ChangePasswordScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val apiService = remember { ApiService.create() }

    var oldPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFFDF8F2))) {
        // 顶部栏
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painter = painterResource(id = R.drawable.ic_back), "", Modifier.clickable { onBack() }, tint = Color(0xFF5D4037))
            Text("修改密码", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp), color = Color(0xFF5D4037))
        }

        Column(modifier = Modifier.padding(24.dp)) {
            OutlinedTextField(
                value = oldPwd, onValueChange = { oldPwd = it },
                label = { Text("当前原密码") },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation()
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = newPwd, onValueChange = { newPwd = it },
                label = { Text("设置新密码") },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation()
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = confirmPwd, onValueChange = { confirmPwd = it },
                label = { Text("确认新密码") },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation()
            )

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = {
                    if (newPwd != confirmPwd) {
                        Toast.makeText(context, "两次新密码不一致", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    scope.launch {
                        val body = mapOf(
                            "userId" to UserSession.currentUser!!.id.toString(),
                            "oldPassword" to oldPwd,
                            "newPassword" to newPwd
                        )
                        val response = apiService.changePassword(body)
                        if (response.isSuccessful) {
                            Toast.makeText(context, "修改成功", Toast.LENGTH_SHORT).show()
                            onBack()
                        } else {
                            // 这里简单处理，你可以根据 code 解析错误信息
                            Toast.makeText(context, "修改失败，请检查原密码", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB02621)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("提交修改", color = Color.White)
            }
        }
    }
}