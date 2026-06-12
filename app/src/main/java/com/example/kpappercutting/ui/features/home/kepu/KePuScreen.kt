package com.example.kpappercutting.ui.features.home.kepu

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.kpappercutting.ui.components.AppAsyncImage
import com.example.kpappercutting.R
import com.example.kpappercutting.data.model.KnowledgeItem
import com.example.kpappercutting.data.model.KnowledgeSubmissionItem
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.ui.NoRippleIconButton
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.noRippleClickable
import com.example.kpappercutting.ui.theme.PaperRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KePuScreen(
    uiState: KePuUiState,
    knowledgeList: List<KnowledgeItem>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onNavigateToCollection: () -> Unit,
    onKnowledgeClick: (KnowledgeItem, () -> Unit) -> Unit,
    onAnswerKnowledge: (KnowledgeItem, String, (Boolean, String) -> Unit) -> Unit,
    onCollectKnowledge: (KnowledgeItem, (Boolean) -> Unit) -> Unit,
    onClearError: () -> Unit
) {
    var selectedItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedCategory by rememberSaveable { mutableStateOf(DefaultKnowledgeCategories.first()) }
    val context = LocalContext.current
    val categories = uiState.categories.ifEmpty { DefaultKnowledgeCategories }
    val filteredKnowledge = knowledgeList.filter { it.category == selectedCategory }

    LaunchedEffect(uiState.collectError) {
        val error = uiState.collectError ?: return@LaunchedEffect
        Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
        onClearError()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "科普",
                        color = PaperRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    NoRippleIconButton(onClick = onBack) {
                        Icon(painter = painterResource(id = R.drawable.ic_back), contentDescription = "返回", tint = Color.Gray)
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                windowInsets = WindowInsets.statusBars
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
            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "已收集${uiState.readCount}个剪纸小知识 · 今日${uiState.todayReadCount}/${uiState.dailyLimit}",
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
                        .fillMaxWidth(if (uiState.totalCount > 0) uiState.readCount.toFloat() / uiState.totalCount else 0f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(PaperRed)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            CategoryTabs(
                categories = categories,
                selected = selectedCategory,
                onSelect = { selectedCategory = it }
            )
            Spacer(modifier = Modifier.height(20.dp))

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PaperRed)
                    }
                }

                filteredKnowledge.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "该分类暂无科普内容",
                            color = Color(0xFF8A7A68),
                            fontSize = 16.sp
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 92.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredKnowledge, key = { it.id }) { item ->
                            KnowledgeCard(
                                item = item,
                                onClick = {
                                    selectedItemId = item.id
                                    onKnowledgeClick(item) {
                                        selectedItemId = item.id
                                    }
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
            onAnswer = { answer, callback -> onAnswerKnowledge(selectedItem, answer, callback) },
            onCollect = { callback -> onCollectKnowledge(selectedItem, callback) },
            onDismiss = { selectedItemId = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KePuCollectionScreen(
    collectionList: List<KnowledgeItem>,
    submissionList: List<KnowledgeSubmissionItem>,
    isLoading: Boolean,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSubmitKnowledge: (
        category: String,
        title: String,
        content: String,
        questionType: String,
        questionText: String,
        optionsJson: String,
        answer: String,
        answerExplanation: String,
        imageUris: List<Uri>,
        onDone: (Boolean, String) -> Unit
    ) -> Unit,
    onDeleteSubmission: (KnowledgeSubmissionItem, (Boolean, String) -> Unit) -> Unit
) {
    var showSubmitDialog by rememberSaveable { mutableStateOf(false) }
    var selectedCollectionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedSubmissionId by rememberSaveable { mutableStateOf<Long?>(null) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "我的收集",
                        color = PaperRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    NoRippleIconButton(onClick = onBack) {
                        Icon(painter = painterResource(id = R.drawable.ic_back), contentDescription = "返回", tint = Color.Gray)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color(0xFFFCF9F2)
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PaperRed)
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    if (maxWidth < 620.dp) {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item {
                                CollectionColumn(
                                    collectionList = collectionList,
                                    onItemClick = { selectedCollectionId = it.id },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            item {
                                SubmissionColumn(
                                    submissionList = submissionList,
                                    onCreate = { showSubmitDialog = true },
                                    onItemClick = { selectedSubmissionId = it.id },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            CollectionColumn(
                                collectionList = collectionList,
                                onItemClick = { selectedCollectionId = it.id },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            SubmissionColumn(
                                submissionList = submissionList,
                                onCreate = { showSubmitDialog = true },
                                onItemClick = { selectedSubmissionId = it.id },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        KnowledgeSubmitDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showSubmitDialog = false },
            onSubmit = { category, title, content, questionType, questionText, optionsJson, answer, explanation, imageUris ->
                onSubmitKnowledge(category, title, content, questionType, questionText, optionsJson, answer, explanation, imageUris) { ok, message ->
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    if (ok) showSubmitDialog = false
                }
            }
        )
    }

    val selectedCollection = collectionList.firstOrNull { it.id == selectedCollectionId }
    if (selectedCollection != null) {
        KnowledgeDetailDialog(
            item = selectedCollection,
            onAnswer = { _, callback -> callback(true, selectedCollection.answerExplanation) },
            onCollect = { callback -> callback(false) },
            onDismiss = { selectedCollectionId = null }
        )
    }

    val selectedSubmission = submissionList.firstOrNull { it.id == selectedSubmissionId }
    if (selectedSubmission != null) {
        KnowledgeSubmissionDetailDialog(
            item = selectedSubmission,
            onDelete = { callback ->
                onDeleteSubmission(selectedSubmission) { ok, message ->
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    if (ok) selectedSubmissionId = null
                    callback(ok)
                }
            },
            onDismiss = { selectedSubmissionId = null }
        )
    }
}

@Composable
private fun CategoryTabs(
    categories: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(categories) { category ->
            val active = category == selected
            Surface(
                modifier = Modifier.noRippleClickable { onSelect(category) },
                shape = RoundedCornerShape(10.dp),
                color = if (active) PaperRed else Color(0xFFFFF4E6),
                border = BorderStroke(1.dp, if (active) PaperRed else Color(0xFFFFE0A3))
            ) {
                Text(
                    text = category,
                    color = if (active) Color.White else Color(0xFF8B5A2B),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun KnowledgeCard(
    item: KnowledgeItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDone = item.isCollected
    val bgColor = if (isDone) Color(0xFFF0EBE1) else Color(0xFFFCF4E6)
    val borderColor = if (isDone) Color.Transparent else Color(0xFFFFE0A3)
    val textColor = if (isDone) Color(0xFFAAAAAA) else Color(0xFF8B5A2B)

    Surface(
        modifier = modifier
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
            KnowledgeCardImage(
                imageUrls = item.imageUrls,
                dimmed = isDone,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.title,
                fontSize = 12.sp,
                color = textColor,
                fontWeight = if (isDone) FontWeight.Normal else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CollectionColumn(
    collectionList: List<KnowledgeItem>,
    onItemClick: (KnowledgeItem) -> Unit,
    modifier: Modifier
) {
    Column(modifier = modifier) {
        SectionHeader(title = "收集栏", subtitle = "${collectionList.size} 个小知识")
        Spacer(modifier = Modifier.height(12.dp))
        if (collectionList.isEmpty()) {
            EmptyPanel("还没有收集的小卡")
        } else {
            ResponsiveKnowledgeGrid {
                collectionList.forEach { item ->
                    KnowledgeCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.width(it)
                    )
                }
            }
        }
    }
}

@Composable
private fun SubmissionColumn(
    submissionList: List<KnowledgeSubmissionItem>,
    onCreate: () -> Unit,
    onItemClick: (KnowledgeSubmissionItem) -> Unit,
    modifier: Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(title = "制作栏", subtitle = "${submissionList.size} 条投稿", modifier = Modifier.weight(1f))
            Button(
                onClick = onCreate,
                colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("上传科普", color = Color.White, fontSize = 13.sp)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (submissionList.isEmpty()) {
            EmptyPanel("还没有自制科普")
        } else {
            ResponsiveKnowledgeGrid {
                submissionList.forEach { item ->
                    KnowledgeSubmissionTile(
                        item = item,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.width(it)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(title, color = PaperRed, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Color(0xFF8A7A68), fontSize = 12.sp)
    }
}

@Composable
private fun EmptyPanel(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .background(Color(0xFFFFF7EA), RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFFFFE0A3), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color(0xFF8A7A68), fontSize = 15.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResponsiveKnowledgeGrid(content: @Composable (cardWidth: androidx.compose.ui.unit.Dp) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val minCardWidth = 92.dp
        val gap = 16.dp
        val columns = ((maxWidth + gap) / (minCardWidth + gap)).toInt().coerceAtLeast(1)
        val cardWidth = (maxWidth - gap * (columns - 1)) / columns.toFloat()
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            content(cardWidth)
        }
    }
}

@Composable
private fun KnowledgeCardImage(
    imageUrls: String,
    dimmed: Boolean,
    modifier: Modifier
) {
    val imageUrl = firstKnowledgeImageUrl(imageUrls)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF4E6D2),
        modifier = modifier
            .aspectRatio(1f)
            .alpha(if (dimmed) 0.58f else 1f)
    ) {
        if (imageUrl != null) {
            AppAsyncImage(
                model = imageUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.fz_cover),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().padding(8.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun KnowledgeSubmissionTile(
    item: KnowledgeSubmissionItem,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val bgColor = if (item.status == "ADOPTED") Color(0xFFF0EBE1) else Color(0xFFFCF4E6)
    val borderColor = if (item.status == "ADOPTED") Color.Transparent else Color(0xFFFFE0A3)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.aspectRatio(0.75f).noRippleClickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.padding(8.dp)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                KnowledgeCardImage(
                    imageUrls = item.imageUrls,
                    dimmed = item.status == "ADOPTED",
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    item.title,
                    color = Color(0xFF8B5A2B),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                StatusChip(item.status)
            }
        }
    }
}

@Composable
private fun StatusChip(status: String) {
    val (text, bg, fg) = when (status) {
        "ADOPTED" -> Triple("已采纳", Color(0xFFE3F5DE), Color(0xFF26713B))
        "REJECTED" -> Triple("未采纳", Color(0xFFFFE4DC), PaperRed)
        else -> Triple("待审核", Color(0xFFFFF1C9), Color(0xFF986300))
    }
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
    }
}

@Composable
fun KnowledgeDetailDialog(
    item: KnowledgeItem,
    onAnswer: (String, (Boolean, String) -> Unit) -> Unit,
    onCollect: ((Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedAnswer by remember(item.id) { mutableStateOf("") }
    var answerSubmitted by remember(item.id) { mutableStateOf(item.isAnsweredCorrect) }
    var answerCorrect by remember(item.id) { mutableStateOf(item.isAnsweredCorrect) }
    var explanation by remember(item.id) { mutableStateOf(item.answerExplanation) }
    var collecting by remember(item.id) { mutableStateOf(false) }
    val contentScroll = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFFF9F5EC),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(item.title, color = PaperRed, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                    KnowledgeImageStrip(imageUrls = item.imageUrls)
                    Column(
                        modifier = Modifier
                            .height(190.dp)
                            .verticalScroll(contentScroll)
                    ) {
                        Text(item.content, color = Color(0xFF333333), fontSize = 16.sp, lineHeight = 26.sp, textAlign = TextAlign.Justify)
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Text(item.questionText, color = Color(0xFF5D4037), fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    AnswerOptions(
                        item = item,
                        selectedAnswer = selectedAnswer,
                        enabled = !answerSubmitted || !answerCorrect,
                        onSelect = { selectedAnswer = it }
                    )
                    if (explanation.isNotBlank() && answerSubmitted) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(explanation, color = if (answerCorrect) Color(0xFF26713B) else PaperRed, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    if (!answerCorrect) {
                        Button(
                            onClick = {
                                if (selectedAnswer.isBlank()) return@Button
                                onAnswer(selectedAnswer) { correct, message ->
                                    answerSubmitted = true
                                    answerCorrect = correct
                                    explanation = message
                                }
                            },
                            enabled = selectedAnswer.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("提交答案")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                                Text("暂不收集", color = Color(0xFF8A7A68))
                            }
                            Button(
                                onClick = {
                                    collecting = true
                                    onCollect { success ->
                                        collecting = false
                                        if (success) onDismiss()
                                    }
                                },
                                enabled = !collecting && !item.isCollected,
                                colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (item.isCollected) "已收集" else "收集")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(56.dp)
                    .ambientShadow(elevation = 4.dp, shape = CircleShape)
                    .noRippleClickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.Black, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

@Composable
fun KnowledgeSubmissionDetailDialog(
    item: KnowledgeSubmissionItem,
    onDelete: ((Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var deleting by remember(item.id) { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFFF9F5EC),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.title, color = PaperRed, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusChip(item.status)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    KnowledgeImageStrip(imageUrls = item.imageUrls)
                    Text("【${item.category}】${item.content}", color = Color(0xFF333333), fontSize = 15.sp, lineHeight = 24.sp, modifier = Modifier.height(150.dp).verticalScroll(rememberScrollState()))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(item.questionText, color = Color(0xFF5D4037), fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                    val options = if (item.questionType == "SINGLE_CHOICE") parseOptions(item.optionsJson) else listOf("正确", "错误")
                    if (options.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("选项：${options.joinToString(" / ")}", color = Color(0xFF5F5144), fontSize = 13.sp, lineHeight = 19.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("答案：${item.answer}", color = Color(0xFF5F5144), fontSize = 13.sp)
                    if (item.answerExplanation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(item.answerExplanation, color = Color(0xFF8A7A68), fontSize = 13.sp, lineHeight = 19.sp)
                    }
                    if (item.reviewNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(item.reviewNote, color = Color(0xFF986300), fontSize = 12.sp, lineHeight = 18.sp)
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = {
                            deleting = true
                            onDelete { deleting = false }
                        },
                        enabled = !deleting,
                        colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (item.status == "ADOPTED") "从制作栏删除" else "删除投稿")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(56.dp)
                    .ambientShadow(elevation = 4.dp, shape = CircleShape)
                    .noRippleClickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.Black, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

@Composable
private fun KnowledgeImageStrip(imageUrls: String) {
    val images = fullKnowledgeImageUrls(imageUrls)
    if (images.isEmpty()) return
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
    ) {
        items(images) { imageUrl ->
            AppAsyncImage(
                model = imageUrl,
                contentDescription = null,
                modifier = Modifier.size(74.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun AnswerOptions(
    item: KnowledgeItem,
    selectedAnswer: String,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    val options = if (item.questionType == "SINGLE_CHOICE") {
        parseOptions(item.optionsJson).ifEmpty { listOf("A", "B", "C", "D") }
    } else {
        listOf("正确" to "true", "错误" to "false")
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (item.questionType == "SINGLE_CHOICE") {
            options.filterIsInstance<String>().forEach { option ->
                AnswerOptionRow(
                    label = option,
                    selected = selectedAnswer == option,
                    enabled = enabled,
                    onClick = { onSelect(option) }
                )
            }
        } else {
            options.filterIsInstance<Pair<String, String>>().forEach { (label, value) ->
                AnswerOptionRow(
                    label = label,
                    selected = selectedAnswer == value,
                    enabled = enabled,
                    onClick = { onSelect(value) }
                )
            }
        }
    }
}

@Composable
private fun AnswerOptionRow(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().noRippleClickable { if (enabled) onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Color(0xFFFFEFE7) else Color.White,
        border = BorderStroke(1.dp, if (selected) PaperRed else Color(0xFFE8D8C5))
    ) {
        Text(label, color = if (selected) PaperRed else Color(0xFF5D4037), fontSize = 14.sp, modifier = Modifier.padding(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KnowledgeSubmitDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String, String, String, List<Uri>) -> Unit
) {
    var category by rememberSaveable { mutableStateOf(DefaultKnowledgeCategories.first()) }
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var questionType by rememberSaveable { mutableStateOf("TRUE_FALSE") }
    var questionText by rememberSaveable { mutableStateOf("") }
    var optionsText by rememberSaveable { mutableStateOf("") }
    var answer by rememberSaveable { mutableStateOf("false") }
    var explanation by rememberSaveable { mutableStateOf("") }
    var imageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val context = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        val remaining = 9 - imageUris.size
        imageUris = (imageUris + uris.take(remaining)).distinct().take(9)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFFF9F5EC), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("上传科普", color = PaperRed, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "关闭") }
                }
                CategoryTabs(categories = DefaultKnowledgeCategories, selected = category, onSelect = { category = it })
                FormField(value = title, onValueChange = { title = it }, label = "标题")
                FormField(value = content, onValueChange = { content = it }, label = "内容", minLines = 4)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuestionTypeChip("判断题", questionType == "TRUE_FALSE") {
                        questionType = "TRUE_FALSE"
                        answer = "false"
                    }
                    QuestionTypeChip("单选题", questionType == "SINGLE_CHOICE") {
                        questionType = "SINGLE_CHOICE"
                        answer = ""
                    }
                }
                FormField(value = questionText, onValueChange = { questionText = it }, label = "题目")
                if (questionType == "SINGLE_CHOICE") {
                    FormField(value = optionsText, onValueChange = { optionsText = it }, label = "选项（用逗号分隔）")
                    FormField(value = answer, onValueChange = { answer = it }, label = "正确答案（填写完整选项文本）")
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuestionTypeChip("正确", answer == "true") { answer = "true" }
                        QuestionTypeChip("错误", answer == "false") { answer = "false" }
                    }
                }
                FormField(value = explanation, onValueChange = { explanation = it }, label = "答案解析", minLines = 2)
                ImagePickerStrip(
                    imageUris = imageUris,
                    onAdd = { imagePicker.launch("image/*") },
                    onRemove = { uri -> imageUris = imageUris - uri }
                )
                Button(
                    onClick = {
                        if (title.isBlank() || content.isBlank() || questionText.isBlank() || answer.isBlank()) {
                            Toast.makeText(context, "请补全标题、内容、题目和答案", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val optionsJson = if (questionType == "SINGLE_CHOICE") {
                            optionsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.joinToString(prefix = "[\"", postfix = "\"]", separator = "\",\"") { it.replace("\"", "") }
                        } else {
                            "[\"正确\",\"错误\"]"
                        }
                        onSubmit(category, title, content, questionType, questionText, optionsJson, answer, explanation, imageUris)
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text("提交审核")
                    }
                }
            }
        }
    }
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        minLines = minLines,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PaperRed,
            unfocusedBorderColor = Color(0xFFE8D8C5),
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
private fun QuestionTypeChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.noRippleClickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) PaperRed else Color.White,
        border = BorderStroke(1.dp, if (selected) PaperRed else Color(0xFFE8D8C5))
    ) {
        Text(text, color = if (selected) Color.White else Color(0xFF8B5A2B), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImagePickerStrip(
    imageUris: List<Uri>,
    onAdd: () -> Unit,
    onRemove: (Uri) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        imageUris.forEach { uri ->
            Box(modifier = Modifier.size(72.dp)) {
                AppAsyncImage(
                    model = uri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Color.White),
                    contentScale = ContentScale.Crop
                )
                IconButton(
                    onClick = { onRemove(uri) },
                    modifier = Modifier.align(Alignment.TopEnd).size(24.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
        if (imageUris.size < 9) {
            Box(
                modifier = Modifier.size(72.dp).background(Color.White, RoundedCornerShape(10.dp)).border(1.dp, Color(0xFFE8D8C5), RoundedCornerShape(10.dp)).noRippleClickable(onClick = onAdd),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "添加图片", tint = Color(0xFF8A7A68))
            }
        }
    }
}

private fun parseOptions(raw: String): List<String> {
    return raw.trim()
        .removePrefix("[")
        .removeSuffix("]")
        .split(",")
        .map { it.trim().trim('"') }
        .filter { it.isNotBlank() }
}

private fun firstKnowledgeImageUrl(raw: String): String? {
    return fullKnowledgeImageUrls(raw).firstOrNull()
}

private fun fullKnowledgeImageUrls(raw: String): List<String> {
    return raw.split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .mapNotNull { ApiService.getFullImageUrl(it) }
}
