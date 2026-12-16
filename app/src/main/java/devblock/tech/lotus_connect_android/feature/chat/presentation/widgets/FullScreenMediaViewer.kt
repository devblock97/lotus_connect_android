package devblock.tech.lotus_connect_android.feature.chat.presentation.widgets

import android.graphics.SurfaceTexture
import android.graphics.drawable.ColorDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import devblock.tech.lotus_connect_android.core.theme.AppColor
import devblock.tech.lotus_connect_android.core.utils.isVideoUrl
import devblock.tech.lotus_connect_android.core.utils.resolveMediaUrl
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

data class FullScreenMediaItem(
    val url: String,
    val thumbnailUrl: String? = null,
    val mimeType: String? = null,
) {
    val isVideo: Boolean
        get() = isVideoUrl(url, mimeType)
}

@Composable
fun FullScreenMediaViewer(
    mediaUrls: List<String>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit
) {
    val items = remember(mediaUrls) {
        mediaUrls.map { url -> FullScreenMediaItem(url = url) }
    }
    FullScreenMediaViewer(
        items = items,
        initialIndex = initialIndex,
        onDismiss = onDismiss
    )
}

@Composable
fun FullScreenMediaViewer(
    items: List<FullScreenMediaItem>,
    modifier: Modifier = Modifier,
    initialIndex: Int = 0,
    onDismiss: () -> Unit
) {
    if (items.isEmpty()) return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        SideEffect {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            dialogWindow?.apply {
                setDimAmount(0f)
                setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            }
        }

        BackHandler(onBack = onDismiss)

        val safeInitialIndex = initialIndex.coerceIn(0, items.size - 1)
        val pagerState = rememberPagerState(
            initialPage = safeInitialIndex,
            pageCount = { items.size }
        )

        val scope = rememberCoroutineScope()
        val density = LocalDensity.current

        var isOverlaysVisible by remember { mutableStateOf(true) }
        var isCurrentPageZoomed by remember { mutableStateOf(false) }

        val dragOffsetAnim = remember { Animatable(0f) }
        var isVerticalDragging by remember { mutableStateOf(false) }

        val entranceAlpha = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            entranceAlpha.animateTo(1f, tween(durationMillis = 200))
        }

        LaunchedEffect(pagerState.currentPage) {
            isCurrentPageZoomed = false
        }

        val dismissDistancePx = with(density) { 110.dp.toPx() }
        val fadeRangePx = with(density) { 320.dp.toPx() }
        val scaleRangePx = with(density) { 1400.dp.toPx() }
        val dismissVelocityPx = with(density) { 750.dp.toPx() }

        val currentDragY = dragOffsetAnim.value
        val dragFraction = (abs(currentDragY) / fadeRangePx).coerceIn(0f, 1f)
        val backdropOpacity = ((1f - dragFraction) * entranceAlpha.value).coerceIn(0f, 1f)
        val dragScale = (1f - (abs(currentDragY) / scaleRangePx)).coerceIn(0.8f, 1f)

        val currentZoomedState by rememberUpdatedState(isCurrentPageZoomed)
        val currentOnDismiss by rememberUpdatedState(onDismiss)

        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { alpha = entranceAlpha.value }
        ) {
            // Dynamic black backdrop fading as user drags vertically to dismiss
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppColor.MediaBackdrop.copy(alpha = backdropOpacity))
            )

            // Media Horizontal Pager with vertical drag-to-dismiss
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (currentZoomedState) return@awaitEachGesture

                            val velocityTracker = VelocityTracker()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)

                            var totalDx = 0f
                            var totalDy = 0f
                            var draggingVertically = false
                            var cancelled = false

                            while (!cancelled) {
                                val event = awaitPointerEvent()
                                if (event.changes.size > 1 || currentZoomedState) {
                                    cancelled = true
                                    break
                                }
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    break
                                }

                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y
                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                if (!draggingVertically) {
                                    if (abs(totalDx) > touchSlop && abs(totalDx) >= abs(totalDy)) {
                                        // Horizontal swipe for pager
                                        cancelled = true
                                        break
                                    }
                                    if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 1.15f) {
                                        draggingVertically = true
                                        isVerticalDragging = true
                                    }
                                }

                                if (draggingVertically) {
                                    change.consume()
                                    val nextY = dragOffsetAnim.value + delta.y
                                    scope.launch {
                                        dragOffsetAnim.snapTo(nextY)
                                    }
                                }
                            }

                            if (draggingVertically) {
                                isVerticalDragging = false
                                val velocityY = velocityTracker.calculateVelocity().y
                                val finalOffset = dragOffsetAnim.value
                                if (abs(finalOffset) > dismissDistancePx || abs(velocityY) > dismissVelocityPx) {
                                    currentOnDismiss()
                                } else {
                                    scope.launch {
                                        dragOffsetAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(
                                                durationMillis = 250,
                                                easing = FastOutSlowInEasing
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    .graphicsLayer {
                        translationY = currentDragY
                        scaleX = dragScale
                        scaleY = dragScale
                    }
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isCurrentPageZoomed && !isVerticalDragging && abs(currentDragY) < 1f,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val media = items[page]
                    val isActivePage = pagerState.currentPage == page

                    if (media.isVideo) {
                        VideoMediaPage(
                            media = media,
                            isActivePage = isActivePage,
                            showControls = isOverlaysVisible && abs(currentDragY) < 1f && !isVerticalDragging,
                            onToggleOverlays = { isOverlaysVisible = !isOverlaysVisible }
                        )
                    } else {
                        ZoomableImagePage(
                            media = media,
                            isActivePage = isActivePage,
                            onZoomChanged = { zoomed ->
                                if (isActivePage) {
                                    isCurrentPageZoomed = zoomed
                                }
                            },
                            onToggleOverlays = { isOverlaysVisible = !isOverlaysVisible }
                        )
                    }
                }
            }

            // Top Header Scrim & Controls (synced with Flutter FullScreenMediaViewer._buildTopBar)
            val showTopBar = isOverlaysVisible && abs(currentDragY) < 1f && !isVerticalDragging
            AnimatedVisibility(
                visible = showTopBar,
                enter = fadeIn(animationSpec = tween(200)),
                exit = fadeOut(animationSpec = tween(200)),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    AppColor.MediaScrim87,
                                    AppColor.MediaScrim45,
                                    Color.Transparent
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = AppColor.OnMedia,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    if (items.size > 1) {
                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "${pagerState.currentPage + 1} / ${items.size}",
                            color = AppColor.OnMedia,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ZoomableImagePage(
    media: FullScreenMediaItem,
    isActivePage: Boolean,
    onZoomChanged: (Boolean) -> Unit,
    onToggleOverlays: () -> Unit
) {
    val resolvedUrl = remember(media.url) { resolveMediaUrl(media.url) ?: media.url }
    val resolvedThumbnailUrl = remember(media.thumbnailUrl) {
        resolveMediaUrl(media.thumbnailUrl)
    }

    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    val offsetXAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val scale = scaleAnim.value
    val isZoomed = scale > 1.05f

    LaunchedEffect(isZoomed, isActivePage) {
        if (isActivePage) {
            onZoomChanged(isZoomed)
        }
    }

    // Reset zoom cleanly when swiping away from this page
    LaunchedEffect(isActivePage) {
        if (!isActivePage && scaleAnim.value != 1f) {
            scaleAnim.snapTo(1f)
            offsetXAnim.snapTo(0f)
            offsetYAnim.snapTo(0f)
        }
    }

    fun clampOffset(targetScale: Float, rawX: Float, rawY: Float): Offset {
        if (targetScale <= 1.01f || containerSize.width == 0 || containerSize.height == 0) {
            return Offset.Zero
        }
        val maxX = (containerSize.width * (targetScale - 1f)) / 2f
        val maxY = (containerSize.height * (targetScale - 1f)) / 2f
        return Offset(
            x = rawX.coerceIn(-maxX, maxX),
            y = rawY.coerceIn(-maxY, maxY)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        scope.launch {
                            if (scaleAnim.value > 1.05f) {
                                launch {
                                    scaleAnim.animateTo(
                                        1f,
                                        tween(220, easing = FastOutSlowInEasing)
                                    )
                                }
                                launch {
                                    offsetXAnim.animateTo(
                                        0f,
                                        tween(220, easing = FastOutSlowInEasing)
                                    )
                                }
                                launch {
                                    offsetYAnim.animateTo(
                                        0f,
                                        tween(220, easing = FastOutSlowInEasing)
                                    )
                                }
                            } else {
                                val targetScale = 2.5f
                                val centerX = containerSize.width / 2f
                                val centerY = containerSize.height / 2f
                                val rawX = (centerX - tapOffset.x) * (targetScale - 1f)
                                val rawY = (centerY - tapOffset.y) * (targetScale - 1f)
                                val clamped = clampOffset(targetScale, rawX, rawY)

                                launch {
                                    scaleAnim.animateTo(
                                        targetScale,
                                        tween(220, easing = FastOutSlowInEasing)
                                    )
                                }
                                launch {
                                    offsetXAnim.animateTo(
                                        clamped.x,
                                        tween(220, easing = FastOutSlowInEasing)
                                    )
                                }
                                launch {
                                    offsetYAnim.animateTo(
                                        clamped.y,
                                        tween(220, easing = FastOutSlowInEasing)
                                    )
                                }
                            }
                        }
                    },
                    onTap = { onToggleOverlays() }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val zoomActive = scaleAnim.value > 1.05f
                        if (event.changes.size >= 2 || zoomActive) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()

                            if (zoomChange != 1f || (zoomActive && panChange != Offset.Zero)) {
                                val newScale = (scaleAnim.value * zoomChange).coerceIn(1f, 4f)
                                val clamped = clampOffset(
                                    newScale,
                                    offsetXAnim.value + panChange.x,
                                    offsetYAnim.value + panChange.y
                                )
                                scope.launch {
                                    scaleAnim.snapTo(newScale)
                                    offsetXAnim.snapTo(clamped.x)
                                    offsetYAnim.snapTo(clamped.y)
                                }
                                event.changes.forEach { change ->
                                    if (change.positionChange() != Offset.Zero || event.changes.size >= 2) {
                                        change.consume()
                                    }
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = resolvedUrl,
            contentDescription = "Full screen media",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    translationX = offsetXAnim.value
                    translationY = offsetYAnim.value
                }
        ) {
            when (painter.state) {
                is AsyncImagePainter.State.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!resolvedThumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = resolvedThumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator(
                                color = AppColor.OnMedia70,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
                is AsyncImagePainter.State.Error -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BrokenImage,
                            contentDescription = "Failed to load image",
                            tint = AppColor.OnMedia54,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Failed to load image",
                            color = AppColor.OnMedia54,
                            fontSize = 13.sp
                        )
                    }
                }
                else -> SubcomposeAsyncImageContent()
            }
        }
    }
}

@Composable
private fun VideoMediaPage(
    media: FullScreenMediaItem,
    isActivePage: Boolean,
    showControls: Boolean,
    onToggleOverlays: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val resolvedUrl = remember(media.url) { resolveMediaUrl(media.url) ?: media.url }
    val resolvedThumbnailUrl = remember(media.thumbnailUrl) {
        resolveMediaUrl(media.thumbnailUrl)
    }

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isUserScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }
    var surfaceGeneration by remember { mutableIntStateOf(0) }
    var activeSurface by remember { mutableStateOf<Surface?>(null) }

    val currentIsActivePage by rememberUpdatedState(isActivePage)

    DisposableEffect(resolvedUrl) {
        isPrepared = false
        isPlaying = false
        hasError = false
        currentPositionMs = 0L
        durationMs = 0L

        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            player.setDataSource(context, Uri.parse(resolvedUrl))
            activeSurface?.let { surface ->
                if (surface.isValid) {
                    player.setSurface(surface)
                }
            }
            player.setOnPreparedListener { mp ->
                val w = mp.videoWidth
                val h = mp.videoHeight
                if (w > 0 && h > 0) {
                    videoAspectRatio = w.toFloat() / h.toFloat()
                }
                durationMs = mp.duration.coerceAtLeast(0).toLong()
                val vol = if (isMuted) 0f else 1f
                mp.setVolume(vol, vol)
                isPrepared = true

                if (currentIsActivePage) {
                    mp.start()
                    isPlaying = true
                }
            }
            player.setOnVideoSizeChangedListener { _, w, h ->
                if (w > 0 && h > 0) {
                    videoAspectRatio = w.toFloat() / h.toFloat()
                }
            }
            player.setOnCompletionListener { mp ->
                isPlaying = false
                currentPositionMs = durationMs
                mp.seekTo(0)
            }
            player.setOnErrorListener { _, _, _ ->
                hasError = true
                isPlaying = false
                true
            }
            player.prepareAsync()
        } catch (_: Exception) {
            hasError = true
        }

        onDispose {
            try {
                player.setSurface(null)
                player.stop()
            } catch (_: Exception) {
            }
            try {
                player.release()
            } catch (_: Exception) {
            }
            mediaPlayer = null
        }
    }

    // Bind surface whenever TextureView surface or player updates
    LaunchedEffect(mediaPlayer, surfaceGeneration) {
        val player = mediaPlayer ?: return@LaunchedEffect
        val surface = activeSurface
        try {
            if (surface != null && surface.isValid) {
                player.setSurface(surface)
            }
        } catch (_: Exception) {
        }
    }

    // Play/pause based on pager active page
    LaunchedEffect(isActivePage, isPrepared) {
        val player = mediaPlayer ?: return@LaunchedEffect
        if (!isPrepared || hasError) return@LaunchedEffect
        try {
            if (isActivePage) {
                if (!player.isPlaying) {
                    player.start()
                    isPlaying = true
                }
            } else {
                if (player.isPlaying) {
                    player.pause()
                    isPlaying = false
                }
            }
        } catch (_: Exception) {
        }
    }

    // Pause when app goes to background
    DisposableEffect(lifecycleOwner, mediaPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                try {
                    if (mediaPlayer?.isPlaying == true) {
                        mediaPlayer?.pause()
                        isPlaying = false
                    }
                } catch (_: Exception) {
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Poll playback position smoothly while playing
    LaunchedEffect(isPrepared, isPlaying, isUserScrubbing) {
        while (isActive && isPrepared && isPlaying) {
            if (!isUserScrubbing) {
                try {
                    val pos = mediaPlayer?.currentPosition?.toLong() ?: 0L
                    currentPositionMs = pos.coerceAtLeast(0L)
                } catch (_: Exception) {
                }
            }
            delay(150L)
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (!isPrepared || hasError) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        try {
            if (player.isPlaying) {
                player.pause()
                isPlaying = false
            } else {
                if (durationMs > 0 && player.currentPosition >= durationMs - 100) {
                    player.seekTo(0)
                }
                player.start()
                isPlaying = true
            }
        } catch (_: Exception) {
        }
    }

    fun toggleMute() {
        val player = mediaPlayer ?: return
        if (!isPrepared || hasError) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val nextMuted = !isMuted
        isMuted = nextMuted
        try {
            val vol = if (nextMuted) 0f else 1f
            player.setVolume(vol, vol)
        } catch (_: Exception) {
        }
    }

    val videoAlpha by animateFloatAsState(
        targetValue = if (isPrepared && !hasError) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "videoFadeIn"
    )

    val centerPlayAlpha by animateFloatAsState(
        targetValue = if (isPrepared && !isPlaying && !hasError) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "centerPlayOverlay"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (isPrepared && !hasError) {
                    togglePlayPause()
                } else {
                    onToggleOverlays()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (hasError) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Unable to play video",
                    tint = AppColor.OnMedia54,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Unable to play video",
                    color = AppColor.OnMedia54,
                    fontSize = 13.sp
                )
            }
        } else {
            // Poster Thumbnail behind video while loading
            if (!resolvedThumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = resolvedThumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Video TextureView framed to exact video aspect ratio
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        isOpaque = false
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(
                                surfaceTexture: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) {
                                activeSurface?.release()
                                activeSurface = Surface(surfaceTexture)
                                surfaceGeneration++
                            }

                            override fun onSurfaceTextureSizeChanged(
                                surfaceTexture: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) = Unit

                            override fun onSurfaceTextureDestroyed(
                                surfaceTexture: SurfaceTexture
                            ): Boolean {
                                try {
                                    mediaPlayer?.setSurface(null)
                                } catch (_: Exception) {
                                }
                                activeSurface?.release()
                                activeSurface = null
                                return true
                            }

                            override fun onSurfaceTextureUpdated(
                                surfaceTexture: SurfaceTexture
                            ) = Unit
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(videoAspectRatio.coerceIn(0.3f, 3.5f))
                    .graphicsLayer { alpha = videoAlpha }
            )

            // Loading spinner while preparing
            if (!isPrepared) {
                CircularProgressIndicator(
                    color = AppColor.OnMedia70,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(36.dp)
                )
            }

            // Center translucent circular Play button overlay when paused
            if (isPrepared && centerPlayAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { alpha = centerPlayAlpha }
                        .clip(CircleShape)
                        .background(AppColor.MediaBackdrop.copy(alpha = 0.35f))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play",
                        tint = AppColor.OnMedia,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            // Bottom floating pill controls (synced with Flutter FullScreenMediaViewer._VideoMediaItem)
            AnimatedVisibility(
                visible = isPrepared && showControls,
                enter = fadeIn(animationSpec = tween(200)),
                exit = fadeOut(animationSpec = tween(200)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val displayedPosMs = if (isUserScrubbing) scrubPositionMs else currentPositionMs
                val safeMaxMs = durationMs.coerceAtLeast(1L)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(AppColor.MediaScrim54)
                        .border(1.dp, AppColor.OnMedia12, RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* Consume taps on control bar */ }
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { togglePlayPause() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = AppColor.OnMedia,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = formatVideoDuration(displayedPosMs),
                        color = AppColor.OnMedia70,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Slider(
                        value = displayedPosMs.coerceIn(0L, safeMaxMs).toFloat(),
                        onValueChange = { newValue ->
                            isUserScrubbing = true
                            scrubPositionMs = newValue.toLong()
                        },
                        onValueChangeFinished = {
                            val target = scrubPositionMs
                            currentPositionMs = target
                            try {
                                mediaPlayer?.seekTo(target.toInt())
                            } catch (_: Exception) {
                            }
                            isUserScrubbing = false
                        },
                        valueRange = 0f..safeMaxMs.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = AppColor.OnMedia,
                            activeTrackColor = AppColor.OnMedia,
                            inactiveTrackColor = AppColor.OnMedia24
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    )

                    Text(
                        text = formatVideoDuration(durationMs),
                        color = AppColor.OnMedia70,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = { toggleMute() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            tint = AppColor.OnMedia,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatVideoDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
    val minutes = (totalSeconds / 60) % 60
    val seconds = totalSeconds % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
