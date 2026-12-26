package devblock.tech.lotus_connect_android.feature.notifications.presentation.widgets

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.ModeComment
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import devblock.tech.lotus_connect_android.core.utils.resolveMediaUrl
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationEntity
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationKind
import devblock.tech.lotus_connect_android.feature.notifications.presentation.model.NotificationUtils
import devblock.tech.lotus_connect_android.ui.theme.LotusTheme
import kotlin.math.abs

private val NotificationAvatarPalette = listOf(
    Color(0xFF1877F2),
    Color(0xFFE41E3F),
    Color(0xFF00A400),
    Color(0xFF8B5CF6),
    Color(0xFFF59E0B),
    Color(0xFF0EA5E9),
    Color(0xFFEC4899),
    Color(0xFF14B8A6)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotificationTile(
    notification: NotificationEntity,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onToggleRead: () -> Unit,
    onRemove: () -> Unit,
    onAcceptRequest: (() -> Unit)? = null,
    onDeclineRequest: (() -> Unit)? = null,
    onViewCalls: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LotusTheme.mode.isDark
    val extraColors = LotusTheme.extraColors
    val accentColor = if (isDark) MaterialTheme.colorScheme.primary else Color(0xFF1877F2)
    val baseBackground = MaterialTheme.colorScheme.background

    val rowOverlayColor = when {
        notification.isRead -> Color.Transparent
        isDark -> MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
        else -> Color(0xFFE7F3FF).copy(alpha = 0.72f)
    }
    val rowBgColor = if (notification.isRead) {
        baseBackground
    } else {
        rowOverlayColor.compositeOver(baseBackground)
    }

    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                onToggleRead()
                dismissState.reset()
            }
            SwipeToDismissBoxValue.EndToStart -> {
                onRemove()
            }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    val timeLabel = remember(notification.createdAt) {
        NotificationUtils.formatRelativeTime(notification.createdAt)
    }
    val categoryLabel = remember(notification.kind) {
        NotificationUtils.categoryLabel(notification.kind)
    }
    val hasInlineActions = (notification.kind == NotificationKind.FRIEND_REQUEST &&
        (onAcceptRequest != null || onDeclineRequest != null)) ||
        (notification.kind == NotificationKind.MISSED_CALL && onViewCalls != null)

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        modifier = modifier.padding(bottom = 2.dp),
        backgroundContent = {
            when (dismissState.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(accentColor.copy(alpha = 0.9f))
                            .padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Icon(
                            imageVector = if (notification.isRead) {
                                Icons.Filled.MarkChatUnread
                            } else {
                                Icons.Filled.DoneAll
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (notification.isRead) "Unread" else "Read",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                SwipeToDismissBoxValue.EndToStart -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFE41E3F))
                            .padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Remove",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remove notification",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                SwipeToDismissBoxValue.Settled -> {
                    Box(modifier = Modifier.fillMaxSize())
                }
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBgColor)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onMoreClick
                )
                .padding(start = 16.dp, top = 12.dp, end = 6.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            NotificationAvatarWithBadge(
                notification = notification,
                cutoutColor = rowBgColor
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 1.dp)
            ) {
                RichNotificationMessage(notification = notification)

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeLabel,
                        fontSize = 12.5.sp,
                        fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.SemiBold,
                        color = if (notification.isRead) extraColors.textSecondary else accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (categoryLabel != null) {
                        Text(
                            text = " • $categoryLabel",
                            fontSize = 12.sp,
                            color = extraColors.textSecondary.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }
                }

                if (hasInlineActions) {
                    Spacer(modifier = Modifier.height(10.dp))
                    InlineNotificationActions(
                        notification = notification,
                        accentColor = accentColor,
                        onAcceptRequest = onAcceptRequest,
                        onDeclineRequest = onDeclineRequest,
                        onViewCalls = onViewCalls
                    )
                }
            }

            // Optional preview thumbnail (for post/story alerts)
            val resolvedPreview = remember(notification.previewImageUrl) {
                resolveMediaUrl(notification.previewImageUrl)
            }
            if (!resolvedPreview.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                AsyncImage(
                    model = resolvedPreview,
                    contentDescription = "Preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
            }

            // Trailing unread dot + overflow menu button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 2.dp, top = 2.dp)
            ) {
                if (!notification.isRead) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = "More options",
                        tint = extraColors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RichNotificationMessage(notification: NotificationEntity) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val bodyColor = if (notification.isRead) onSurface.copy(alpha = 0.85f) else onSurface
    val bodyWeight = if (notification.isRead) FontWeight.Normal else FontWeight.Medium

    val title = notification.title.trim()
    val body = notification.body.trim()
    val actor = notification.actorName

    val annotated = buildAnnotatedString {
        when {
            !actor.isNullOrBlank() &&
                body.isNotEmpty() &&
                !body.startsWith(actor, ignoreCase = true) -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = onSurface)) {
                    append("$actor ")
                }
                if (title.isNotEmpty() && !title.equals(actor, ignoreCase = true)) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = onSurface)) {
                        append("$title: ")
                    }
                }
                withStyle(SpanStyle(fontWeight = bodyWeight, color = bodyColor)) {
                    append(body)
                }
            }

            title.isNotEmpty() && body.isNotEmpty() -> {
                if (body.startsWith(title, ignoreCase = true)) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = onSurface)) {
                        append(title)
                    }
                    withStyle(SpanStyle(fontWeight = bodyWeight, color = bodyColor)) {
                        append(body.substring(title.length))
                    }
                } else {
                    val separator = if (title.endsWith('.') || title.endsWith('!') || title.endsWith('?')) {
                        " "
                    } else {
                        " — "
                    }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = onSurface)) {
                        append(title)
                    }
                    withStyle(SpanStyle(fontWeight = bodyWeight, color = bodyColor)) {
                        append("$separator$body")
                    }
                }
            }

            else -> {
                val single = title.ifEmpty { body }
                withStyle(
                    SpanStyle(
                        fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.Bold,
                        color = onSurface
                    )
                ) {
                    append(single)
                }
            }
        }
    }

    Text(
        text = annotated,
        fontSize = 14.5.sp,
        lineHeight = 19.sp,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun InlineNotificationActions(
    notification: NotificationEntity,
    accentColor: Color,
    onAcceptRequest: (() -> Unit)?,
    onDeclineRequest: (() -> Unit)?,
    onViewCalls: (() -> Unit)?
) {
    val isDark = LotusTheme.mode.isDark
    val confirmFg = if (isDark) MaterialTheme.colorScheme.onPrimary else Color.White
    val secondaryBg = MaterialTheme.colorScheme.surfaceContainerHighest

    when (notification.kind) {
        NotificationKind.FRIEND_REQUEST -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onAcceptRequest != null) {
                    Button(
                        onClick = onAcceptRequest,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = confirmFg
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                    ) {
                        Text("Confirm", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (onDeclineRequest != null) {
                    TextButton(
                        onClick = onDeclineRequest,
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = secondaryBg,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                    ) {
                        Text("Delete", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        NotificationKind.MISSED_CALL -> {
            if (onViewCalls != null) {
                TextButton(
                    onClick = onViewCalls,
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = secondaryBg,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PhoneCallback,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View in Calls", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun NotificationAvatarWithBadge(
    notification: NotificationEntity,
    cutoutColor: Color
) {
    val seedText = (notification.actorName ?: notification.title).trim()
    val initials = remember(seedText) { NotificationUtils.extractInitials(seedText) }
    val avatarColor = remember(seedText) {
        if (seedText.isEmpty()) NotificationAvatarPalette.first()
        else NotificationAvatarPalette[abs(seedText.hashCode()) % NotificationAvatarPalette.size]
    }
    val badgeSpec = remember(notification.kind) { badgeSpecFor(notification.kind) }
    val resolvedAvatar = remember(notification.actorAvatarUrl) {
        resolveMediaUrl(notification.actorAvatarUrl)
    }

    Box(modifier = Modifier.size(58.dp)) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            avatarColor.copy(alpha = 0.22f),
                            avatarColor.copy(alpha = 0.1f)
                        )
                    )
                )
                .border(1.dp, avatarColor.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (!resolvedAvatar.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = resolvedAvatar,
                    contentDescription = seedText,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                ) {
                    when (painter.state) {
                        is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
                        else -> InitialsAvatarFallback(
                            initials = initials,
                            color = avatarColor,
                            fallbackIcon = badgeSpec.icon
                        )
                    }
                }
            } else {
                InitialsAvatarFallback(
                    initials = initials,
                    color = avatarColor,
                    fallbackIcon = badgeSpec.icon
                )
            }
        }

        // Overlapping 24x24 semantic gradient badge
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 1.dp, y = 1.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(cutoutColor)
                .padding(2.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(badgeSpec.colors)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = badgeSpec.icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun InitialsAvatarFallback(
    initials: String,
    color: Color,
    fallbackIcon: ImageVector
) {
    if (initials.isEmpty()) {
        Icon(
            imageVector = fallbackIcon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
    } else {
        Text(
            text = initials,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 19.sp,
            letterSpacing = (-0.5).sp
        )
    }
}

private data class BadgeSpec(
    val icon: ImageVector,
    val colors: List<Color>
)

private fun badgeSpecFor(kind: NotificationKind): BadgeSpec = when (kind) {
    NotificationKind.LIKE -> BadgeSpec(
        icon = Icons.Filled.ThumbUp,
        colors = listOf(Color(0xFF3B82F6), Color(0xFF1877F2))
    )
    NotificationKind.LOVE -> BadgeSpec(
        icon = Icons.Filled.Favorite,
        colors = listOf(Color(0xFFFF4B72), Color(0xFFE41E3F))
    )
    NotificationKind.COMMENT -> BadgeSpec(
        icon = Icons.Filled.ModeComment,
        colors = listOf(Color(0xFF34D399), Color(0xFF10B981))
    )
    NotificationKind.MENTION -> BadgeSpec(
        icon = Icons.Filled.AlternateEmail,
        colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
    )
    NotificationKind.FRIEND_REQUEST, NotificationKind.FRIEND_ACCEPT -> BadgeSpec(
        icon = Icons.Filled.Person,
        colors = listOf(Color(0xFF3B82F6), Color(0xFF1877F2))
    )
    NotificationKind.MISSED_CALL -> BadgeSpec(
        icon = Icons.AutoMirrored.Filled.CallMissed,
        colors = listOf(Color(0xFFF87171), Color(0xFFDC2626))
    )
    NotificationKind.CALL -> BadgeSpec(
        icon = Icons.Filled.PhoneInTalk,
        colors = listOf(Color(0xFFA78BFA), Color(0xFF7C3AED))
    )
    NotificationKind.CHAT -> BadgeSpec(
        icon = Icons.AutoMirrored.Filled.Chat,
        colors = listOf(Color(0xFF00B2FF), Color(0xFF006AFF))
    )
    NotificationKind.LIVESTREAM -> BadgeSpec(
        icon = Icons.Filled.Sensors,
        colors = listOf(Color(0xFFFF416C), Color(0xFFE41E3F))
    )
    NotificationKind.STORY -> BadgeSpec(
        icon = Icons.Filled.AutoAwesome,
        colors = listOf(Color(0xFFFBBF24), Color(0xFFD97706))
    )
    NotificationKind.POST -> BadgeSpec(
        icon = Icons.AutoMirrored.Filled.Article,
        colors = listOf(Color(0xFF60A5FA), Color(0xFF2563EB))
    )
    NotificationKind.SYSTEM -> BadgeSpec(
        icon = Icons.Filled.Notifications,
        colors = listOf(Color(0xFF8E93A2), Color(0xFF5A5E6B))
    )
}
