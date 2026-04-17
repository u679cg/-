package com.example.kpappercutting.ui.features.login

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.ui.theme.ProfileDarkBg

//调整回调参数，注册成功后不再跳转回登录页，而是直接执行“进入主页”的逻辑。
@Composable
fun RegisterScreen(onRegisterAndLogin: () -> Unit, onBackToLogin: () -> Unit) {
    val viewModel: RegisterViewModel = viewModel()
    val context = LocalContext.current
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val alphanumericPattern = remember { Regex("^[a-zA-Z0-9]*$") }

    Column(modifier = Modifier.fillMaxSize().background(ProfileDarkBg).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("账号注册", fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(48.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { if (it.length <= 16 && it.matches(alphanumericPattern)) username = it },
            label = { Text("设置账号 (4-16位数字/英文)", color = Color.White.copy(alpha = 0.6f)) },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { if (it.length <= 18 && it.matches(alphanumericPattern)) password = it },
            label = { Text("设置密码 (6-18位数字/英文)", color = Color.White.copy(alpha = 0.6f)) },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )
        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                if (username.length < 4 || password.length < 6) {
                    Toast.makeText(context, "账号或密码长度不足", Toast.LENGTH_SHORT).show()
                } else {
                    // 这里传入了 context
                    viewModel.register(context, username, password,
                        onSuccess = {
                            Toast.makeText(context, "欢迎加入！", Toast.LENGTH_SHORT).show()
                            onRegisterAndLogin()
                        },
                        onError = { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB02621))
        ) { Text("确认注册并进入", fontSize = 18.sp, color = Color.White) }

        TextButton(onClick = onBackToLogin) { Text("返回登录", color = Color.White.copy(alpha = 0.7f)) }
    }
}