package com.example.kpappercutting.ui.features.home

import android.content.Context
import android.content.Intent
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.kpappercutting.ui.components.AppAsyncImage
import com.example.kpappercutting.R
import com.example.kpappercutting.data.model.OfficialInfoItem
import com.example.kpappercutting.data.network.MediaResourceCache
import com.example.kpappercutting.ui.noRippleClickable
import com.example.kpappercutting.ui.theme.BackgroundCream
import com.example.kpappercutting.ui.theme.PanmenFontFamily
import com.example.kpappercutting.ui.theme.PaperRed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val OfficialDetailInk = Color(0xFF2F2A25)
private val OfficialDetailMuted = Color(0xFF9B7A68)
private val OfficialDetailLine = Color(0xFFE9C9B9)

@Composable
fun OfficialInfoDetailScreen(
    item: OfficialInfoItem,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isVideoPlaying by remember(item.id) { mutableStateOf(false) }
    var isVideoFullscreen by remember(item.id) { mutableStateOf(false) }
    var videoPlaybackState by remember(item.id) { mutableStateOf(OfficialVideoPlaybackState.IDLE) }
    var videoPositionMs by remember(item.id) { mutableStateOf(0L) }
    var videoDurationMs by remember(item.id) { mutableStateOf(0L) }
    val videoUrl = item.fullVideoUrl.orEmpty()
    val videoPlayerView = remember(videoUrl) {
        videoUrl
            .takeIf { it.isNotBlank() }
            ?.let { url ->
                OfficialTextureVideoView(context).apply {
                    stateListener = { videoPlaybackState = it }
                    preload(url)
                }
            }
    }

    DisposableEffect(videoPlayerView) {
        onDispose {
            videoPlayerView?.release()
        }
    }

    LaunchedEffect(videoPlayerView, videoPlaybackState) {
        while (videoPlayerView != null) {
            videoPositionMs = videoPlayerView.currentPositionMs()
            videoDurationMs = videoPlayerView.durationMs()
            delay(250)
        }
    }

    val startVideo = {
        if (videoUrl.isBlank() || videoPlayerView == null) {
            Toast.makeText(context, "暂无可播放视频", Toast.LENGTH_SHORT).show()
        } else {
            isVideoPlaying = true
            videoPlayerView.play(videoUrl)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
    ) {
        OfficialDetailDecorations()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {

            OfficialDetailHeader(
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(8.dp))

            OfficialCoverCard(
                item = item,
                isVideoPlaying = isVideoPlaying,
                isVideoFullscreen = isVideoFullscreen,
                videoPlayerView = videoPlayerView,
                videoPlaybackState = videoPlaybackState,
                videoPositionMs = videoPositionMs,
                videoDurationMs = videoDurationMs,
                onPlayVideo = startVideo,
                onTogglePlayPause = { videoPlayerView?.togglePlayPause() },
                onSeek = { positionMs -> videoPlayerView?.seekTo(positionMs) },
                onFullscreen = {
                    if (videoUrl.isNotBlank()) {
                        isVideoFullscreen = true
                        videoPlayerView?.play(videoUrl)
                    }
                }
            )

            OfficialContentCard(
                item = item
            )

            OfficialDetailFooter()

            Spacer(modifier = Modifier.height(22.dp))
        }

        if (isVideoFullscreen) {
            videoPlayerView?.let { playerView ->
                OfficialVideoFullscreenDialog(
                    playerView = playerView,
                    playbackState = videoPlaybackState,
                    positionMs = videoPositionMs,
                    durationMs = videoDurationMs,
                    onTogglePlayPause = { playerView.togglePlayPause() },
                    onSeek = { positionMs -> playerView.seekTo(positionMs) },
                    onDismiss = {
                        isVideoFullscreen = false
                    }
                )
            }
        }
    }
}

@Composable
private fun OfficialDetailHeader(
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(48.dp)
                .noRippleClickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_back),
                contentDescription = "返回",
                tint = PaperRed,
//                modifier = Modifier.size(24.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "✤",
                color = PaperRed.copy(alpha = 0.82f),
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "官方资讯",
                color = OfficialDetailInk,
                fontSize = 20.sp,
                fontFamily = PanmenFontFamily,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "✤",
                color = PaperRed.copy(alpha = 0.82f),
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun OfficialCoverCard(
    item: OfficialInfoItem,
    isVideoPlaying: Boolean,
    isVideoFullscreen: Boolean,
    videoPlayerView: OfficialTextureVideoView?,
    videoPlaybackState: OfficialVideoPlaybackState,
    videoPositionMs: Long,
    videoDurationMs: Long,
    onPlayVideo: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onFullscreen: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.52f)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFEFE5D8))
    ) {
        if (isVideoPlaying && videoPlayerView != null && !isVideoFullscreen) {
            OfficialInlineVideoPlayer(
                playerView = videoPlayerView,
                playbackState = videoPlaybackState,
                positionMs = videoPositionMs,
                durationMs = videoDurationMs,
                onTogglePlayPause = onTogglePlayPause,
                onSeek = onSeek,
                onFullscreen = onFullscreen,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isVideoPlaying && isVideoFullscreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "全屏播放中",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            AppAsyncImage(
                model = item.fullCoverImageUrl,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Surface(
            modifier = Modifier
                .padding(14.dp)
                .align(Alignment.TopStart),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFFE45B51)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.categoryLabel(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (item.hasVideo && !isVideoPlaying) {
            Surface(
                modifier = Modifier
                    .size(58.dp)
                    .align(Alignment.Center)
                    .noRippleClickable(onClick = onPlayVideo),
                shape = CircleShape,
                color = PaperRed.copy(alpha = 0.9f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OfficialInlineVideoPlayer(
    playerView: OfficialTextureVideoView,
    playbackState: OfficialVideoPlaybackState,
    positionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(Color.Black)
    ) {
        OfficialVideoView(
            playerView = playerView,
            modifier = Modifier.fillMaxSize()
        )

        OfficialVideoLoadingOverlay(
            playbackState = playbackState,
            modifier = Modifier.align(Alignment.Center)
        )

        OfficialVideoPauseOverlay(
            playbackState = playbackState,
            onTogglePlayPause = onTogglePlayPause
        )

        OfficialVideoControls(
            playbackState = playbackState,
            positionMs = positionMs,
            durationMs = durationMs,
            onTogglePlayPause = onTogglePlayPause,
            onSeek = onSeek,
            onFullscreen = onFullscreen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-24).dp)
                .fillMaxWidth()
        )
    }
}

@Composable
fun OfficialVideoFullscreenDialog(
    playerView: OfficialTextureVideoView,
    playbackState: OfficialVideoPlaybackState,
    positionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val videoModifier = if (playerView.isLandscapeVideo()) {
                    Modifier
                        .width(maxHeight)
                        .height(maxWidth)
                        .graphicsLayer { rotationZ = 90f }
                } else {
                    Modifier.fillMaxSize()
                }
                OfficialVideoView(
                    playerView = playerView,
                    modifier = videoModifier
                )
            }

            OfficialVideoLoadingOverlay(
                playbackState = playbackState,
                modifier = Modifier.align(Alignment.Center)
            )

            OfficialVideoPauseOverlay(
                playbackState = playbackState,
                onTogglePlayPause = onTogglePlayPause
            )

            OfficialVideoControls(
                playbackState = playbackState,
                positionMs = positionMs,
                durationMs = durationMs,
                onTogglePlayPause = onTogglePlayPause,
                onSeek = onSeek,
                onFullscreen = onDismiss,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-24).dp)
                    .fillMaxWidth()
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 28.dp, end = 16.dp)
                    .noRippleClickable(onClick = onDismiss),
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.62f)
            ) {
                Text(
                    text = "退出全屏",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun OfficialVideoPauseOverlay(
    playbackState: OfficialVideoPlaybackState,
    onTogglePlayPause: () -> Unit
) {
    if (playbackState == OfficialVideoPlaybackState.PAUSED || playbackState == OfficialVideoPlaybackState.READY) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.34f))
                .noRippleClickable(onClick = onTogglePlayPause),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.size(58.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.48f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = "暂停",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OfficialVideoControls(
    playbackState: OfficialVideoPlaybackState,
    positionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying = playbackState == OfficialVideoPlaybackState.PLAYING || playbackState == OfficialVideoPlaybackState.BUFFERING

    Surface(
        modifier = modifier,
        color = Color.Black.copy(alpha = 0.64f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "暂停" else "播放",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            OfficialVideoProgressBar(
                positionMs = positionMs,
                durationMs = durationMs,
                onSeek = onSeek,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
            )

            Text(
                text = "${formatVideoTime(positionMs)} / ${formatVideoTime(durationMs)}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = onFullscreen,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = "全屏",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun OfficialVideoProgressBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    var trackWidthPx by remember { mutableStateOf(1) }

    fun seekFromX(x: Float) {
        val fraction = (x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
        onSeek((safeDuration * fraction).toLong())
    }

    BoxWithConstraints(
        modifier = modifier
            .height(24.dp)
            .onSizeChanged { size -> trackWidthPx = size.width.coerceAtLeast(1) }
            .pointerInput(safeDuration) {
                detectTapGestures { offset -> seekFromX(offset.x) }
            }
            .pointerInput(safeDuration) {
                detectDragGestures(
                    onDragStart = { offset -> seekFromX(offset.x) },
                    onDrag = { change, _ ->
                        seekFromX(change.position.x)
                        change.consume()
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.Black.copy(alpha = 0.82f))
        )
        Box(
            modifier = Modifier
                .width(maxWidth * progress)
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White)
        )
        Box(
            modifier = Modifier
                .offset(x = (maxWidth * progress) - 5.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
private fun OfficialVideoView(
    playerView: OfficialTextureVideoView,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = {
            playerView.detachFromParent()
            playerView
        }
    )
}

@Composable
private fun OfficialVideoLoadingOverlay(
    playbackState: OfficialVideoPlaybackState,
    modifier: Modifier = Modifier
) {
    if (playbackState == OfficialVideoPlaybackState.PREPARING || playbackState == OfficialVideoPlaybackState.BUFFERING) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.58f)
        ) {
            Text(
                text = "加载中...",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
            )
        }
    }
}

enum class OfficialVideoPlaybackState {
    IDLE,
    PREPARING,
    READY,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR
}

private fun formatVideoTime(timeMs: Long): String {
    val totalSeconds = (timeMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

class OfficialTextureVideoView(
    context: Context
) : FrameLayout(context), TextureView.SurfaceTextureListener {
    private val textureView = TextureView(context)
    private var mediaPlayer: MediaPlayer? = null
    private var videoSurface: Surface? = null
    private var videoUrl: String = ""
    private var isPrepared = false
    private var shouldPlayWhenReady = false
    private var videoWidthPx = 0
    private var videoHeightPx = 0
    private val playbackScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var prepareJob: Job? = null
    var stateListener: ((OfficialVideoPlaybackState) -> Unit)? = null

    init {
        setBackgroundColor(android.graphics.Color.BLACK)
        textureView.surfaceTextureListener = this
        addView(
            textureView,
            LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        setOnClickListener {
            mediaPlayer?.let { player ->
                if (isPrepared && player.isPlaying) {
                    player.pause()
                    reportState(OfficialVideoPlaybackState.PAUSED)
                } else if (isPrepared) {
                    shouldPlayWhenReady = true
                    player.start()
                    reportState(OfficialVideoPlaybackState.PLAYING)
                }
            }
        }
    }

    fun preload(url: String) {
        prepare(url, playWhenReady = false)
    }

    fun play(url: String) {
        if (url == videoUrl && mediaPlayer != null) {
            shouldPlayWhenReady = true
            if (isPrepared) {
                mediaPlayer?.start()
                reportState(OfficialVideoPlaybackState.PLAYING)
            } else {
                reportState(OfficialVideoPlaybackState.PREPARING)
            }
            return
        }
        prepare(url, playWhenReady = true)
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (!isPrepared) {
            shouldPlayWhenReady = true
            reportState(OfficialVideoPlaybackState.PREPARING)
            return
        }
        if (player.isPlaying) {
            player.pause()
            reportState(OfficialVideoPlaybackState.PAUSED)
        } else {
            shouldPlayWhenReady = true
            player.start()
            reportState(OfficialVideoPlaybackState.PLAYING)
        }
    }

    fun seekTo(positionMs: Long) {
        if (!isPrepared) return
        runCatching {
            mediaPlayer?.seekTo(positionMs.toInt().coerceAtLeast(0))
        }
    }

    fun currentPositionMs(): Long {
        return runCatching {
            if (isPrepared) mediaPlayer?.currentPosition?.toLong() ?: 0L else 0L
        }.getOrDefault(0L)
    }

    fun durationMs(): Long {
        return runCatching {
            if (isPrepared) mediaPlayer?.duration?.toLong() ?: 0L else 0L
        }.getOrDefault(0L)
    }

    fun isLandscapeVideo(): Boolean {
        return videoWidthPx > videoHeightPx && videoHeightPx > 0
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        attachSurface(surface)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        detachSurface()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    fun release() {
        releasePlayer()
    }

    private fun prepare(url: String, playWhenReady: Boolean) {
        if (url.isBlank()) return
        prepareJob?.cancel()
        releasePlayer(cancelPrepare = false)
        videoUrl = url
        shouldPlayWhenReady = playWhenReady
        isPrepared = false
        reportState(OfficialVideoPlaybackState.PREPARING)
        prepareJob = playbackScope.launch {
            val dataUri = runCatching {
                MediaResourceCache.resolveVideoUri(context.applicationContext, url)
            }.getOrElse {
                Uri.parse(url)
            }
            if (videoUrl != url) return@launch
            preparePlayer(dataUri)
        }
    }

    private fun preparePlayer(dataUri: Uri) {
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, dataUri)
                videoSurface?.let { surface ->
                    setSurface(surface)
                }
                setOnPreparedListener { player ->
                    isPrepared = true
                    player.isLooping = false
                    reportState(OfficialVideoPlaybackState.READY)
                    if (shouldPlayWhenReady) {
                        player.start()
                        reportState(OfficialVideoPlaybackState.PLAYING)
                    }
                }
                setOnVideoSizeChangedListener { _, width, height ->
                    updateVideoAspect(width, height)
                }
                setOnInfoListener { _, what, _ ->
                    when (what) {
                        MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                            reportState(OfficialVideoPlaybackState.BUFFERING)
                            true
                        }
                        MediaPlayer.MEDIA_INFO_BUFFERING_END -> {
                            reportState(if (mediaPlayer?.isPlaying == true) OfficialVideoPlaybackState.PLAYING else OfficialVideoPlaybackState.READY)
                            true
                        }
                        else -> false
                    }
                }
                setOnErrorListener { _, _, _ ->
                    reportState(OfficialVideoPlaybackState.ERROR)
                    true
                }
                prepareAsync()
            }
            if (textureView.isAvailable) {
                attachSurface(textureView.surfaceTexture)
            }
        } catch (_: Exception) {
            releasePlayer()
            reportState(OfficialVideoPlaybackState.ERROR)
        }
    }

    private fun attachSurface(surfaceTexture: SurfaceTexture?) {
        if (surfaceTexture == null) return
        detachSurface()
        val surface = Surface(surfaceTexture)
        videoSurface = surface
        mediaPlayer?.setSurface(surface)
        if (isPrepared && shouldPlayWhenReady && mediaPlayer?.isPlaying != true) {
            mediaPlayer?.start()
            reportState(OfficialVideoPlaybackState.PLAYING)
        }
    }

    private fun detachSurface() {
        runCatching {
            mediaPlayer?.setSurface(null)
        }
        videoSurface?.release()
        videoSurface = null
    }

    private fun updateVideoAspect(videoWidth: Int, videoHeight: Int) {
        videoWidthPx = videoWidth
        videoHeightPx = videoHeight
        if (videoWidth <= 0 || videoHeight <= 0 || width <= 0 || height <= 0) return
        val viewRatio = width.toFloat() / height.toFloat()
        val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
        val layoutParams = textureView.layoutParams as LayoutParams
        if (videoRatio > viewRatio) {
            layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
            layoutParams.height = (width / videoRatio).toInt()
        } else {
            layoutParams.width = (height * videoRatio).toInt()
            layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT
        }
        layoutParams.gravity = android.view.Gravity.CENTER
        textureView.layoutParams = layoutParams
    }

    private fun releasePlayer(cancelPrepare: Boolean = true) {
        if (cancelPrepare) {
            prepareJob?.cancel()
            prepareJob = null
        }
        mediaPlayer?.let { player ->
            try {
                player.reset()
                player.release()
            } catch (_: Exception) {
                // Ignore release errors from interrupted remote playback.
            }
        }
        mediaPlayer = null
        detachSurface()
        isPrepared = false
        shouldPlayWhenReady = false
        reportState(OfficialVideoPlaybackState.IDLE)
    }

    private fun reportState(state: OfficialVideoPlaybackState) {
        post {
            stateListener?.invoke(state)
        }
    }
}

private fun View.detachFromParent() {
    (parent as? ViewGroup)?.removeView(this)
}

@Composable
private fun OfficialContentCard(item: OfficialInfoItem) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = (-24).dp),
        shape = RoundedCornerShape(26.dp),
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier.padding(
                start = 24.dp,
                end = 24.dp,
                top = 28.dp,
                bottom = 26.dp
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = item.title,
                        color = OfficialDetailInk,
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        fontFamily = PanmenFontFamily
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = OfficialDetailMuted,
                            modifier = Modifier.size(14.dp)
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = item.publishDate,
                            color = OfficialDetailMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

            }

            Spacer(modifier = Modifier.height(4.dp))

            OfficialDivider()

            Spacer(modifier = Modifier.height(8.dp))

            detailParagraphs(item).forEachIndexed { index, paragraph ->
                if (index > 0) {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Text(
                    text = paragraph,
                    color = OfficialDetailInk,
                    fontSize = 14.sp,
                    lineHeight = 24.sp,
                    textAlign = TextAlign.Justify
                )
            }

        }
    }
}

@Composable
private fun OfficialDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(OfficialDetailLine)
        )

        Text(
            text = "✽",
            color = PaperRed.copy(alpha = 0.8f),
            fontSize = 16.sp,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(OfficialDetailLine)
        )
    }
}

@Composable
private fun OfficialDetailFooter() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = (-4).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(OfficialDetailLine)
        )

        Surface(
            modifier = Modifier.padding(horizontal = 14.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color(0xFFEBC7B9))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "✤",
                    color = PaperRed,
                    fontSize = 17.sp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "指尖生花  传承美好",
                    color = Color(0xFFD7544B),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(OfficialDetailLine)
        )
    }
}

