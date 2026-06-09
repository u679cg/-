package com.example.kpappercutting.ui.features.profile

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.kpappercutting.R
import com.example.kpappercutting.data.model.AppVersionInfo
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.ui.theme.PaperRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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
    val mbSize = size.toDouble() / (1024 * 1024)
    return String.format("%.2f MB", mbSize)
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onNavigateToChangePassword: () -> Unit // 【新增参数】接收来自 AppSkeleton 的跳转指令
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 用于实时观察并显示缓存大小
    var cacheSize by remember { mutableStateOf(getCacheSize(context)) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    val currentVersionName = remember { getCurrentVersionName(context) }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFFDF8F2))) {
        // 自定义顶部栏
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_back),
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

            // 【核心修改】：点击跳转到修改密码页
            SettingItem("账号与安全") {
                onNavigateToChangePassword()
            }

            // 清理缓存功能
            SettingItem("清理缓存", cacheSize) {
                try {
                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                    cacheSize = getCacheSize(context)
                    Toast.makeText(context, "清理成功", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "清理失败: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }

            SettingItem("关于剪纸 App", if (isCheckingUpdate) "检查中..." else "v$currentVersionName") {
                if (isCheckingUpdate) return@SettingItem
                scope.launch {
                    isCheckingUpdate = true
                    try {
                        checkAndInstallUpdate(context)
                    } finally {
                        isCheckingUpdate = false
                    }
                }
            }

            SettingItem("隐私协议") {
                showPrivacyDialog = true
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 退出登录按钮
        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().padding(32.dp).height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("退出登录", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }
}

@Composable
fun SettingItem(title: String, subtitle: String = "", onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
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

        Icon(
            painter = painterResource(id = R.drawable.ic_forward),
            contentDescription = null,
            tint = Color.LightGray,
            modifier = Modifier.size(16.dp)
        )
    }
    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.5.dp)
}

private suspend fun checkAndInstallUpdate(context: Context) {
    try {
        val response = ApiService.create().getLatestAppVersion()
        if (!response.isSuccessful) {
            Toast.makeText(context, "版本检查失败: ${response.code()}", Toast.LENGTH_SHORT).show()
            return
        }

        val latest = response.body()
        if (latest == null) {
            Toast.makeText(context, "版本信息为空", Toast.LENGTH_SHORT).show()
            return
        }

        val currentVersionCode = getCurrentVersionCode(context)
        if (latest.latestVersionCode <= currentVersionCode) {
            Toast.makeText(context, "当前已是最新版", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(context, "发现新版本 v${latest.latestVersionName}，正在下载", Toast.LENGTH_SHORT).show()
        val apkFile = downloadUpdateApk(context, latest)
        installApk(context, apkFile)
    } catch (e: Exception) {
        Toast.makeText(context, "检查更新失败，请稍后重试", Toast.LENGTH_SHORT).show()
        e.printStackTrace()
    }
}

private suspend fun downloadUpdateApk(context: Context, latest: AppVersionInfo): File {
    val apkUrl = normalizeApkUrl(latest.apkUrl)
    if (apkUrl.isBlank()) error("更新包地址未配置")

    return withContext(Dispatchers.IO) {
        val response = ApiService.create().downloadFile(apkUrl)
        if (!response.isSuccessful) {
            error("更新包下载失败: ${response.code()}")
        }

        val body = response.body() ?: error("更新包为空")
        val updateDir = File(context.cacheDir, "app_updates").apply { mkdirs() }
        updateDir.listFiles()?.forEach { it.delete() }
        val apkFile = File(updateDir, "zhijianshenghua-${latest.latestVersionCode}.apk")

        body.use { responseBody ->
            responseBody.byteStream().use { input ->
                FileOutputStream(apkFile).use { output ->
                    input.copyTo(output)
                }
            }
        }

        apkFile
    }
}

private fun installApk(context: Context, apkFile: File) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
        val settingsIntent = Intent(
            android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(settingsIntent)
        Toast.makeText(context, "请允许安装未知来源应用后再次点击检查更新", Toast.LENGTH_LONG).show()
        return
    }

    val apkUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile
    )
    val installIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(apkUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(installIntent)
}

private fun normalizeApkUrl(apkUrl: String): String {
    if (apkUrl.startsWith("http://") || apkUrl.startsWith("https://")) return apkUrl
    val base = ApiService.BASE_URL.removeSuffix("/")
    val path = apkUrl.removePrefix("/")
    return "$base/$path"
}

private fun getCurrentVersionName(context: Context): String {
    return getPackageInfo(context).versionName ?: "1.0"
}

private fun getCurrentVersionCode(context: Context): Long {
    return PackageInfoCompat.getLongVersionCode(getPackageInfo(context))
}

private fun getPackageInfo(context: Context) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    context.packageManager.getPackageInfo(
        context.packageName,
        PackageManager.PackageInfoFlags.of(0)
    )
} else {
    @Suppress("DEPRECATION")
    context.packageManager.getPackageInfo(context.packageName, 0)
}

@Composable
private fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "隐私协议",
                color = Color(0xFF5D4037),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = PrivacyPolicyText,
                color = Color(0xFF5D4037),
                fontSize = 14.sp,
                lineHeight = 22.sp,
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("我已了解", color = PaperRed)
            }
        },
        containerColor = Color(0xFFFFFCF7)
    )
}

