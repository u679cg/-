package com.example.kpappercutting.ui.features.profile

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * 获取 App 缓存目录的实际大小并格式化为字符串
 */
fun getCacheSize(context: Context): String {
    var size: Long = 0
    try {
        val cacheDir = context.cacheDir
        // 遍历缓存目录下的所有文件并累加大小
        size = cacheDir.walkBottomUp().map { it.length() }.sum()
    } catch (e: Exception) {
        e.printStackTrace()
    }
    // 转换为 MB，保留两位小数
    val mbSize = size.toDouble() / (1024 * 1024)
    return String.format("%.2f MB", mbSize)
}

@Composable
fun SettingsScreen(onBack: () -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current

    // 【新增状态】用于实时观察并显示缓存大小
    var cacheSize by remember { mutableStateOf(getCacheSize(context)) }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFFDF8F2))) {
        // 自定义顶部栏
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.ArrowBack,
                contentDescription = "返回",
                modifier = Modifier.size(20.dp).clickable { onBack() },
                tint = Color(0xFF5D4037)
            )
            Text(
                "设置",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp),
                color = Color(0xFF5D4037)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 设置选项组
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {

            SettingItem("账号与安全") {
                Toast.makeText(context, "修改密码功能即将上线", Toast.LENGTH_SHORT).show()
            }

            // 【功能实现】：清理缓存
            SettingItem("清理缓存", cacheSize) {
                try {
                    // 1. 物理删除缓存目录下的所有文件
                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }

                    // 2. 重新计算大小并更新 UI 状态
                    cacheSize = getCacheSize(context)

                    // 3. 提示用户
                    Toast.makeText(context, "清理成功", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "清理失败: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }

            SettingItem("关于刻纸 App", "v1.0.2") {
                // 可以在这里加个简单的关于弹窗
            }

            SettingItem("隐私协议") {
                // 暂时不写逻辑
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 退出登录按钮
        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().padding(32.dp).height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB02621)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("退出登录", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun SettingItem(title: String, subtitle: String = "", onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp) // 稍微调高一点，增加点击舒适度
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color(0xFF5D4037), fontSize = 16.sp)
        Spacer(modifier = Modifier.weight(1f))

        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                color = Color.Gray,
                fontSize = 14.sp,
                modifier = Modifier.padding(end = 8.dp)
            )
        }

        // 修改：将右侧图标改为（向右箭头），这比齿轮更符合设置页的逻辑
        Icon(
            Icons.Default.ArrowForward,
            contentDescription = null,
            tint = Color.LightGray,
            modifier = Modifier.size(20.dp)
        )
    }
    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.5.dp)
}