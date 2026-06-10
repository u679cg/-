package com.example.kpappercutting.ui.features.home.tiaozhan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.ui.components.AppAsyncImage
import com.example.kpappercutting.data.model.ChallengeDto
import com.example.kpappercutting.ui.NoRippleIconButton
import com.example.kpappercutting.ui.ambientShadow
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDateTime
import com.example.kpappercutting.R
import com.example.kpappercutting.ui.theme.PaperRed

@Composable
fun ChallengeScreen(
    onBack: () -> Unit,
    onNavigateToCreate: () -> Unit,
    refreshKey: Int = 0,
    viewModel: ChallengeViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val uiState = viewModel.uiState
    val response = uiState.response
    val challenge = response?.challenge
    val deadline = challenge?.deadlineDateTime()
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var showCreateConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(refreshKey) {
        viewModel.refresh(showLoading = viewModel.uiState.response == null)
    }

    LaunchedEffect(challenge?.id) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }

    LaunchedEffect(challenge?.id, response?.userStatus) {
        if (challenge == null || response?.userStatus != "ATTEMPTED") return@LaunchedEffect
        while (true) {
            delay(15_000)
            val currentDeadline = challenge.deadlineDateTime()
            if (!LocalDateTime.now().isBefore(currentDeadline)) break
            viewModel.refresh(showLoading = false)
        }
    }

    val isExpired = response?.isExpired == true || deadline?.let { !now.isBefore(it) } == true
    val buttonText = when {
        challenge == null -> "挑战已截止"
        response?.userStatus == "PARTICIPATED" -> "参与成功"
        isExpired -> "挑战已截止"
        response?.userStatus == "ATTEMPTED" -> formatRemaining(deadline, now)
        else -> "参与挑战"
    }
    val deadlineText = when {
        challenge == null -> "暂无活动"
        isExpired -> "挑战已截止"
        else -> formatRemaining(deadline, now)
    }
    val canAttempt = challenge != null && !isExpired && response?.userStatus == "NONE"

    Scaffold(
        topBar = { },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0xFFE0E0E0))
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambientShadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(0.dp)
                        ),
                    color = Color.White,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                showCreateConfirmDialog = true
                            },
                            enabled = canAttempt && !uiState.isAttempting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PaperRed,
                                disabledContainerColor = Color(0xFFC9C0B8)
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .height(48.dp)
                                .width(176.dp)
                        ) {
                            if (uiState.isAttempting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(buttonText, fontSize = 15.sp, color = Color.White, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        containerColor = Color(0xFFFCF9F2)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            NoRippleIconButton(
                onClick = onBack,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 12.dp, top = 8.dp)
                    .zIndex(2f)
            ) {
                Icon(painter = painterResource(id = R.drawable.ic_back), contentDescription = "返回", tint = Color.Gray)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(68.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Surface(
                        color = PaperRed,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = challenge?.activityLabel ?: "限时挑战 · 节气篇",
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = Color(0xFFFFEFEA),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = deadlineText,
                            color = PaperRed,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = challenge?.title ?: "暂无主题挑战",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PaperRed,
                    letterSpacing = 0.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ParticipantAvatarStack(response?.fullParticipantAvatarUrls.orEmpty())

                    Spacer(modifier = Modifier.width(12.dp))
                    Text("${response?.participantCount ?: 0}人已参与挑战", fontSize = 13.sp, color = Color(0xFF888888))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(280.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambientShadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                        ),
                    color = Color.White,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE0E0E0))
                            )
                        }

                        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                            if (uiState.isLoading) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(160.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = PaperRed)
                                }
                            } else {
                                ChallengeBody(challenge = challenge, errorMessage = uiState.errorMessage)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateConfirmDialog) {
        ChallengeCreateConfirmDialog(
            onDismiss = { showCreateConfirmDialog = false },
            onConfirm = {
                showCreateConfirmDialog = false
                onNavigateToCreate()
            }
        )
    }
}

@Composable
private fun ChallengeCreateConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFFFBF7),
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = "即刻创作？",
                color = Color(0xFF302C28),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "参与挑战需发布作品至动态圈，并带上挑战话题，审核通过后即可参与成功",
                color = Color(0xFF5E554E),
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = PaperRed
                    )
                ) {
                    Text("否", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, PaperRed),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaperRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("是", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {}
    )
}

@Composable
private fun ChallengeBody(challenge: ChallengeDto?, errorMessage: String) {
    SectionTitle("主题")

    Spacer(modifier = Modifier.height(16.dp))

    Text(
        text = when {
            errorMessage.isNotBlank() -> errorMessage
            challenge == null -> "本轮主题挑战已结束，新的活动正在准备中。"
            challenge.description.isNotBlank() -> challenge.description
            else -> "用你的剪纸作品回应本期主题，发布时带上挑战标签，审核通过后即可参与成功。"
        },
        fontSize = 16.sp,
        color = Color(0xFF555555),
        lineHeight = 26.sp,
        textAlign = TextAlign.Justify,
        modifier = Modifier.padding(start = 15.dp)
    )

    Spacer(modifier = Modifier.height(40.dp))

    Text(
        "灵感素材",
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = PaperRed,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    val images = challenge?.fullInspirationImageUrls.orEmpty().take(6)
    val tileCount = maxOf(2, images.size)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat((tileCount + 1) / 2) { rowIndex ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                repeat(2) { columnIndex ->
                    val index = rowIndex * 2 + columnIndex
                    if (index < tileCount) {
                        InspirationImageTile(
                            url = images.getOrNull(index),
                            index = index,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(40.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFFEAEAEE)))
        Text(
            text = "到底了呦",
            fontSize = 12.sp,
            color = Color(0xFFBBBBBB),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Box(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFFEAEAEE)))
    }
}

@Composable
private fun InspirationImageTile(url: String?, index: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .aspectRatio(0.85f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFDCEBCA)),
        contentAlignment = Alignment.Center
    ) {
        if (url != null) {
            AppAsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text("灵感参考 ${index + 1}", color = Color(0xFF7A9E58))
        }
    }
}

@Composable
private fun ParticipantAvatarStack(avatarUrls: List<String>) {
    val visibleUrls = avatarUrls.take(3)
    if (visibleUrls.isEmpty()) {
        Box(modifier = Modifier.width(0.dp).height(32.dp))
        return
    }

    Box(
        modifier = Modifier
            .height(32.dp)
            .width(32.dp + (20 * (visibleUrls.size - 1)).dp)
    ) {
        visibleUrls.forEachIndexed { index, url ->
            AppAsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier
                    .size(32.dp)
                    .offset(x = (20 * index).dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD6D6D6))
                    .border(2.dp, Color(0xFFFCF9F2), CircleShape)
                    .zIndex((visibleUrls.size - index).toFloat()),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(22.dp)
                .background(PaperRed)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = PaperRed)
    }
}

private fun ChallengeDto.deadlineDateTime(): LocalDateTime {
    return runCatching { LocalDateTime.parse(deadline.substringBefore(".")) }
        .getOrElse { LocalDateTime.now() }
}

private fun formatRemaining(deadline: LocalDateTime?, now: LocalDateTime): String {
    if (deadline == null) return "继续发布"
    val duration = Duration.between(now, deadline)
    if (duration.isNegative || duration.isZero) return "挑战已截止"
    val days = duration.toDays()
    val hours = duration.toHours() % 24
    val minutes = duration.toMinutes() % 60
    val seconds = duration.seconds % 60
    return if (days > 0) {
        "剩余${days}天%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "剩余%02d:%02d:%02d".format(hours, minutes, seconds)
    }
}
