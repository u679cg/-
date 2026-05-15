package com.example.kpappercutting.ui.features.community

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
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
import coil.compose.AsyncImage

private val PostCategoryOptions = listOf(
    "窗花",
    "团花",
    "生肖",
    "人物",
    "动物",
    "植物",
    "节日",
    "传统纹样",
    "AI剪纸",
    "自由创作"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublishPostScreen(
    viewModel: CommunityViewModel,
    onBack: () -> Unit
) {
    var content by remember { mutableStateOf("") }
    var selectedCategories by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isPublishing by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        selectedImageUri = it
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("发布动态", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.Close, null) }
                },
                actions = {
                    Button(
                        onClick = {
                            if (content.isBlank()) {
                                Toast.makeText(context, "写点什么吧...", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isPublishing = true
                            viewModel.publishPost(context, content, selectedCategories.toList(), selectedImageUri,
                                onSuccess = {
                                    Toast.makeText(context, "发布成功，审核通过后将在动态圈展示！", Toast.LENGTH_SHORT).show()
                                    onBack()
                                },
                                onError = { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    isPublishing = false
                                }
                            )
                        },
                        enabled = !isPublishing,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB02621))
                    ) {
                        if (isPublishing) {
                            // 【修正 1】使用 Modifier 来设置尺寸
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("发布")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 【修正 2】Material 3 使用 OutlinedTextFieldDefaults.colors
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("分享你的剪纸心得...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.LightGray,
                    unfocusedBorderColor = Color(0xFFEEEEEE),
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "作品分类",
                color = Color(0xFF5D4037),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PostCategoryOptions.forEach { category ->
                    val selected = category in selectedCategories
                    CategoryChip(
                        text = category,
                        selected = selected,
                        onClick = {
                            selectedCategories = if (selected) {
                                selectedCategories - category
                            } else {
                                selectedCategories + category
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // 图片选择预览区域
            if (selectedImageUri != null) {
                Box(modifier = Modifier.size(150.dp)) {
                    AsyncImage(
                        model = selectedImageUri,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    // 右上角删除按钮
                    IconButton(
                        onClick = { selectedImageUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .background(Color.Black.copy(0.4f), CircleShape)
                            .size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                // 未选择图片时的点击框
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(Color(0xFFF5F5F5), RoundedCornerShape(12.dp))
                        .clickable { launcher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("+", fontSize = 30.sp, color = Color.Gray)
                        Text("图片", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(999.dp),
        color = if (selected) Color(0xFFB02621) else Color(0xFFFFF1EE),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) Color(0xFFB02621) else Color(0xFFFFD2CB)
        )
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else Color(0xFFB02621),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}
