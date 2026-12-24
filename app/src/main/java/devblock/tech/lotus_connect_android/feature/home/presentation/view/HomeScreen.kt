package devblock.tech.lotus_connect_android.feature.home.presentation.view

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import devblock.tech.lotus_connect_android.feature.chat.presentation.widgets.FullScreenMediaItem
import devblock.tech.lotus_connect_android.feature.chat.presentation.widgets.FullScreenMediaViewer
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.presentation.view_model.FeedViewModel
import devblock.tech.lotus_connect_android.feature.home.presentation.widget.PostCard
import devblock.tech.lotus_connect_android.feature.home.presentation.widget.PostCommentsBottomSheet
import devblock.tech.lotus_connect_android.feature.home.presentation.widget.PostReactionsBottomSheet
import devblock.tech.lotus_connect_android.feature.stories.data.dto.StoryDto
import devblock.tech.lotus_connect_android.feature.stories.presentation.view_model.StoryViewModel
import devblock.tech.lotus_connect_android.feature.stories.presentation.widgets.StoryTray
import devblock.tech.lotus_connect_android.feature.stories.presentation.widgets.StoryViewerModal
import devblock.tech.lotus_connect_android.ui.theme.LotusTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: FeedViewModel,
    storyViewModel: StoryViewModel = viewModel(factory = StoryViewModel.Factory),
    onNavigateToChat: (() -> Unit)? = null,
    onNavigateToNotifications: (() -> Unit)? = null
) {
    val feedUiState by viewModel.uiState.collectAsState()
    val storyUiState by storyViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedStoryUser by remember { mutableStateOf<StoryDto?>(null) }
    var showAddStoryDialog by remember { mutableStateOf(false) }
    var selectedPostMedia by remember { mutableStateOf<Pair<List<FullScreenMediaItem>, Int>?>(null) }
    var selectedPostForReactions by remember { mutableStateOf<PostEntity?>(null) }
    val activeCommentsPost = remember(feedUiState.activeCommentsPostId, feedUiState.feeds) {
        val targetId = feedUiState.activeCommentsPostId ?: return@remember null
        feedUiState.feeds.firstOrNull { it.id == targetId }
    }

    LaunchedEffect(feedUiState.errorMessage) {
        val message = feedUiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearError()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HomeTopBar(
                onAlertsClick = { onNavigateToNotifications?.invoke() },
                onMessagesClick = { onNavigateToChat?.invoke() }
            )

            PullToRefreshBox(
                isRefreshing = feedUiState.isRefreshing,
                onRefresh = { viewModel.refreshFeed() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // Feed Content with Story Tray at top
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Stories Row
                    item(key = "story_tray_header") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            StoryTray(
                                stories = storyUiState.stories,
                                onStoryClick = { story ->
                                    selectedStoryUser = story
                                },
                                onAddStoryClick = {
                                    showAddStoryDialog = true
                                }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(top = 4.dp),
                                color = LotusTheme.extraColors.dividerSubtle,
                                thickness = 0.5.dp
                            )
                        }
                    }

                    // Posts List
                    items(
                        items = feedUiState.feeds,
                        key = { it.id }
                    ) { post ->
                        PostCard(
                            post = post,
                            onMediaClick = { clickedIndex ->
                                val viewerItems = post.mediaItems.map { media ->
                                    FullScreenMediaItem(
                                        url = media.url,
                                        thumbnailUrl = media.thumbnailUrl,
                                        mimeType = media.mimeType
                                    )
                                }
                                if (viewerItems.isNotEmpty()) {
                                    selectedPostMedia = viewerItems to clickedIndex
                                }
                            },
                            onToggleLike = { viewModel.toggleLike(post.id) },
                            onDoubleTapLike = { viewModel.likeOnDoubleTap(post.id) },
                            onSelectReaction = { reaction ->
                                viewModel.selectReaction(post.id, reaction)
                            },
                            onLikesCountClick = {
                                selectedPostForReactions = post
                                viewModel.loadPostReactions(post.id)
                            },
                            onCommentClick = {
                                viewModel.openComments(post.id)
                            }
                        )
                    }

                    // Extra bottom spacing for navigation bar
                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp)
        )

        // Loading overlay if initial loading
        if (feedUiState.isLoading && feedUiState.feeds.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        // Fullscreen Story Viewer Modal
        selectedStoryUser?.let { story ->
            StoryViewerModal(
                story = story,
                onDismiss = { selectedStoryUser = null }
            )
        }

        // Add Story Dialog
        if (showAddStoryDialog) {
            AddStoryDialog(
                onDismiss = { showAddStoryDialog = false }
            )
        }

        // Fullscreen Post Media Viewer
        selectedPostMedia?.let { (mediaItems, initialIndex) ->
            FullScreenMediaViewer(
                items = mediaItems,
                initialIndex = initialIndex,
                onDismiss = { selectedPostMedia = null }
            )
        }

        // Post Reactions Bottom Sheet
        selectedPostForReactions?.let { post ->
            PostReactionsBottomSheet(
                reactions = feedUiState.selectedPostReactions,
                isLoading = feedUiState.isLoadingReactions,
                errorMessage = feedUiState.reactionsErrorMessage,
                fallbackCount = post.likeCount,
                onRetry = { viewModel.loadPostReactions(post.id) },
                onDismiss = {
                    selectedPostForReactions = null
                    viewModel.clearSelectedPostReactions()
                }
            )
        }

        // Post Comments Bottom Sheet
        activeCommentsPost?.let { post ->
            PostCommentsBottomSheet(
                postAuthorId = post.author.id,
                commentCount = post.commentCount,
                comments = feedUiState.comments,
                isLoading = feedUiState.isLoadingComments,
                isLoadingMore = feedUiState.isLoadingMoreComments,
                isRefreshing = feedUiState.isRefreshingComments,
                isSubmitting = feedUiState.isSubmittingComment,
                errorMessage = feedUiState.commentsErrorMessage,
                sortOrder = feedUiState.commentsSortOrder,
                replyingTo = feedUiState.replyingToComment,
                currentUser = feedUiState.currentUser,
                onSortChanged = { viewModel.changeCommentsSortOrder(it) },
                onRefresh = { viewModel.refreshComments() },
                onLoadMore = { viewModel.loadMoreComments() },
                onReplyClick = { viewModel.setReplyingTo(it) },
                onCancelReply = { viewModel.setReplyingTo(null) },
                onSubmitComment = { content -> viewModel.addComment(content) },
                onToggleReplies = { viewModel.toggleReplies(it) },
                onToggleLike = { viewModel.toggleCommentLike(it) },
                onSelectReaction = { comment, reaction ->
                    viewModel.selectCommentReaction(comment, reaction)
                },
                onPinToggle = { viewModel.togglePinComment(it) },
                onEditComment = { commentId, content ->
                    viewModel.editComment(commentId, content)
                },
                onDeleteComment = { viewModel.deleteComment(it) },
                onDismissError = { viewModel.clearCommentsError() },
                onDismiss = { viewModel.closeComments() }
            )
        }
    }
}

@Composable
private fun HomeTopBar(
    onAlertsClick: () -> Unit,
    onMessagesClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App title in Serif
        Text(
            text = "Lotus Connect",
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.weight(1f))

        // Heart / Notifications Icon
        IconButton(
            onClick = onAlertsClick,
            modifier = Modifier.size(38.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.FavoriteBorder,
                contentDescription = "Notifications",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // DM / Send Icon
        IconButton(
            onClick = onMessagesClick,
            modifier = Modifier.size(38.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Send,
                contentDescription = "Messages",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

@Composable
private fun AddStoryDialog(
    onDismiss: () -> Unit
) {
    val extraColors = LotusTheme.extraColors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = extraColors.surfaceSheet,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Add to your story",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(56.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHighest,
                                    RoundedCornerShape(28.dp)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddAPhoto,
                                contentDescription = "Camera",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Camera", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(56.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHighest,
                                    RoundedCornerShape(28.dp)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = "Gallery",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Gallery", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = extraColors.actionBlue)
                }
            }
        }
    }
}
