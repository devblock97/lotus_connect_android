package devblock.tech.lotus_connect_android.feature.home.presentation.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import devblock.tech.lotus_connect_android.core.network.RetrofitClient
import devblock.tech.lotus_connect_android.core.view_model.BaseViewModel
import devblock.tech.lotus_connect_android.feature.home.data.datasources.FeedRemoteDataSourceImpl
import devblock.tech.lotus_connect_android.feature.home.data.repositories.FeedRepositoryImpl
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.GetFeedUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.GetPostReactionsUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.ReactToPostUseCase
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
    val selectedPostReactions: List<PostReactionDetail> = emptyList()
)

@Suppress("UNCHECKED_CAST")
class FeedViewModel(
    val getFeedUseCase: GetFeedUseCase,
    val reactToPostUseCase: ReactToPostUseCase,
    val getPostReactionsUseCase: GetPostReactionsUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private val activeReactionJobs = mutableMapOf<String, Job>()
    private val pendingRollbackSnapshots = mutableMapOf<String, PostEntity>()
    private var loadReactionsJob: Job? = null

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

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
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
                    getPostReactionsUseCase = GetPostReactionsUseCase(repository = repository)
                ) as T
            }
        }
    }
}