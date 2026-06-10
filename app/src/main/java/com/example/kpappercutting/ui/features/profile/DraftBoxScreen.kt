package com.example.kpappercutting.ui.features.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.example.kpappercutting.ui.components.AppAsyncImage
import coil.request.ImageRequest
import com.example.kpappercutting.R
import com.example.kpappercutting.data.draft.DraftEntity
import com.example.kpappercutting.data.draft.DraftRepository
import com.example.kpappercutting.ui.theme.BackgroundCream
import com.example.kpappercutting.ui.theme.PaperRed
import com.example.kpappercutting.util.createDraftShareUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DraftBoxScreen(
    onBack: () -> Unit,
    onOpenDraft: (String) -> Unit,
    onShareDraft: (draftUri: android.net.Uri, coverUri: android.net.Uri) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val draftRepository = remember(context) { DraftRepository.getInstance(context) }
    val coroutineScope = rememberCoroutineScope()
    var drafts by remember { mutableStateOf<List<DraftEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var pendingDeleteDraft by remember { mutableStateOf<DraftEntity?>(null) }
    var pendingRenameDraft by remember { mutableStateOf<DraftEntity?>(null) }

    LaunchedEffect(Unit) {
        isLoading = true
        drafts = withContext(Dispatchers.IO) {
            draftRepository.listDrafts()
        }
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back),
                    contentDescription = "返回",
                )
            }
            Text(
                text = "草稿箱",
                color = Color(0xFF2A211D),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PaperRed)
                }
            }

            drafts.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("暂无草稿", color = Color(0xFF8A7A68))
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(drafts, key = { it.draftId }) { draft ->
                        DraftGridCard(
                            draft = draft,
                            onClick = { onOpenDraft(draft.draftId) },
                            onTitleClick = { pendingRenameDraft = draft },
                            onShareClick = {
                                coroutineScope.launch {
                                    val result = runCatching {
                                        withContext(Dispatchers.IO) {
                                            draftRepository.prepareDraftForSharing(draft.draftId)
                                        }
                                    }
                                    result.fold(
                                        onSuccess = { sharePackage ->
                                            onShareDraft(
                                                createDraftShareUri(context, sharePackage.draftFile),
                                                createDraftShareUri(context, sharePackage.thumbnailFile)
                                            )
                                        },
                                        onFailure = { throwable ->
                                            Toast.makeText(
                                                context,
                                                throwable.message ?: "草稿分享失败",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                }
                            },
                            onDeleteClick = { pendingDeleteDraft = draft }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteDraft?.let { draft ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDraft = null },
            containerColor = BackgroundCream,
            title = { Text("删除草稿？") },
            text = { Text("删除后无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteDraft = null
                        coroutineScope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) {
                                    draftRepository.deleteDraft(draft.draftId)
                                }
                            }
                            result.fold(
                                onSuccess = {
                                    drafts = withContext(Dispatchers.IO) {
                                        draftRepository.listDrafts()
                                    }
                                    Toast.makeText(context, "草稿已删除", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { throwable ->
                                    Toast.makeText(
                                        context,
                                        throwable.message ?: "草稿删除失败",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    }
                ) {
                    Text("删除", color = PaperRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDraft = null }) {
                    Text("取消")
                }
            }
        )
    }

    pendingRenameDraft?.let { draft ->
        DraftRenameDialog(
            initialTitle = draft.title,
            onDismiss = { pendingRenameDraft = null },
            onConfirm = { title ->
                pendingRenameDraft = null
                coroutineScope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            draftRepository.renameDraft(
                                draftId = draft.draftId,
                                title = title
                            )
                        }
                    }
                    result.fold(
                        onSuccess = {
                            drafts = withContext(Dispatchers.IO) {
                                draftRepository.listDrafts()
                            }
                            Toast.makeText(context, "草稿名称已修改", Toast.LENGTH_SHORT).show()
                        },
                        onFailure = { throwable ->
                            Toast.makeText(
                                context,
                                throwable.message ?: "草稿名称修改失败",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun DraftGridCard(
    draft: DraftEntity,
    onClick: () -> Unit,
    onTitleClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            AppAsyncImage(
                model = draft.toImageModel(context),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = draft.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onTitleClick),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = draft.updatedAt.formatDraftTime(),
                    modifier = Modifier.weight(1f),
                    color = Color(0xFF8A7A68),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "分享剪纸",
                        modifier = Modifier.size(18.dp),
                        tint = PaperRed
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "删除草稿",
                        modifier = Modifier.size(18.dp),
                        tint = PaperRed
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftRenameDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    val trimmedTitle = title.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundCream,
        title = { Text("更改草稿名称") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "草稿名称",
                    color = Color(0xFF6A5A4A),
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(trimmedTitle) },
                enabled = trimmedTitle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PaperRed,
                    contentColor = Color.White,
                    disabledContainerColor = PaperRed.copy(alpha = 0.35f),
                    disabledContentColor = Color.White.copy(alpha = 0.8f)
                )
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = PaperRed)
            }
        }
    )
}

private fun Long.formatDraftTime(): String {
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(this))
}

private fun DraftEntity.toImageModel(context: android.content.Context): ImageRequest {
    val versionedData = if (thumbnailPath.startsWith("http")) {
        "$thumbnailPath?v=$updatedAt"
    } else {
        File(thumbnailPath)
    }
    val cacheKey = "draft-thumbnail-$draftId-$updatedAt"
    return ImageRequest.Builder(context)
        .data(versionedData)
        .memoryCacheKey(cacheKey)
        .diskCacheKey(cacheKey)
        .build()
}
