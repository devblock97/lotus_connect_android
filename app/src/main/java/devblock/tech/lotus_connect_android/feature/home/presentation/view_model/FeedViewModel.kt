package devblock.tech.lotus_connect_android.feature.home.presentation.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import devblock.tech.lotus_connect_android.core.network.RetrofitClient
import devblock.tech.lotus_connect_android.core.view_model.BaseViewModel
import devblock.tech.lotus_connect_android.feature.auth.data.datasources.AuthLocalDataSource
import devblock.tech.lotus_connect_android.feature.home.data.datasources.FeedRemoteDataSourceImpl
import devblock.tech.lotus_connect_android.feature.home.data.repositories.FeedRepositoryImpl
import devblock.tech.lotus_connect_android.feature.home.domain.entities.Author
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentSortOrder
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.CreateCommentUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.DeleteCommentUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.GetCommentRepliesUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.GetCommentsUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.GetFeedUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.GetPostReactionsUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.PinCommentUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.ReactToCommentUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.ReactToPostUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.UpdateCommentUseCase
import devblock.tech.lotus_connect_android.feature.home.presentation.model.CommentUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FeedUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val feeds: List<PostEntity> = emptyList(),
    val isLoadingReactions: Boolean = false,
    val reactionsErrorMessage: String? = null,
    val selectedPostReactions: List<PostReactionDetail> = emptyList(),
    // Comments state
    val activeCommentsPostId: String? = null,
    val comments: List<CommentEntity> = emptyList(),
    val isLoadingComments: Boolean = false,
    val isLoadingMoreComments: Boolean = false,
    val isRefreshingComments: Boolean = false,
    val isSubmittingComment: Boolean = false,
    val commentsErrorMessage: String? = null,
    val commentsSortOrder: CommentSortOrder = CommentSortOrder.POPULAR,
    val replyingToComment: CommentEntity? = null,
    val commentsHasReachedMax: Boolean = false,
    val commentsCursor: String? = null,
    val currentUser: Author? = null
)

