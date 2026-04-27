package com.example.kpappercutting.ui.features.creation

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kpappercutting.ui.NoRippleIconButton
import com.example.kpappercutting.ui.noRippleClickable
import com.example.kpappercutting.ui.theme.PaperRed
import kotlin.math.roundToInt

@Composable
fun AiPortraitGenerationScreen(
    previewBitmap: Bitmap?,
    isProcessing: Boolean,
    statusMessage: String?,
    initialSessionState: CreateRouteSessionState?,
    onBack: () -> Unit,
    onSessionStateChange: (CreateRouteSessionState) -> Unit,
    onGenerate: (AiPortraitGenerationRequest) -> Unit,
    onApplyToCanvas: (Boolean) -> Unit
) {
    val restoredState = initialSessionState ?: CreateRouteSessionState()
    var selectedImageUriString by rememberSaveable(restoredState.selectedReferenceImageUriString) {
        mutableStateOf(restoredState.selectedReferenceImageUriString)
    }
    var selectedStyle by rememberSaveable(restoredState.selectedStyleName) {
        mutableStateOf(
            AiPortraitStylePreset.entries.firstOrNull { it.name == restoredState.selectedStyleName }
                ?: AiPortraitStylePreset.PAPER_CUT
        )
    }
    var prompt by rememberSaveable(restoredState.prompt) { mutableStateOf(restoredState.prompt) }
    var generationStrength by rememberSaveable(restoredState.generationStrength) {
        mutableStateOf(restoredState.generationStrength)
    }
    var replaceExistingSketch by rememberSaveable(restoredState.replaceExistingSketch) {
        mutableStateOf(restoredState.replaceExistingSketch)
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        selectedImageUriString = uri?.toString()
    }

    LaunchedEffect(
        selectedImageUriString,
        selectedStyle,
        prompt,
        generationStrength,
        replaceExistingSketch,
        statusMessage,
        initialSessionState?.portraitPreviewUriString
    ) {
        onSessionStateChange(
            CreateRouteSessionState(
                portraitPreviewUriString = initialSessionState?.portraitPreviewUriString,
                portraitStatusMessage = statusMessage,
                selectedReferenceImageUriString = selectedImageUriString,
                selectedStyleName = selectedStyle.name,
                prompt = prompt,
                generationStrength = generationStrength,
                replaceExistingSketch = replaceExistingSketch
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDF8F2))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NoRippleIconButton(
                onClick = onBack,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Color(0xFF4B443C)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "AI 人像剪纸",
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xFF2A2723),
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "1. 上传参考图",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF302C28)
                )
                Text(
                    text = "当前先走客户端上传和请求骨架。接入真实服务后，这里会把图片与提示词一起发送到生成接口。",
                    color = Color(0xFF7C736A),
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
                Surface(
                    modifier = Modifier.noRippleClickable {
                        launcher.launch(arrayOf("image/png", "image/jpeg", "image/*"))
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFF6EFE8)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (selectedImageUriString == null) "选择图片" else "重新选择图片",
                            color = PaperRed,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                selectedImageUriString?.let { uriString ->
                    Text(
                        text = uriString,
                        color = Color(0xFF93897F),
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "2. 生成请求",
                    color = Color(0xFF302C28),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                AiPortraitStylePreset.entries.forEach { style ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .noRippleClickable {
                                selectedStyle = style
                                if (prompt.isBlank() || prompt == selectedStyle.promptHint) {
                                    prompt = style.promptHint
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedStyle == style,
                            onClick = {
                                selectedStyle = style
                                prompt = style.promptHint
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = style.label,
                                color = Color(0xFF302C28),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = style.promptHint,
                                color = Color(0xFF7C736A),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("提示词") },
                    minLines = 3,
                    shape = RoundedCornerShape(16.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "风格强度",
                            color = Color(0xFF302C28),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(generationStrength * 100).roundToInt()}%",
                            color = PaperRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "真实服务接入后，这个参数会映射到图生图的风格化强度。",
                        color = Color(0xFF7C736A),
                        fontSize = 12.sp
                    )
                    Slider(
                        value = generationStrength,
                        onValueChange = { generationStrength = it },
                        colors = SliderDefaults.colors(
                            thumbColor = PaperRed,
                            activeTrackColor = PaperRed,
                            inactiveTrackColor = Color(0xFFE7E1DA)
                        )
                    )
                }
                Button(
                    onClick = {
                        val uri = selectedImageUriString?.let(Uri::parse) ?: return@Button
                        onGenerate(
                            AiPortraitGenerationRequest(
                                referenceImageUri = uri,
                                prompt = prompt.ifBlank { selectedStyle.promptHint },
                                stylePreset = selectedStyle,
                                strength = generationStrength
                            )
                        )
                    },
                    enabled = !isProcessing && selectedImageUriString != null,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = if (isProcessing) "正在上传并请求生成..." else "上传并生成预览",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "3. 结果预览与回填",
                    color = Color(0xFF302C28),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                statusMessage?.let {
                    Text(
                        text = it,
                        color = Color(0xFF7C736A),
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .background(Color(0xFFF7F2EC), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "预览图",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        )
                    } else {
                        Text(
                            text = "生成完成后会在这里显示服务端返回的预览结果",
                            color = Color(0xFF948A80),
                            fontSize = 13.sp
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "覆盖当前草稿",
                            color = Color(0xFF302C28),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "关闭时会把服务端返回的新图层叠加到现有草稿层。",
                            color = Color(0xFF7C736A),
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = replaceExistingSketch,
                        onCheckedChange = { replaceExistingSketch = it }
                    )
                }
                Button(
                    onClick = { onApplyToCanvas(replaceExistingSketch) },
                    enabled = previewBitmap != null && !isProcessing,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "附着到创作画布",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
