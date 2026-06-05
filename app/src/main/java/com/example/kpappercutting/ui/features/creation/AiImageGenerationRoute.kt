package com.example.kpappercutting.ui.features.creation

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kpappercutting.R
import com.example.kpappercutting.ui.theme.PaperRed
import com.example.kpappercutting.util.GalleryExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AiImageGenerationRoute(
    title: String,
    onBack: () -> Unit,
    onUseForPaperCut: (GeneratedAiImage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { AiImageGenerationRepository(context) }
    var prompt by rememberSaveable { mutableStateOf("") }
    var selectedReferenceUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var isGenerating by rememberSaveable { mutableStateOf(false) }
    var generatedImages by remember { mutableStateOf<List<GeneratedAiImage>>(emptyList()) }
    var selectedImageIndex by rememberSaveable { mutableIntStateOf(-1) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        selectedReferenceUriString = uri?.toString()
        generatedImages = emptyList()
        selectedImageIndex = -1
    }

    val selectedReferenceUri = selectedReferenceUriString?.let(Uri::parse)
    val activeImage = generatedImages.getOrNull(selectedImageIndex)

    AiImageGenerationScreen(
        title = title,
        prompt = prompt,
        onPromptChange = {
            prompt = it
            generatedImages = emptyList()
            selectedImageIndex = -1
        },
        selectedReferenceUriString = selectedReferenceUriString,
        isGenerating = isGenerating,
        generatedImages = generatedImages,
        selectedImageIndex = selectedImageIndex,
        onBack = onBack,
        onChooseImage = { launcher.launch(arrayOf("image/png", "image/jpeg", "image/webp", "image/*")) },
        onRemoveImage = {
            selectedReferenceUriString = null
            generatedImages = emptyList()
            selectedImageIndex = -1
        },
        onGenerate = {
            val trimmedPrompt = prompt.trim()
            if (trimmedPrompt.isBlank() && selectedReferenceUri == null) {
                Toast.makeText(context, "请先描述你的构思，或选择一张参考图片", Toast.LENGTH_SHORT).show()
                return@AiImageGenerationScreen
            }
            scope.launch {
                isGenerating = true
                selectedImageIndex = -1
                val result = withContext(Dispatchers.IO) {
                    repository.generate(
                        AiImageGenerationRequest(
                            prompt = trimmedPrompt.ifBlank { "将参考图片转绘成剪纸风格" },
                            referenceImageUri = selectedReferenceUri
                        )
                    )
                }
                isGenerating = false
                result.fold(
                    onSuccess = { images ->
                        generatedImages = images
                        selectedImageIndex = if (images.isNotEmpty()) 0 else -1
                    },
                    onFailure = { throwable ->
                        Toast.makeText(
                            context,
                            throwable.message ?: "AI 生图失败",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        },
        onSelectImage = { selectedImageIndex = it },
        onSave = {
            val image = activeImage ?: return@AiImageGenerationScreen
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    GalleryExporter.exportBitmapToGallery(
                        context = context,
                        bitmap = image.bitmap,
                        displayNamePrefix = "ai_papercut"
                    )
                }
                val message = result.fold(
                    onSuccess = { fileName -> "已保存到相册：$fileName" },
                    onFailure = { throwable -> throwable.message ?: "保存失败" }
                )
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        },
        onUseForPaperCut = {
            val image = activeImage ?: return@AiImageGenerationScreen
            onUseForPaperCut(image)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiImageGenerationScreen(
    title: String,
    prompt: String,
    onPromptChange: (String) -> Unit,
    selectedReferenceUriString: String?,
    isGenerating: Boolean,
    generatedImages: List<GeneratedAiImage>,
    selectedImageIndex: Int,
    onBack: () -> Unit,
    onChooseImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onGenerate: () -> Unit,
    onSelectImage: (Int) -> Unit,
    onSave: () -> Unit,
    onUseForPaperCut: () -> Unit
) {
    val hasActionableImage = selectedImageIndex in generatedImages.indices

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            title,
                            color = PaperRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(end = 48.dp)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_back),
                            contentDescription = "返回",
                            tint = Color.Gray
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "描述你的构思",
                    fontSize = 16.sp,
                    color = Color(0xFF555555)
                )
                OutlinedButton(
                    onClick = onChooseImage,
                    enabled = !isGenerating,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PaperRed),
                    contentPadding = PaddingValues(
                        horizontal = 14.dp,
                        vertical = 6.dp
                    ),
                    modifier = Modifier.defaultMinSize(
                        minWidth = 1.dp,
                        minHeight = 1.dp
                    )
                ) {
                    Text(
                        text = if (selectedReferenceUriString == null) "选择图片" else "重新选择",
                        color = PaperRed,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            PromptInputBox(
                prompt = prompt,
                onPromptChange = onPromptChange,
                selectedReferenceUriString = selectedReferenceUriString,
                onRemoveImage = onRemoveImage
            )

            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = onGenerate,
                enabled = !isGenerating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = PaperRed)
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = if (isGenerating) "AI 正在绘制中..." else "开始生图",
                    fontSize = 16.sp,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(34.dp))
            ResultPreviewGrid(
                generatedImages = generatedImages,
                selectedImageIndex = selectedImageIndex,
                onSelectImage = onSelectImage
            )

            Spacer(modifier = Modifier.height(28.dp))
            AnimatedVisibility(
                visible = hasActionableImage,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onUseForPaperCut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = PaperRed)
                    ) {
                        Text(
                            text = "去剪刻",
                            fontSize = 16.sp,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(
                        onClick = onSave,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            tint = PaperRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "保存",
                            color = PaperRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun PromptInputBox(
    prompt: String,
    onPromptChange: (String) -> Unit,
    selectedReferenceUriString: String?,
    onRemoveImage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF3E9DD))
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        selectedReferenceUriString?.let { uriString ->

            Box(
                modifier = Modifier
                    .padding(
                        start = 8.dp,
                        top = 14.dp,
                        end = 14.dp,
                        bottom = 8.dp
                    )
                    .size(128.dp)
            ) {
                AsyncImage(
                    model = Uri.parse(uriString),
                    contentDescription = "参考图片",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.42f)),
                    contentScale = ContentScale.Crop
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 10.dp, y = (-10).dp)
                        .size(20.dp)
                        .background(
                            color = Color.White.copy(alpha = 0.9f),
                            shape = CircleShape
                        )
                        .border(1.dp, Color(0xFF555555), CircleShape)
                        .clickable(onClick = onRemoveImage),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "移除图片",
                        tint = Color(0xFF555555),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        TextField(
            value = prompt,
            onValueChange = onPromptChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 126.dp),
            placeholder = {
                Text(
                    text = "例如：一只抱着锦鲤的小猫；已选图片时可不填",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun ResultPreviewGrid(
    generatedImages: List<GeneratedAiImage>,
    selectedImageIndex: Int,
    onSelectImage: (Int) -> Unit
) {
    val slotCount = 2
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(slotCount) { index ->
            AiImagePreviewSlot(
                image = generatedImages.getOrNull(index),
                isSelected = selectedImageIndex == index,
                onClick = {
                    if (generatedImages.getOrNull(index) != null) {
                        onSelectImage(index)
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AiImagePreviewSlot(
    image: GeneratedAiImage?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(170.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF3E9DD))
            .then(
                if (isSelected && image != null) {
                    Modifier.border(3.dp, PaperRed, RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .clickable(enabled = image != null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (image == null) {
            Text("图", color = Color(0xFFD1B8A0), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        } else {
            Image(
                bitmap = image.bitmap.asImageBitmap(),
                contentDescription = "生成图片",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = image.technique.displayName,
                    color = PaperRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(26.dp)
                        .background(Color.White, RoundedCornerShape(999.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✓", color = PaperRed, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