private val PrivacyPolicyText = """
指尖生花非常重视您的个人信息与隐私保护。本协议用于说明我们在您使用剪纸学习、创作、社区互动及相关服务时，如何收集、使用、存储和保护您的信息。

一、我们可能收集的信息
1. 账号信息：当您注册、登录或修改资料时，我们可能收集用户名、昵称、头像、地区、个人简介等信息。
2. 创作与互动信息：当您保存草稿、发布作品、评论、点赞、收藏、关注用户或参与挑战时，我们会保存相关内容与操作记录，用于提供对应功能。
3. 设备与网络信息：为了保障账号安全、排查异常和优化服务体验，我们可能收集必要的设备状态、网络状态、应用版本等基础信息。
4. 位置信息：仅在您主动选择展示位置或使用位置相关功能时，我们才会请求并使用位置信息；您可以拒绝授权或在系统设置中关闭权限。
5. 图片与文件信息：当您上传头像、背景图、作品图片、草稿文件或导入素材时，我们会处理您主动选择的文件，用于完成上传、展示、保存和分享。

二、我们如何使用信息
我们会将收集的信息用于账号登录与身份识别、个人主页展示、剪纸创作保存、作品发布与互动、通知提醒、内容审核、故障排查、安全风控、版本更新和服务体验优化。未经您的同意，我们不会将您的个人信息用于与本应用服务无关的用途。

三、权限说明
网络权限用于连接服务器并同步账号、作品、草稿和更新信息；相册或文件访问权限用于选择、保存、导入或分享图片与草稿；位置权限用于您主动发布位置相关内容；安装应用权限仅用于您点击检查更新并确认安装新版时调用系统安装器。

四、信息存储与保护
我们会在实现服务所必需的期限内保存您的信息，并采取合理的技术与管理措施保护数据安全。对于本地缓存、草稿、临时下载的更新包等数据，您可以通过应用内功能或系统设置进行清理。

五、信息共享
除法律法规要求、保护用户与平台安全、完成您主动触发的分享或获得您的明确同意外，我们不会向第三方出售、出租或非法共享您的个人信息。

六、您的权利
您可以在应用内查看、修改个人资料，删除或管理您发布的内容，也可以通过退出登录、清理缓存、关闭系统权限等方式管理部分数据与授权。如需删除账号或进一步处理个人信息，可联系项目维护者协助处理。

七、未成年人保护
若您是未成年人，请在监护人指导下使用本应用。我们鼓励监护人关注未成年人的网络使用行为，并帮助其正确理解个人信息保护。

八、协议更新
我们可能根据功能变化、法律法规或服务运营需要更新本协议。协议更新后，将通过应用内弹窗、页面提示或其他合理方式告知您。

九、联系我们
如果您对本协议或个人信息保护有疑问、建议或投诉，可以通过项目团队公布的联系方式与我们联系。
""".trimIndent()