@Composable
private fun OfficialDetailDecorations() {
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            text = "✽",
            color = PaperRed.copy(alpha = 0.10f),
            fontSize = 86.sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 18.dp, y = 78.dp)
        )

        Text(
            text = "✽",
            color = PaperRed.copy(alpha = 0.07f),
            fontSize = 108.sp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = (-66).dp)
        )
    }
}

private fun detailParagraphs(item: OfficialInfoItem): List<String> {
    val paragraphs = buildList {
        val summary = item.summary.trim()
        val content = item.content.trim()

        if (summary.isNotBlank()) {
            add(summary)
        }

        content
            .split(Regex("\\n\\s*\\n|\\r\\n\\s*\\r\\n"))
            .map { it.trim() }
            .filter { it.isNotBlank() && it != summary }
            .forEach(::add)
    }

    return paragraphs.ifEmpty {
        listOf("暂无详细内容")
    }
}

private fun OfficialInfoItem.categoryLabel(): String {
    return when (category) {
        "HOT" -> "热点信息"
        "INTERVIEW_VIDEO" -> "访谈视频"
        "ACTIVITY" -> "非遗活动"
        "ARTICLE" -> "精选文章"
        else -> "官方资讯"
    }
}

private fun shareOfficialInfo(
    context: Context,
    item: OfficialInfoItem
) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, item.title)
        putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.summary}")
    }

    runCatching {
        context.startActivity(
            Intent.createChooser(intent, "分享官方资讯")
        )
    }.onFailure {
        Toast.makeText(context, "无法分享官方资讯", Toast.LENGTH_SHORT).show()
    }
}

@Preview(
    name = "官方资讯详情页",
    showBackground = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun OfficialInfoDetailScreenPreview() {
    OfficialInfoDetailScreen(
        item = OfficialInfoItem(
            id = 1L,
            title = "指尖生花：让传统剪纸在数字时代重新绽放",
            summary = "剪纸艺术不仅是民间美学的表达，也承载着节庆、祝福与地域文化记忆。",
            content = """
                在数字媒体技术快速发展的今天，传统非遗文化正在通过移动应用、交互设计与智能推荐等方式获得新的传播路径。
                
                “指尖生花”希望通过图文学习、作品展示、互动创作和官方资讯等模块，让用户更轻松地了解剪纸文化，感受传统艺术的魅力。
                
                未来，平台还将持续完善内容生态，连接学习者、创作者与非遗文化资源，让传统剪纸真正走进年轻人的日常生活。
            """.trimIndent(),
            coverImageUrl = "",
            videoUrl = "/videos/demo.mp4",
            category = "HOT",
            publishDate = "2026-06-06"
        ),
        onBack = {}
    )
}
