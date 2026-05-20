package com.example.kpappercutting.ui.features.home.kepu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.kpappercutting.data.model.KnowledgeItem
import com.example.kpappercutting.ui.NoRippleIconButton
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.noRippleClickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KePuScreen(
    uiState: KePuUiState, // 【新增参数】
    knowledgeList: List<KnowledgeItem>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onNavigateToCollection: () -> Unit,
    onKnowledgeClick: (KnowledgeItem) -> Unit
) {
    var selectedItemId by rememberSaveable { mutableStateOf<Long?>(null) } // 改为 Long?

    // 【修改点】不再本地计算，直接用后端发来的 uiState 数据
    val readCount = uiState.readCount
    val totalCount = uiState.totalCount

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "科普",
                            color = Color(0xFFB02621),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                },
                navigationIcon = {
                    NoRippleIconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = Color.Gray)
                    }
                },
                actions = {
                    NoRippleIconButton(onClick = onNavigateToCollection) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "我的收集",
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color(0xFFFCF9F2)
    ) { paddingValues ->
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF3E9DD))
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

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFB02621))
                    }
                }

                knowledgeList.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "暂无科普内容",
                            color = Color(0xFF8A7A68),
                            fontSize = 16.sp
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(knowledgeList) { _, item ->
                            KnowledgeCard(
                                item = item,
                                onClick = {
                                    onKnowledgeClick(item)
                                    selectedItemId = item.id
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val selectedItem = knowledgeList.firstOrNull { it.id == selectedItemId }
    if (selectedItem != null) {
        KnowledgeDetailDialog(
            item = selectedItem,
            onDismiss = { selectedItemId = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KePuCollectionScreen(
    collectionList: List<KnowledgeItem>, // 【修改点】参数名变了
    isLoading: Boolean,
    onBack: () -> Unit
) {
    // 【修改点】删掉下面这行代码！后端已经把正确的列表发过来了
    // val collectedItems = knowledgeList.filter { it.isRead }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "我的收集",
                            color = Color(0xFFB02621),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                },
                navigationIcon = {
                    NoRippleIconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = Color.Gray)
                    }
                },
                actions = { Spacer(modifier = Modifier.width(48.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color(0xFFFCF9F2)
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            when {
                isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color(0xFFB02621))
                }
                collectionList.isEmpty() -> { // 【修改点】使用 collectionList
                    Text(
                        text = "还没有收集的小卡",
                        color = Color(0xFF8A7A68),
                        fontSize = 16.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(collectionList, key = { it.id }) { item -> // 【修改点】使用 collectionList
                            KnowledgeCollectionCard(item = item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KnowledgeCard(
    item: KnowledgeItem,
    onClick: () -> Unit
) {
    val bgColor = if (item.isRead) Color(0xFFF0EBE1) else Color(0xFFFCF4E6)
    val borderColor = if (item.isRead) Color.Transparent else Color(0xFFFFE0A3)
    val textColor = if (item.isRead) Color(0xFFAAAAAA) else Color(0xFF8B5A2B)

    Surface(
        modifier = Modifier
            .aspectRatio(0.75f)
            .noRippleClickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp)
        ) {
            if (item.title != "占位知识") {
                Text(
                    text = "福",
                    color = if (item.isRead) Color(0xFFD6C8B8) else Color(0xFFB02621),
                    fontSize = 36.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    color = textColor,
                    fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun KnowledgeCollectionCard(item: KnowledgeItem) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFFF7EA),
        border = BorderStroke(1.dp, Color(0xFFFFE0A3)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF4E6D2),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "福",
                        color = Color(0xFFB02621),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = Color(0xFF8B2F2B),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.content,
                    color = Color(0xFF5F5144),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    maxLines = 3
                )
            }
        }
    }
}

@Composable
fun KnowledgeDetailDialog(
    item: KnowledgeItem,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFFF9F5EC),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.title,
                        color = Color(0xFFB02621),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                    Text(
                        text = item.content,
                        color = Color(0xFF333333),
                        fontSize = 16.sp,
                        lineHeight = 26.sp,
                        textAlign = TextAlign.Justify
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(56.dp)
                    .ambientShadow(
                        elevation = 4.dp,
                        shape = CircleShape
                    )
                    .noRippleClickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "关闭",
                        tint = Color.Black,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
