package devblock.tech.lotus_connect_android.feature.home.presentation.widget

import android.content.ClipData
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import devblock.tech.lotus_connect_android.core.utils.resolveMediaUrl
import devblock.tech.lotus_connect_android.feature.home.domain.entities.Author
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentSortOrder
import devblock.tech.lotus_connect_android.feature.home.presentation.model.CommentUtils
import devblock.tech.lotus_connect_android.feature.home.presentation.model.PostReactionType
import devblock.tech.lotus_connect_android.ui.theme.LotusTheme
import kotlinx.coroutines.launch

private val QuickCommentEmojis = listOf("❤️", "🙌", "🔥", "👏", "😂", "😍", "😮", "🎉")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCommentsBottomSheet(
    postAuthorId: String,
    commentCount: Int,
    comments: List<CommentEntity>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    isRefreshing: Boolean,
    isSubmitting: Boolean,
    errorMessage: String?,
    sortOrder: CommentSortOrder,
    replyingTo: CommentEntity?,
    currentUser: Author?,
    onSortChanged: (CommentSortOrder) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onReplyClick: (CommentEntity) -> Unit,
    onCancelReply: () -> Unit,
    onSubmitComment: (String) -> Unit,
    onToggleReplies: (CommentEntity) -> Unit,
    onToggleLike: (CommentEntity) -> Unit,
    onSelectReaction: (CommentEntity, String) -> Unit,
    onPinToggle: (CommentEntity) -> Unit,
    onEditComment: (String, String) -> Unit,
    onDeleteComment: (CommentEntity) -> Unit,
    onDismissError: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extraColors = LotusTheme.extraColors
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }

    var showSortMenu by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<CommentEntity?>(null) }
    var editTarget by remember { mutableStateOf<CommentEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<CommentEntity?>(null) }

    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 2
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    val currentUserId = currentUser?.id.orEmpty()
    val isPostAuthor = currentUserId.isNotBlank() && currentUserId == postAuthorId

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = extraColors.surfaceSheet,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 660.dp)
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Header: Title, Count Badge, Sort Dropdown, Refresh, Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Comments",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$commentCount",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Sort Order Dropdown
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSortMenu = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sortOrder.label,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = extraColors.textSecondary
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Sort comments",
                            tint = extraColors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        CommentSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = order.label,
                                        fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                        color = if (order == sortOrder) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
                                onClick = {
                                    showSortMenu = false
                                    onSortChanged(order)
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing && !isLoading,
                    modifier = Modifier.size(34.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh comments",
                            tint = extraColors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(color = extraColors.dividerSubtle, thickness = 0.5.dp)

            // Inline Error Banner
            if (!errorMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 12.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismissError,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss error",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Content Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    isLoading && comments.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                    }

                    comments.isEmpty() -> {
                        CommentEmptyStateView(
                            onStartComment = { focusRequester.requestFocus() }
                        )
                    }

                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = comments,
                                key = { it.id }
                            ) { comment ->
                                CommentThreadItem(
                                    comment = comment,
                                    onReply = {
                                        onReplyClick(it)
                                        focusRequester.requestFocus()
                                    },
                                    onToggleReplies = onToggleReplies,
                                    onToggleLike = onToggleLike,
                                    onSelectReaction = onSelectReaction,
                                    onOpenActions = { actionTarget = it }
                                )
                            }

                            if (isLoadingMore) {
                                item(key = "comments_loading_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = extraColors.dividerSubtle, thickness = 0.5.dp)

            // Anchored Bottom Input Bar
            CommentInputBar(
                currentUser = currentUser,
                replyingTo = replyingTo,
                isSubmitting = isSubmitting,
                focusRequester = focusRequester,
                onCancelReply = onCancelReply,
                onSubmit = onSubmitComment
            )
        }
    }

    // Comment Action Menu Dialog
    actionTarget?.let { target ->
        val isCommentAuthor = currentUserId.isNotBlank() && target.author.id == currentUserId
        CommentActionsDialog(
            comment = target,
            canPin = isPostAuthor && target.isRoot,
            canEdit = isCommentAuthor,
            canDelete = isCommentAuthor || isPostAuthor,
            onDismiss = { actionTarget = null },
            onPinToggle = {
                actionTarget = null
                onPinToggle(target)
            },
            onEdit = {
                actionTarget = null
                editTarget = target
            },
            onReply = {
                actionTarget = null
                onReplyClick(target)
                focusRequester.requestFocus()
            },
            onDelete = {
                actionTarget = null
                deleteTarget = target
            }
        )
    }

    // Edit Comment Dialog
    editTarget?.let { target ->
        EditCommentDialog(
            initialContent = target.content,
            allowEmpty = target.hasMedia,
            onDismiss = { editTarget = null },
            onSave = { updatedText ->
                editTarget = null
                onEditComment(target.id, updatedText)
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete comment?") },
            text = { Text("Are you sure you want to delete this comment? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        onDeleteComment(target)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CommentThreadItem(
    comment: CommentEntity,
    onReply: (CommentEntity) -> Unit,
    onToggleReplies: (CommentEntity) -> Unit,
    onToggleLike: (CommentEntity) -> Unit,
    onSelectReaction: (CommentEntity, String) -> Unit,
    onOpenActions: (CommentEntity) -> Unit
) {
    val extraColors = LotusTheme.extraColors

    Column(modifier = Modifier.fillMaxWidth()) {
        CommentRow(
            comment = comment,
            avatarSize = 34.dp,
            onReply = { onReply(comment) },
            onToggleLike = { onToggleLike(comment) },
            onSelectReaction = { onSelectReaction(comment, it) },
            onLongPress = { onOpenActions(comment) }
        )

        // Nested replies section
        if (comment.hasReplies) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 44.dp, top = 6.dp)
            ) {
                if (comment.isRepliesExpanded && comment.replies.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        comment.replies.forEach { reply ->
                            CommentRow(
                                comment = reply,
                                avatarSize = 28.dp,
                                onReply = { onReply(reply) },
                                onToggleLike = { onToggleLike(reply) },
                                onSelectReaction = { onSelectReaction(reply, it) },
                                onLongPress = { onOpenActions(reply) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Expand / Collapse Replies toggle
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = !comment.isLoadingReplies) {
                            onToggleReplies(comment)
                        }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(1.dp)
                            .background(extraColors.dividerSubtle)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (comment.isLoadingReplies) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.5.dp,
                            color = extraColors.textSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Loading replies...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = extraColors.textSecondary
                        )
                    } else {
                        val totalReplies = maxOf(comment.replyCount, comment.replies.size)
                        val label = if (comment.isRepliesExpanded) {
                            "Hide replies"
                        } else if (totalReplies == 1) {
                            "View 1 reply"
                        } else {
                            "View $totalReplies replies"
                        }
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = extraColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommentRow(
    comment: CommentEntity,
    avatarSize: Dp,
    onReply: () -> Unit,
    onToggleLike: () -> Unit,
    onSelectReaction: (String) -> Unit,
    onLongPress: () -> Unit
) {
    val extraColors = LotusTheme.extraColors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var showReactionPicker by remember { mutableStateOf(false) }

    val timeAgo = remember(comment.createdAt) {
        CommentUtils.formatTimeAgo(comment.createdAt)
    }
    val edited = remember(comment.createdAt, comment.updatedAt) {
        CommentUtils.isEdited(comment.createdAt, comment.updatedAt)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (comment.isOptimistic) 0.65f else 1f)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            )
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        CommentAuthorAvatar(
            author = comment.author,
            size = avatarSize
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            // Author name, pinned badge, relative time, edited label
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = comment.author.username,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = timeAgo,
                    fontSize = 11.5.sp,
                    color = extraColors.textSecondary
                )

                if (edited) {
                    Text(
                        text = "(edited)",
                        fontSize = 11.sp,
                        color = extraColors.textSecondary
                    )
                }

                if (comment.isPinned) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "Pinned",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (comment.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = comment.content,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Optional attached media image
            val resolvedMediaUrl = remember(comment.mediaUrl) {
                resolveMediaUrl(comment.mediaUrl)
            }
            if (!resolvedMediaUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                AsyncImage(
                    model = resolvedMediaUrl,
                    contentDescription = "Comment attachment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 160.dp, height = 120.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Footer actions: Reply & More
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (comment.isOptimistic) "Posting..." else "Reply",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = extraColors.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(enabled = !comment.isOptimistic, onClick = onReply)
                        .padding(vertical = 2.dp)
                )

                if (!comment.isOptimistic) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "Comment options",
                        tint = extraColors.textSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onLongPress)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Right-side reaction button & count
        Box(contentAlignment = Alignment.Center) {
            val reactionType = PostReactionType.fromRaw(comment.userReaction)
            val showHeartVector = !comment.userHasLiked ||
                reactionType == PostReactionType.LOVE ||
                comment.userReaction.isNullOrBlank()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        enabled = !comment.isOptimistic,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleLike,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showReactionPicker = true
                        }
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                if (showHeartVector) {
                    Icon(
                        imageVector = if (comment.userHasLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like comment",
                        tint = if (comment.userHasLiked) extraColors.likeRed else extraColors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = PostReactionType.displayEmoji(comment.userReaction),
                        fontSize = 14.sp
                    )
                }
                if (comment.likeCount > 0) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "${comment.likeCount}",
                        fontSize = 11.sp,
                        color = extraColors.textSecondary
                    )
                }
            }

            if (showReactionPicker) {
                val yOffsetPx = with(density) { 54.dp.roundToPx() }
                Popup(
                    alignment = Alignment.TopEnd,
                    offset = IntOffset(0, -yOffsetPx),
                    onDismissRequest = { showReactionPicker = false },
                    properties = PopupProperties(focusable = true)
                ) {
                    PostReactionPickerBubble(
                        activeReaction = if (comment.userHasLiked) comment.userReaction else null,
                        onReactionSelected = { reactionKey ->
                            showReactionPicker = false
                            onSelectReaction(reactionKey)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentAuthorAvatar(
    author: Author?,
    size: Dp
) {
    val resolvedAvatar = remember(author?.avatarUrl) {
        resolveMediaUrl(author?.avatarUrl)
    }
    if (!resolvedAvatar.isNullOrBlank()) {
        ImageWithLoader(
            imageUrl = resolvedAvatar,
            size = size,
            errorFallback = {
                CommentInitialsAvatar(username = author?.username.orEmpty(), size = size)
            }
        )
    } else {
        CommentInitialsAvatar(username = author?.username.orEmpty(), size = size)
    }
}

@Composable
private fun CommentInitialsAvatar(
    username: String,
    size: Dp
) {
    val initials = username.take(1).uppercase().ifEmpty { "U" }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = (size.value * 0.4f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CommentEmptyStateView(
    onStartComment: () -> Unit
) {
    val extraColors = LotusTheme.extraColors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "No comments yet",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Start the conversation and share what you think!",
            fontSize = 13.5.sp,
            color = extraColors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = onStartComment,
            shape = RoundedCornerShape(20.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Say something nice", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CommentInputBar(
    currentUser: Author?,
    replyingTo: CommentEntity?,
    isSubmitting: Boolean,
    focusRequester: FocusRequester,
    onCancelReply: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val extraColors = LotusTheme.extraColors
    var textValue by remember { mutableStateOf(TextFieldValue("")) }

    // Prepend @username when user taps Reply on a comment
    LaunchedEffect(replyingTo?.id) {
        if (replyingTo != null) {
            val mention = "@${replyingTo.author.username} "
            if (!textValue.text.startsWith(mention)) {
                textValue = TextFieldValue(
                    text = mention,
                    selection = TextRange(mention.length)
                )
            }
            focusRequester.requestFocus()
        }
    }

    val sendAction: () -> Unit = {
        val trimmed = textValue.text.trim()
        if (trimmed.isNotEmpty() && !isSubmitting) {
            onSubmit(trimmed)
            textValue = TextFieldValue("")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(extraColors.surfaceSheet)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Replying context banner
        if (replyingTo != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    .border(
                        width = 0.5.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Reply,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Replying to @${replyingTo.author.username}",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel reply",
                    tint = extraColors.textSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCancelReply)
                )
            }
        }

        // Quick emoji bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickCommentEmojis.forEach { emoji ->
                Text(
                    text = emoji,
                    fontSize = 20.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            val current = textValue.text
                            val start = textValue.selection.start.coerceIn(0, current.length)
                            val end = textValue.selection.end.coerceIn(start, current.length)
                            val next = current.replaceRange(start, end, emoji)
                            textValue = TextFieldValue(
                                text = next,
                                selection = TextRange(start + emoji.length)
                            )
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CommentAuthorAvatar(
                author = currentUser,
                size = 34.dp
            )

            Spacer(modifier = Modifier.width(10.dp))

            OutlinedTextField(
                value = textValue,
                onValueChange = { textValue = it },
                placeholder = {
                    Text(
                        text = if (replyingTo != null) {
                            "Reply to @${replyingTo.author.username}..."
                        } else {
                            "Add a comment..."
                        },
                        fontSize = 13.5.sp,
                        color = extraColors.textSecondary
                    )
                },
                maxLines = 4,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = { sendAction() }
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
            )

            Spacer(modifier = Modifier.width(8.dp))

            val canSend = textValue.text.isNotBlank() && !isSubmitting
            IconButton(
                onClick = sendAction,
                enabled = canSend,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (canSend) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send comment",
                        tint = if (canSend) MaterialTheme.colorScheme.onPrimary
                        else extraColors.textSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentActionsDialog(
    comment: CommentEntity,
    canPin: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onPinToggle: () -> Unit,
    onEdit: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Comment by @${comment.author.username}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (canPin) {
                    DialogActionRow(
                        icon = if (comment.isPinned) Icons.Outlined.PushPin else Icons.Filled.PushPin,
                        label = if (comment.isPinned) "Unpin comment" else "Pin comment",
                        onClick = onPinToggle
                    )
                }
                if (canEdit) {
                    DialogActionRow(
                        icon = Icons.Default.Edit,
                        label = "Edit comment",
                        onClick = onEdit
                    )
                }
                DialogActionRow(
                    icon = Icons.AutoMirrored.Filled.Reply,
                    label = "Reply to @${comment.author.username}",
                    onClick = onReply
                )
                if (comment.content.isNotBlank()) {
                    DialogActionRow(
                        icon = Icons.Default.ContentCopy,
                        label = "Copy text",
                        onClick = {
                            scope.launch {
                                clipboard.setClipEntry(
                                    ClipEntry(ClipData.newPlainText("comment", comment.content))
                                )
                            }
                            onDismiss()
                        }
                    )
                }
                if (canDelete) {
                    DialogActionRow(
                        icon = Icons.Default.DeleteOutline,
                        label = "Delete comment",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onDelete
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun DialogActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun EditCommentDialog(
    initialContent: String,
    allowEmpty: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(initialContent) { mutableStateOf(initialContent) }
    val canSave = draft.trim().isNotEmpty() || allowEmpty

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit comment") },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Edit your comment...") },
                minLines = 1,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = { onSave(draft.trim()) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
