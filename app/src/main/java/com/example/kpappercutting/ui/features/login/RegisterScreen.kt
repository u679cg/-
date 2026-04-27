//package com.example.kpappercutting.ui.features.login
//
//import androidx.compose.foundation.background
//import androidx.compose.foundation.layout.*
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.filled.Visibility
//import androidx.compose.material.icons.filled.VisibilityOff
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.platform.LocalContext
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.text.input.PasswordVisualTransformation
//import androidx.compose.ui.text.input.VisualTransformation
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//import androidx.lifecycle.viewmodel.compose.viewModel
//import androidx.lint.kotlin.metadata.Visibility
//import com.example.kpappercutting.ui.theme.ProfileDarkBg
//
//@Composable
//fun RegisterScreen(onRegisterAndLogin: () -> Unit, onBackToLogin: () -> Unit) {
//    val viewModel: RegisterViewModel = viewModel()
//    val context = LocalContext.current
//    var username by remember { mutableStateOf("") }
//    var password by remember { mutableStateOf("") }
//
//    // 控制密码是否可见的状态
//    var passwordVisible by remember { mutableStateOf(false) }
//
//    Column(
//        modifier = Modifier
//            .fillMaxSize()
//            .background(ProfileDarkBg)
//            .padding(32.dp),
//        horizontalAlignment = Alignment.CenterHorizontally,
//        verticalArrangement = Arrangement.Center
//    ) {
//        Text("账号注册", fontSize = 32.sp, color = Color.White, fontWeight = FontWeight.Bold)
//        Spacer(modifier = Modifier.height(48.dp))
//
//        // 账号输入框
//        OutlinedTextField(
//            value = username,
//            onValueChange = { username = it },
//            label = { Text("设置账号 (4-16位数字/英文)", color = Color.White.copy(alpha = 0.6f)) },
//            modifier = Modifier.fillMaxWidth(),
//            colors = OutlinedTextFieldDefaults.colors(
//                focusedTextColor = Color.White,
//                unfocusedTextColor = Color.White,
//                focusedBorderColor = Color.White,
//                unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
//            )
//        )
//
//        Spacer(modifier = Modifier.height(16.dp))
//
//        // 密码输入框
//        OutlinedTextField(
//            value = password,
//            onValueChange = { password = it },
//            label = { Text("设置密码 (6-18位数字/英文)", color = Color.White.copy(alpha = 0.6f)) },
//            modifier = Modifier.fillMaxWidth(),
//            // 关键：根据状态切换视觉效果（星号/明文）
//            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
//            // 关键：右侧小眼睛图标
//            trailingIcon = {
//                val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
//                val description = if (passwordVisible) "隐藏密码" else "显示密码"
//
//                IconButton(onClick = { passwordVisible = !passwordVisible }) {
//                    Icon(imageVector = image, contentDescription = description, tint = Color.White.copy(alpha = 0.6f))
//                }
//            },
//            colors = OutlinedTextFieldDefaults.colors(
//                focusedTextColor = Color.White,
//                unfocusedTextColor = Color.White,
//                focusedBorderColor = Color.White,
//                unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
//            )
//        )
//
//        Spacer(modifier = Modifier.height(32.dp))
//
//        Button(
//            onClick = {
//                // 增加非空判断，防止误触
//                if (username.isBlank() || password.isBlank()) {
//                    android.widget.Toast.makeText(context, "账号或密码不能为空", android.widget.Toast.LENGTH_SHORT).show()
//                    return@Button
//                }
//                viewModel.register(context, username, password, onRegisterAndLogin) { errorMsg ->
//                    // --- 关键：必须在这里写弹窗，你才能看到后端报了什么错 ---
//                    android.widget.Toast.makeText(context, errorMsg, android.widget.Toast.LENGTH_LONG).show()
//                }
//            },
//            modifier = Modifier.fillMaxWidth().height(56.dp),
//            shape = RoundedCornerShape(12.dp),
//            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB02621))
//        ) {
//            Text("确认注册并进入", fontSize = 18.sp, color = Color.White)
//        }
//
//        Spacer(modifier = Modifier.height(16.dp))
//
//        TextButton(onClick = onBackToLogin) {
//            Text("返回登录", color = Color.White.copy(alpha = 0.7f))
//        }
//    }
//}

package com.example.kpappercutting.ui.features.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.ui.theme.ProfileDarkBg

@Composable
fun RegisterScreen(onRegisterAndLogin: () -> Unit, onBackToLogin: () -> Unit) {
    val viewModel: RegisterViewModel = viewModel()
    val context = LocalContext.current
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    // 控制密码是否可见的状态
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDFBF7)) // 修改：浅色背景
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("账号注册", fontSize = 32.sp, color = Color(0xFF333333), fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(48.dp))

        // 账号输入框
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("设置账号 (4-16位数字/英文)", color = Color.Gray) },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(0xFF333333),
                unfocusedTextColor = Color(0xFF333333),
                focusedBorderColor = Color(0xFFB02621),
                unfocusedBorderColor = Color.LightGray // 修改：浅背景下边框改为灰色
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 密码输入框
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("设置密码 (6-18位数字/英文)", color = Color.Gray) },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                val description = if (passwordVisible) "隐藏密码" else "显示密码"

                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(imageVector = image, contentDescription = description, tint = Color.Gray)
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(0xFF333333),
                unfocusedTextColor = Color(0xFF333333),
                focusedBorderColor = Color(0xFFB02621),
                unfocusedBorderColor = Color.LightGray
            )
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                if (username.isBlank() || password.isBlank()) {
                    android.widget.Toast.makeText(context, "账号或密码不能为空", android.widget.Toast.LENGTH_SHORT).show()
                    return@Button
                }
                viewModel.register(context, username, password, onRegisterAndLogin) { errorMsg ->
                    android.widget.Toast.makeText(context, errorMsg, android.widget.Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB02621))
        ) {
            Text("确认注册并进入", fontSize = 18.sp, color = Color.White)
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = onBackToLogin) {
            Text("返回登录", color = Color(0xFFB02621))
        }
    }
}