@Suppress("UNCHECKED_CAST")
class FeedViewModel(
    val getFeedUseCase: GetFeedUseCase,
    val reactToPostUseCase: ReactToPostUseCase,
    val getPostReactionsUseCase: GetPostReactionsUseCase,
    val getCommentsUseCase: GetCommentsUseCase,
    val getCommentRepliesUseCase: GetCommentRepliesUseCase,
    val createCommentUseCase: CreateCommentUseCase,
    val updateCommentUseCase: UpdateCommentUseCase,
    val deleteCommentUseCase: DeleteCommentUseCase,
    val reactToCommentUseCase: ReactToCommentUseCase,
    val pinCommentUseCase: PinCommentUseCase,
    initialCurrentUser: Author? = null
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState(currentUser = initialCurrentUser))
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private val activeReactionJobs = mutableMapOf<String, Job>()
    private val pendingRollbackSnapshots = mutableMapOf<String, PostEntity>()
    private var loadReactionsJob: Job? = null
    private var loadCommentsJob: Job? = null
    private var loadMoreCommentsJob: Job? = null
    private val activeCommentReplyLoads = mutableSetOf<String>()
    private val commentsPageSize = 10

    init {
        getFeed()
    }

    fun getFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val result = getFeedUseCase()
                result.fold(
                    onSuccess = { feeds ->
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                feeds = feeds
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to load feed") { message, _ ->
                            _uiState.update { state ->
                                state.copy(
                                    isLoading = false,
                                    errorMessage = message
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to load feed") { message, _ ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            errorMessage = message
                        )
                    }
                }
            }
        }
    }

    fun refreshFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            try {
                val result = getFeedUseCase()
                result.fold(
                    onSuccess = { feeds ->
                        _uiState.update { state ->
                            state.copy(
                                isRefreshing = false,
                                feeds = if (feeds.isNotEmpty() || state.feeds.isEmpty()) feeds else state.feeds
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to refresh feed") { message, _ ->
                            _uiState.update { state ->
                                state.copy(
                                    isRefreshing = false,
                                    errorMessage = message
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to refresh feed") { message, _ ->
                    _uiState.update { state ->
                        state.copy(
                            isRefreshing = false,
                            errorMessage = message
                        )
                    }
                }
            }
        }
    }

    /**
     * Toggles the default heart reaction when tapping the like button.
     */
    fun toggleLike(postId: String) {
        val post = _uiState.value.feeds.firstOrNull { it.id == postId } ?: return
        if (post.userHasLiked) {
            reactToPost(postId = postId, isLiked = false, reaction = null)
        } else {
            reactToPost(postId = postId, isLiked = true, reaction = "love")
        }
    }

    /**
     * Likes a post on double-tap without unliking if already reacted.
     */
    fun likeOnDoubleTap(postId: String) {
        val post = _uiState.value.feeds.firstOrNull { it.id == postId } ?: return
        if (!post.userHasLiked) {
            reactToPost(postId = postId, isLiked = true, reaction = "love")
        }
    }

    /**
     * Applies a specific reaction (e.g. "love", "like", "haha", "wow", "sad", "angry").
     */
    fun selectReaction(postId: String, reaction: String) {
        reactToPost(postId = postId, isLiked = true, reaction = reaction)
    }

    fun reactToPost(postId: String, isLiked: Boolean, reaction: String?) {
        val currentPost = _uiState.value.feeds.firstOrNull { it.id == postId } ?: return
        if (!pendingRollbackSnapshots.containsKey(postId)) {
            pendingRollbackSnapshots[postId] = currentPost
        }

        activeReactionJobs[postId]?.cancel()

        val targetReaction = if (isLiked) {
            reaction?.trim()?.takeIf { it.isNotEmpty() } ?: "like"
        } else {
            null
        }

        val countDelta = when {
            isLiked && !currentPost.userHasLiked -> 1
            !isLiked && currentPost.userHasLiked -> -1
            else -> 0
        }
        val nextLikeCount = (currentPost.likeCount + countDelta).coerceAtLeast(0)

        _uiState.update { state ->
            state.copy(
                errorMessage = null,
                feeds = state.feeds.map { item ->
                    if (item.id == postId) {
                        item.copy(
                            userHasLiked = isLiked,
                            userReaction = targetReaction,
                            likeCount = nextLikeCount
                        )
                    } else {
                        item
                    }
                }
            )
        }

        val job = viewModelScope.launch {
            try {
                val result = reactToPostUseCase(
                    postId = postId,
                    isLiked = isLiked,
                    reaction = targetReaction
                )
                result.fold(
                    onSuccess = {
                        pendingRollbackSnapshots.remove(postId)
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        val rollbackPost = pendingRollbackSnapshots.remove(postId)
                        handleException(error, defaultMessage = "Failed to update reaction") { message, _ ->
                            _uiState.update { state ->
                                state.copy(
                                    errorMessage = message,
                                    feeds = if (rollbackPost != null) {
                                        state.feeds.map { if (it.id == postId) rollbackPost else it }
                                    } else {
                                        state.feeds
                                    }
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val rollbackPost = pendingRollbackSnapshots.remove(postId)
                handleException(e, defaultMessage = "Failed to update reaction") { message, _ ->
                    _uiState.update { state ->
                        state.copy(
                            errorMessage = message,
                            feeds = if (rollbackPost != null) {
                                state.feeds.map { if (it.id == postId) rollbackPost else it }
                            } else {
                                state.feeds
                            }
                        )
                    }
                }
            }
        }

        activeReactionJobs[postId] = job
        job.invokeOnCompletion {
            if (activeReactionJobs[postId] === job) {
                activeReactionJobs.remove(postId)
            }
        }
    }

    fun loadPostReactions(postId: String) {
        loadReactionsJob?.cancel()
        loadReactionsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingReactions = true,
                    reactionsErrorMessage = null,
                    selectedPostReactions = emptyList()
                )
            }
            try {
                val result = getPostReactionsUseCase(postId)
                result.fold(
                    onSuccess = { reactions ->
                        _uiState.update {
                            it.copy(
                                isLoadingReactions = false,
                                selectedPostReactions = reactions
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to load reactions") { message, _ ->
                            _uiState.update {
                                it.copy(
                                    isLoadingReactions = false,
                                    reactionsErrorMessage = message
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to load reactions") { message, _ ->
                    _uiState.update {
                        it.copy(
                            isLoadingReactions = false,
                            reactionsErrorMessage = message
                        )
                    }
                }
            }
        }
    }

    fun clearSelectedPostReactions() {
        loadReactionsJob?.cancel()
        loadReactionsJob = null
        _uiState.update {
            it.copy(
                isLoadingReactions = false,
                reactionsErrorMessage = null,
                selectedPostReactions = emptyList()
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    // -------------------------------------------------------------------------
    // Comments
    // -------------------------------------------------------------------------

    fun openComments(postId: String) {
        if (postId.isBlank()) return
        loadMoreCommentsJob?.cancel()
        activeCommentReplyLoads.clear()
        _uiState.update {
            it.copy(
                activeCommentsPostId = postId,
                comments = emptyList(),
                isLoadingComments = true,
                isLoadingMoreComments = false,
                isRefreshingComments = false,
                commentsErrorMessage = null,
                replyingToComment = null,
                commentsHasReachedMax = false,
                commentsCursor = null
            )
        }
        loadComments(postId = postId, sort = _uiState.value.commentsSortOrder)
    }

    fun closeComments() {
        loadCommentsJob?.cancel()
        loadMoreCommentsJob?.cancel()
        loadCommentsJob = null
        loadMoreCommentsJob = null
        activeCommentReplyLoads.clear()
        _uiState.update {
            it.copy(
                activeCommentsPostId = null,
                comments = emptyList(),
                isLoadingComments = false,
                isLoadingMoreComments = false,
                isRefreshingComments = false,
                isSubmittingComment = false,
                commentsErrorMessage = null,
                replyingToComment = null,
                commentsHasReachedMax = false,
                commentsCursor = null
            )
        }
    }

    fun loadComments(
        postId: String = _uiState.value.activeCommentsPostId.orEmpty(),
        sort: CommentSortOrder = _uiState.value.commentsSortOrder,
        isRefresh: Boolean = false
    ) {
        if (postId.isBlank()) return
        loadCommentsJob?.cancel()
        loadMoreCommentsJob?.cancel()
        loadCommentsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeCommentsPostId = postId,
                    commentsSortOrder = sort,
                    isLoadingComments = !isRefresh && it.comments.isEmpty(),
                    isRefreshingComments = isRefresh,
                    commentsErrorMessage = null
                )
            }
            try {
                val result = getCommentsUseCase(
                    postId = postId,
                    limit = commentsPageSize,
                    sort = sort.queryValue
                )
                result.fold(
                    onSuccess = { fetched ->
                        val sorted = CommentUtils.sortComments(fetched, sort)
                        _uiState.update { state ->
                            if (state.activeCommentsPostId != postId) return@update state
                            state.copy(
                                comments = sorted,
                                isLoadingComments = false,
                                isRefreshingComments = false,
                                commentsErrorMessage = null,
                                commentsCursor = fetched.lastOrNull()?.id,
                                commentsHasReachedMax = fetched.size < commentsPageSize
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to load comments") { message, _ ->
                            _uiState.update { state ->
                                if (state.activeCommentsPostId != postId) return@update state
                                state.copy(
                                    isLoadingComments = false,
                                    isRefreshingComments = false,
                                    commentsErrorMessage = message
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to load comments") { message, _ ->
                    _uiState.update { state ->
                        if (state.activeCommentsPostId != postId) return@update state
                        state.copy(
                            isLoadingComments = false,
                            isRefreshingComments = false,
                            commentsErrorMessage = message
                        )
                    }
                }
            }
        }
    }

    fun refreshComments() {
        val postId = _uiState.value.activeCommentsPostId ?: return
        loadComments(postId = postId, sort = _uiState.value.commentsSortOrder, isRefresh = true)
    }

    fun loadMoreComments() {
        val stateSnapshot = _uiState.value
        val postId = stateSnapshot.activeCommentsPostId ?: return
        if (stateSnapshot.commentsHasReachedMax ||
            stateSnapshot.isLoadingComments ||
            stateSnapshot.isLoadingMoreComments ||
            stateSnapshot.commentsCursor.isNullOrBlank()
        ) {
            return
        }

        loadMoreCommentsJob?.cancel()
        loadMoreCommentsJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreComments = true, commentsErrorMessage = null) }
            try {
                val result = getCommentsUseCase(
                    postId = postId,
                    cursor = stateSnapshot.commentsCursor,
                    limit = commentsPageSize,
                    sort = stateSnapshot.commentsSortOrder.queryValue
                )
                result.fold(
                    onSuccess = { fetched ->
                        _uiState.update { state ->
                            if (state.activeCommentsPostId != postId) return@update state
                            val existingIds = state.comments.mapTo(mutableSetOf()) { it.id }
                            val newItems = CommentUtils.sortComments(fetched, state.commentsSortOrder)
                                .filterNot { existingIds.contains(it.id) }
                            val merged = state.comments + newItems
                            state.copy(
                                comments = merged,
                                isLoadingMoreComments = false,
                                commentsCursor = fetched.lastOrNull()?.id ?: state.commentsCursor,
                                commentsHasReachedMax = fetched.size < commentsPageSize
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to load more comments") { message, _ ->
                            _uiState.update { state ->
                                if (state.activeCommentsPostId != postId) return@update state
                                state.copy(
                                    isLoadingMoreComments = false,
                                    commentsErrorMessage = message
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to load more comments") { message, _ ->
                    _uiState.update { state ->
                        if (state.activeCommentsPostId != postId) return@update state
                        state.copy(
                            isLoadingMoreComments = false,
                            commentsErrorMessage = message
                        )
                    }
                }
            }
        }
    }

    fun changeCommentsSortOrder(order: CommentSortOrder) {
        val stateSnapshot = _uiState.value
        if (stateSnapshot.commentsSortOrder == order) return
        val postId = stateSnapshot.activeCommentsPostId
        _uiState.update {
            it.copy(
                commentsSortOrder = order,
                comments = CommentUtils.sortComments(it.comments, order)
            )
        }
        if (!postId.isNullOrBlank()) {
            loadComments(postId = postId, sort = order)
        }
    }

    fun setReplyingTo(comment: CommentEntity?) {
        _uiState.update { it.copy(replyingToComment = comment) }
    }

    fun clearCommentsError() {
        _uiState.update { it.copy(commentsErrorMessage = null) }
    }

    fun addComment(content: String, parentCommentId: String? = null) {
        val stateSnapshot = _uiState.value
        val postId = stateSnapshot.activeCommentsPostId ?: return
        val trimmedContent = content.trim()
        if (trimmedContent.isEmpty()) return

        // Always attach replies under the root comment when replying inside a thread
        val replyTarget = stateSnapshot.replyingToComment
        val resolvedParentId = parentCommentId?.takeIf { it.isNotBlank() }
            ?: replyTarget?.parentCommentId?.takeIf { it.isNotBlank() }
            ?: replyTarget?.id?.takeIf { it.isNotBlank() }

        val optId = "c_opt_${System.nanoTime()}"
        val author = stateSnapshot.currentUser ?: Author(
            id = "current_user",
            username = "you",
            fullName = "You",
            avatarUrl = null
        )

        val optimisticComment = CommentEntity(
            id = optId,
            postId = postId,
            author = author,
            parentCommentId = resolvedParentId,
            content = trimmedContent,
            createdAt = CommentUtils.currentIsoUtc(),
            isOptimistic = true
        )

        _uiState.update { state ->
            val updatedComments = if (!resolvedParentId.isNullOrBlank()) {
                CommentUtils.updateCommentInTree(state.comments, resolvedParentId) { parent ->
                    parent.copy(
                        replies = parent.replies + optimisticComment,
                        replyCount = parent.replyCount + 1,
                        isRepliesExpanded = true
                    )
                }
            } else {
                listOf(optimisticComment) + state.comments
            }
            state.copy(
                comments = updatedComments,
                replyingToComment = null,
                isSubmittingComment = true,
                commentsErrorMessage = null,
                feeds = adjustPostCommentCount(state.feeds, postId, delta = +1)
            )
        }

        viewModelScope.launch {
            try {
                val result = createCommentUseCase(
                    postId = postId,
                    content = trimmedContent,
                    parentCommentId = resolvedParentId
                )
                result.fold(
                    onSuccess = { created ->
                        _uiState.update { state ->
                            val confirmed = CommentUtils.updateCommentInTree(state.comments, optId) {
                                created.copy(isOptimistic = false)
                            }
                            state.copy(
                                comments = confirmed,
                                isSubmittingComment = false
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to post comment") { message, _ ->
                            _uiState.update { state ->
                                state.copy(
                                    comments = CommentUtils.removeCommentFromTree(
                                        state.comments,
                                        commentId = optId,
                                        parentId = resolvedParentId
                                    ),
                                    isSubmittingComment = false,
                                    commentsErrorMessage = message,
                                    feeds = adjustPostCommentCount(state.feeds, postId, delta = -1)
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to post comment") { message, _ ->
                    _uiState.update { state ->
                        state.copy(
                            comments = CommentUtils.removeCommentFromTree(
                                state.comments,
                                commentId = optId,
                                parentId = resolvedParentId
                            ),
                            isSubmittingComment = false,
                            commentsErrorMessage = message,
                            feeds = adjustPostCommentCount(state.feeds, postId, delta = -1)
                        )
                    }
                }
            }
        }
    }

    fun toggleReplies(comment: CommentEntity) {
        val willExpand = !comment.isRepliesExpanded
        _uiState.update { state ->
            state.copy(
                comments = CommentUtils.updateCommentInTree(state.comments, comment.id) {
                    it.copy(isRepliesExpanded = willExpand)
                }
            )
        }
        if (willExpand && comment.replies.isEmpty() && comment.replyCount > 0) {
            loadCommentReplies(comment)
        }
    }

    fun loadCommentReplies(parentComment: CommentEntity) {
        val postId = _uiState.value.activeCommentsPostId ?: parentComment.postId
        if (postId.isBlank() || activeCommentReplyLoads.contains(parentComment.id)) return

        activeCommentReplyLoads.add(parentComment.id)
        _uiState.update { state ->
            state.copy(
                comments = CommentUtils.updateCommentInTree(state.comments, parentComment.id) {
                    it.copy(isLoadingReplies = true)
                }
            )
        }

        viewModelScope.launch {
            try {
                val result = getCommentRepliesUseCase(
                    postId = postId,
                    commentId = parentComment.id
                )
                result.fold(
                    onSuccess = { replies ->
                        _uiState.update { state ->
                            state.copy(
                                comments = CommentUtils.updateCommentInTree(state.comments, parentComment.id) { parent ->
                                    parent.copy(
                                        replies = replies,
                                        replyCount = maxOf(parent.replyCount, replies.size),
                                        isLoadingReplies = false,
                                        isRepliesExpanded = true
                                    )
                                }
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to load replies") { message, _ ->
                            _uiState.update { state ->
                                state.copy(
                                    comments = CommentUtils.updateCommentInTree(state.comments, parentComment.id) {
                                        it.copy(isLoadingReplies = false)
                                    },
                                    commentsErrorMessage = message
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to load replies") { message, _ ->
                    _uiState.update { state ->
                        state.copy(
                            comments = CommentUtils.updateCommentInTree(state.comments, parentComment.id) {
                                it.copy(isLoadingReplies = false)
                            },
                            commentsErrorMessage = message
                        )
                    }
                }
            } finally {
                activeCommentReplyLoads.remove(parentComment.id)
            }
        }
    }

    fun editComment(commentId: String, newContent: String) {
        val stateSnapshot = _uiState.value
        val existing = CommentUtils.findCommentInTree(stateSnapshot.comments, commentId) ?: return
        val postId = stateSnapshot.activeCommentsPostId ?: existing.postId
        val trimmed = newContent.trim()
        if (trimmed.isEmpty() && existing.mediaUrl.isNullOrBlank()) return

        _uiState.update { state ->
            state.copy(
                comments = CommentUtils.updateCommentInTree(state.comments, commentId) {
                    it.copy(content = trimmed, updatedAt = CommentUtils.currentIsoUtc())
                },
                commentsErrorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val result = updateCommentUseCase(
                    postId = postId,
                    commentId = commentId,
                    content = trimmed,
                    mediaUrl = existing.mediaUrl
                )
                result.fold(
                    onSuccess = { updated ->
                        _uiState.update { state ->
                            state.copy(
                                comments = CommentUtils.updateCommentInTree(state.comments, commentId) {
                                    updated.copy(
                                        replies = it.replies,
                                        isRepliesExpanded = it.isRepliesExpanded
                                    )
                                }
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to update comment") { message, _ ->
                            _uiState.update { state ->
                                state.copy(
                                    comments = CommentUtils.updateCommentInTree(state.comments, commentId) { existing },
                                    commentsErrorMessage = message
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to update comment") { message, _ ->
                    _uiState.update { state ->
                        state.copy(
                            comments = CommentUtils.updateCommentInTree(state.comments, commentId) { existing },
                            commentsErrorMessage = message
                        )
                    }
                }
            }
        }
    }

    fun deleteComment(comment: CommentEntity) {
        val stateSnapshot = _uiState.value
        val existing = CommentUtils.findCommentInTree(stateSnapshot.comments, comment.id) ?: return
        val postId = stateSnapshot.activeCommentsPostId ?: existing.postId
        val parentId = existing.parentCommentId

        _uiState.update { state ->
            state.copy(
                comments = CommentUtils.removeCommentFromTree(
                    state.comments,
                    commentId = existing.id,
                    parentId = parentId
                ),
                commentsErrorMessage = null,
                feeds = adjustPostCommentCount(state.feeds, postId, delta = -1)
            )
        }

        viewModelScope.launch {
            try {
                val result = deleteCommentUseCase(postId = postId, commentId = existing.id)
                result.fold(
                    onSuccess = { },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to delete comment") { message, _ ->
                            restoreDeletedComment(postId, existing, parentId, message)
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to delete comment") { message, _ ->
                    restoreDeletedComment(postId, existing, parentId, message)
                }
            }
        }
    }

    private fun restoreDeletedComment(
        postId: String,
        existing: CommentEntity,
        parentId: String?,
        errorMessage: String
    ) {
        _uiState.update { state ->
            val restored = if (!parentId.isNullOrBlank()) {
                CommentUtils.updateCommentInTree(state.comments, parentId) { parent ->
                    parent.copy(
                        replies = parent.replies + existing,
                        replyCount = parent.replyCount + 1
                    )
                }
            } else {
                CommentUtils.sortComments(state.comments + existing, state.commentsSortOrder)
            }
            state.copy(
                comments = restored,
                commentsErrorMessage = errorMessage,
                feeds = adjustPostCommentCount(state.feeds, postId, delta = +1)
            )
        }
    }

    fun toggleCommentLike(comment: CommentEntity) {
        val current = CommentUtils.findCommentInTree(_uiState.value.comments, comment.id) ?: comment
        val wasLiked = current.userHasLiked
        val nextLiked = !wasLiked
        val nextReaction = if (nextLiked) "love" else null
        val nextCount = (current.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
        applyCommentReaction(
            target = current,
            nextLiked = nextLiked,
            nextReaction = nextReaction,
            nextCount = nextCount,
            isRemove = wasLiked
        )
    }

    fun selectCommentReaction(comment: CommentEntity, reaction: String) {
        val current = CommentUtils.findCommentInTree(_uiState.value.comments, comment.id) ?: comment
        val nextCount = if (current.userHasLiked) current.likeCount else current.likeCount + 1
        applyCommentReaction(
            target = current,
            nextLiked = true,
            nextReaction = reaction,
            nextCount = nextCount,
            isRemove = false
        )
    }

    private fun applyCommentReaction(
        target: CommentEntity,
        nextLiked: Boolean,
        nextReaction: String?,
        nextCount: Int,
        isRemove: Boolean
    ) {
        val postId = _uiState.value.activeCommentsPostId ?: target.postId
        _uiState.update { state ->
            state.copy(
                comments = CommentUtils.updateCommentInTree(state.comments, target.id) {
                    it.copy(
                        userHasLiked = nextLiked,
                        userReaction = nextReaction,
                        likeCount = nextCount
                    )
                }
            )
        }

        viewModelScope.launch {
            try {
                val result = reactToCommentUseCase(
                    postId = postId,
                    commentId = target.id,
                    isRemove = isRemove,
                    reaction = nextReaction ?: "like"
                )
                result.onFailure { error ->
                    if (error is CancellationException) throw error
                    _uiState.update { state ->
                        state.copy(
                            comments = CommentUtils.updateCommentInTree(state.comments, target.id) {
                                it.copy(
                                    userHasLiked = target.userHasLiked,
                                    userReaction = target.userReaction,
                                    likeCount = target.likeCount
                                )
                            }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(
                        comments = CommentUtils.updateCommentInTree(state.comments, target.id) {
                            it.copy(
                                userHasLiked = target.userHasLiked,
                                userReaction = target.userReaction,
                                likeCount = target.likeCount
                            )
                        }
                    )
                }
            }
        }
    }

    fun togglePinComment(comment: CommentEntity) {
        if (!comment.isRoot) return
        val stateSnapshot = _uiState.value
        val postId = stateSnapshot.activeCommentsPostId ?: comment.postId
        val previousComments = stateSnapshot.comments
        val nextPinned = !comment.isPinned

        val updated = stateSnapshot.comments.map { item ->
            when {
                item.id == comment.id -> item.copy(
                    isPinned = nextPinned,
                    pinnedAt = if (nextPinned) CommentUtils.currentIsoUtc() else null
                )
                nextPinned && item.isPinned -> item.copy(isPinned = false, pinnedAt = null)
                else -> item
            }
        }

        _uiState.update {
            it.copy(
                comments = CommentUtils.sortComments(updated, it.commentsSortOrder),
                commentsErrorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val result = pinCommentUseCase(
                    postId = postId,
                    commentId = comment.id,
                    isPinned = nextPinned
                )
                result.onFailure { error ->
                    if (error is CancellationException) throw error
                    handleException(error, defaultMessage = "Failed to update pin") { message, _ ->
                        _uiState.update {
                            it.copy(
                                comments = previousComments,
                                commentsErrorMessage = message
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to update pin") { message, _ ->
                    _uiState.update {
                        it.copy(
                            comments = previousComments,
                            commentsErrorMessage = message
                        )
                    }
                }
            }
        }
    }

    private fun adjustPostCommentCount(
        feeds: List<PostEntity>,
        postId: String,
        delta: Int
    ): List<PostEntity> {
        return feeds.map { post ->
            if (post.id == postId) {
                post.copy(commentCount = (post.commentCount + delta).coerceAtLeast(0))
            } else {
                post
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val application = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                val cachedUser = application?.let {
                    AuthLocalDataSource.getInstance(it.applicationContext).getCachedUser()
                }
                val currentAuthor = cachedUser?.let {
                    Author(
                        id = it.id,
                        username = it.username,
                        fullName = it.fullName ?: it.username,
                        avatarUrl = it.avatarUrl
                    )
                }
                return createViewModel(currentAuthor) as T
            }

            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return createViewModel(null) as T
            }

            private fun createViewModel(currentUser: Author?): FeedViewModel {
                val feedService = RetrofitClient.feedApiService
                val remoteDataSource = FeedRemoteDataSourceImpl(
                    feedService = feedService
                )
                val repository = FeedRepositoryImpl(
                    remoteDataSource = remoteDataSource
                )
                return FeedViewModel(
                    getFeedUseCase = GetFeedUseCase(repository = repository),
                    reactToPostUseCase = ReactToPostUseCase(repository = repository),
                    getPostReactionsUseCase = GetPostReactionsUseCase(repository = repository),
                    getCommentsUseCase = GetCommentsUseCase(repository = repository),
                    getCommentRepliesUseCase = GetCommentRepliesUseCase(repository = repository),
                    createCommentUseCase = CreateCommentUseCase(repository = repository),
                    updateCommentUseCase = UpdateCommentUseCase(repository = repository),
                    deleteCommentUseCase = DeleteCommentUseCase(repository = repository),
                    reactToCommentUseCase = ReactToCommentUseCase(repository = repository),
                    pinCommentUseCase = PinCommentUseCase(repository = repository),
                    initialCurrentUser = currentUser
                )
            }
        }
    }
}