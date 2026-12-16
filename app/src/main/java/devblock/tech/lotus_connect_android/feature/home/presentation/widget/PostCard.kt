package devblock.tech.lotus_connect_android.feature.home.presentation.widget

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import devblock.tech.lotus_connect_android.core.theme.AppColor
import devblock.tech.lotus_connect_android.core.utils.resolveMediaUrl
import devblock.tech.lotus_connect_android.feature.chat.presentation.widgets.FullScreenMediaItem
import devblock.tech.lotus_connect_android.feature.chat.presentation.widgets.FullScreenMediaViewer
import devblock.tech.lotus_connect_android.feature.home.domain.entities.MediaEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import kotlinx.coroutines.launch

@Composable
fun PostCard(
    post: PostEntity,
    modifier: Modifier = Modifier,
    onMediaClick: ((initialIndex: Int) -> Unit)? = null
) {
    var isLiked by remember(post.id) { mutableStateOf(post.userHasLiked) }
    var likeCount by remember(post.id) { mutableIntStateOf(post.likeCount) }
    var isBookmarked by remember(post.id) { mutableStateOf(false) }
    var internalViewerInitialIndex by remember(post.id) { mutableStateOf<Int?>(null) }

    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // Double-tap heart burst animation (synced with Flutter PostCard)
    val heartScale = remember { Animatable(0f) }
    val heartAlpha = remember { Animatable(0f) }

    fun triggerDoubleTapLike() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!isLiked) {
            isLiked = true
            likeCount += 1
        }
        scope.launch {
            launch {
                heartScale.snapTo(0f)
                heartScale.animateTo(1.25f, tween(260, easing = FastOutSlowInEasing))
                heartScale.animateTo(1.0f, tween(140))
                heartScale.animateTo(0.95f, tween(300))
            }
            launch {
                heartAlpha.snapTo(0f)
                heartAlpha.animateTo(1f, tween(175))
                kotlinx.coroutines.delay(315)
                heartAlpha.animateTo(0f, tween(210))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black)
            .padding(bottom = 16.dp)
    ) {
        // Author Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Author Avatar (Photo or Initials Badge)
            val resolvedAvatarUrl = remember(post.author.avatarUrl) {
                resolveMediaUrl(post.author.avatarUrl)
            }
            if (!resolvedAvatarUrl.isNullOrBlank()) {
                ImageWithLoader(
                    imageUrl = resolvedAvatarUrl,
                    size = 38.dp
                )
            } else {
                val initials = post.author.username.take(2).uppercase()
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF536DFE)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.author.username,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White
                )
                if (post.author.fullName.isNotBlank() && post.author.fullName != post.author.username) {
                    Text(
                        text = post.author.fullName,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            IconButton(
                onClick = { /* More options */ },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More options",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Post Media Carousel
        val mediaItems = post.mediaItems
        val pagerState = rememberPagerState(pageCount = { mediaItems.size.coerceAtLeast(1) })

        if (mediaItems.isNotEmpty()) {
            val containerAspectRatio = remember(mediaItems) {
                mediaItems.first().aspectRatio
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(containerAspectRatio),
                contentAlignment = Alignment.Center
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val item = mediaItems[page]
                    PostMediaTile(
                        item = item,
                        pageIndex = page,
                        isCarousel = mediaItems.size > 1,
                        onTap = {
                            if (onMediaClick != null) {
                                onMediaClick(page)
                            } else {
                                internalViewerInitialIndex = page
                            }
                        },
                        onDoubleTap = { triggerDoubleTapLike() }
                    )
                }

                // Carousel page count pill badge (e.g. "1/3", synced with Flutter PostCard)
                if (mediaItems.size > 1) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1}/${mediaItems.size}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Bursting Heart Animation on Double-Tap
                if (heartAlpha.value > 0.01f) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(90.dp)
                            .graphicsLayer {
                                scaleX = heartScale.value
                                scaleY = heartScale.value
                                alpha = heartAlpha.value
                            }
                    )
                }
            }
        }

        // Action Buttons Row: Heart, Comment, Share, Carousel Dots, Bookmark
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Heart / Like
            IconButton(
                onClick = {
                    isLiked = !isLiked
                    likeCount += if (isLiked) 1 else -1
                },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) AppColor.LikeRed else Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Comment
            IconButton(
                onClick = { /* Open comments */ },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comment",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Share / Send
            IconButton(
                onClick = { /* Share post */ },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = "Share",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Carousel dots indicator
            if (mediaItems.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(mediaItems.size) { index ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 6.5.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) AppColor.BrandBlue
                                    else Color.White.copy(alpha = 0.35f)
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
            }

            // Bookmark
            IconButton(
                onClick = { isBookmarked = !isBookmarked },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Likes count
        Text(
            text = if (likeCount == 1) "1 like" else "$likeCount likes",
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Caption with bold username
        if (post.content.isNotBlank()) {
            val annotatedCaption = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                    append(post.author.username)
                    append(" ")
                }
                withStyle(SpanStyle(color = Color.White)) {
                    append(post.content)
                }
            }

            Text(
                text = annotatedCaption,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }

    // Standalone fallback viewer if parent did not supply onMediaClick
    internalViewerInitialIndex?.let { initialIndex ->
        val viewerItems = remember(post.mediaItems) {
            post.mediaItems.map { item ->
                FullScreenMediaItem(
                    url = item.url,
                    thumbnailUrl = item.thumbnailUrl,
                    mimeType = item.mimeType
                )
            }
        }
        FullScreenMediaViewer(
            items = viewerItems,
            initialIndex = initialIndex,
            onDismiss = { internalViewerInitialIndex = null }
        )
    }
}

@Composable
private fun PostMediaTile(
    item: MediaEntity,
    pageIndex: Int,
    isCarousel: Boolean,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit
) {
    val resolvedUrl = remember(item.url) { resolveMediaUrl(item.url) ?: item.url }
    val resolvedThumbUrl = remember(item.thumbnailUrl) { resolveMediaUrl(item.thumbnailUrl) }
    val isVideo = item.isVideo

    val previewImageUrl = remember(isVideo, resolvedUrl, resolvedThumbUrl) {
        if (isVideo) {
            resolvedThumbUrl
        } else {
            resolvedUrl
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColor.MediaPlaceholderDark)
            .pointerInput(pageIndex, item.url) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { onDoubleTap() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (!previewImageUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = previewImageUrl,
                contentDescription = item.fileName ?: "Post media ${pageIndex + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            ) {
                when (painter.state) {
                    is AsyncImagePainter.State.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(AppColor.MediaPlaceholderDark),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = AppColor.OnMedia70,
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                    is AsyncImagePainter.State.Error -> {
                        PostMediaFallback(isVideo = isVideo)
                    }
                    else -> SubcomposeAsyncImageContent()
                }
            }
        } else {
            PostMediaFallback(isVideo = isVideo)
        }

        if (isVideo) {
            // Center play icon overlay (synced with Flutter FeedVideoPlayer)
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            // Video camera badge (top-start when carousel badge uses top-end, otherwise top-end)
            Box(
                modifier = Modifier
                    .align(if (isCarousel) Alignment.TopStart else Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Video",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Optional duration badge at bottom-end
            if (item.duration != null && item.duration > 0) {
                val mins = item.duration / 60
                val secs = item.duration % 60
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "%d:%02d".format(mins, secs),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PostMediaFallback(isVideo: Boolean) {
    val gradientColors = if (isVideo) {
        listOf(AppColor.VideoFallbackStart, AppColor.VideoFallbackEnd)
    } else {
        listOf(AppColor.PostFallbackGreenStart, AppColor.PostFallbackGreenEnd)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors = gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Default.Image,
                contentDescription = if (isVideo) "Video" else "Photo",
                tint = AppColor.OnMedia70,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isVideo) "Video" else "Photo",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun ImageWithLoader(
    imageUrl: String,
    size: Dp,
) {
    SubcomposeAsyncImage(
        model = imageUrl,
        contentDescription = null,
        modifier = Modifier
            .clip(CircleShape)
            .size(size),
        contentScale = ContentScale.Crop,
    ) {
        val state = painter.state
        when (state) {
            is AsyncImagePainter.State.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                }
            }
            is AsyncImagePainter.State.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.BrokenImage,
                        contentDescription = "Failed to load image",
                        tint = Color.Gray
                    )
                }
            }
            else -> SubcomposeAsyncImageContent()
        }
    }
}
