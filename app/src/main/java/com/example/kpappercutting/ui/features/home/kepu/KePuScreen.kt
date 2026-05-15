package com.example.kpappercutting.ui.features.home.kepu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.KnowledgeItem
import com.example.kpappercutting.data.model.KnowledgeResponse
import com.example.kpappercutting.ui.NoRippleIconButton
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.noRippleClickable

// --- 主页面 ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KePuScreen(onBack: () -> Unit, viewModel: KePuViewModel = viewModel()) {
    val currentUser = UserSession.currentUser

    // 首次进入页面时加载真实数据
    LaunchedEffect(Unit) {
        currentUser?.let { viewModel.fetchKnowledge(it.id) }
    }

    // 状态：当前选中的知识项（用于弹窗）
    var selectedItem by remember { mutableStateOf<KnowledgeItem?>(null) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    // 计算统计数据
    val readCount = viewModel.knowledgeList.count { it.isRead }
    val totalCount = viewModel.knowledgeList.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("科普", color = Color(0xFFB02621), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    }
                },
                navigationIcon = {
                    NoRippleIconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = Color.Gray)
                    }
                },
                actions = {
                    NoRippleIconButton(onClick = { showHistoryDialog = true }) {
                        Icon(Icons.Filled.Star, contentDescription = "我的阅览", tint = Color(0xFFFFD54F), modifier = Modifier.size(28.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color(0xFFFCF9F2)
    ) { paddingValues ->
        if (viewModel.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFFB02621))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "已收集${readCount}个剪纸小知识",
                    fontSize = 14.sp,
                    color = Color(0xFF777777),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Box(
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color(0xFFF3E9DD))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (totalCount > 0) readCount.toFloat() / totalCount else 0f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color(0xFFB02621))
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(viewModel.knowledgeList) { index, wrap ->
                        KnowledgeCard(
                            wrap = wrap,
                            onClick = {
                                selectedItem = wrap.data
                                if (!wrap.isRead && currentUser != null) {
                                    viewModel.markRead(currentUser.id, wrap.data.id, index)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        KnowledgeDetailDialog(item = item, onDismiss = { selectedItem = null })
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("知识收集进度") },
            text = { Text("您当前一共收集了 ${readCount} 个知识点！\n已读的小知识将在明天消失。") },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("知道了", color = Color(0xFFB02621))
                }
            },
            containerColor = Color(0xFFFCF9F2)
        )
    }
}

@Composable
fun KnowledgeCard(wrap: KnowledgeResponse, onClick: () -> Unit) {
    val isRead = wrap.isRead
    val item = wrap.data

    val bgColor = if (isRead) Color(0xFFF0EBE1) else Color(0xFFFCF4E6)
    val borderColor = if (isRead) Color.Transparent else Color(0xFFFFE0A3)
    val textColor = if (isRead) Color(0xFFAAAAAA) else Color(0xFF8B5A2B)
    val iconColor = if (isRead) Color(0xFFD6C8B8) else Color(0xFFB02621)

    Surface(
        modifier = Modifier.aspectRatio(0.75f).noRippleClickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp)
        ) {
            Text(text = "❀", color = iconColor, fontSize = 36.sp, modifier = Modifier.padding(bottom = 8.dp))
            Text(
                text = item.title,
                fontSize = 14.sp,
                color = textColor,
                fontWeight = if (isRead) FontWeight.Normal else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
fun KnowledgeDetailDialog(item: KnowledgeItem, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFFF9F5EC),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = item.title, color = Color(0xFFB02621), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 24.dp))
                    Text(text = item.content, color = Color(0xFF333333), fontSize = 16.sp, lineHeight = 26.sp, textAlign = TextAlign.Justify)
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            Surface(
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier.size(56.dp).ambientShadow(elevation = 4.dp, shape = CircleShape).noRippleClickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.Black, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}