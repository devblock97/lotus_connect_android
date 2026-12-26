package devblock.tech.lotus_connect_android.feature.notifications.presentation.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import devblock.tech.lotus_connect_android.core.network.RetrofitClient
import devblock.tech.lotus_connect_android.core.view_model.BaseViewModel
import devblock.tech.lotus_connect_android.feature.notifications.data.datasources.NotificationRemoteDataSource
import devblock.tech.lotus_connect_android.feature.notifications.data.repositories.NotificationRepositoryImpl
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationEntity
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationFilter
import devblock.tech.lotus_connect_android.feature.notifications.domain.usecase.DeleteAllNotificationsUseCase
import devblock.tech.lotus_connect_android.feature.notifications.domain.usecase.DeleteNotificationParam
import devblock.tech.lotus_connect_android.feature.notifications.domain.usecase.DeleteNotificationUseCase
import devblock.tech.lotus_connect_android.feature.notifications.domain.usecase.GetNotificationsParam
import devblock.tech.lotus_connect_android.feature.notifications.domain.usecase.GetNotificationsUseCase
import devblock.tech.lotus_connect_android.feature.notifications.domain.usecase.ReadAllNotificationsUseCase
import devblock.tech.lotus_connect_android.feature.notifications.domain.usecase.ReadNotificationParam
import devblock.tech.lotus_connect_android.feature.notifications.domain.usecase.ReadNotificationUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NotificationViewModel(
    private val getNotificationsUseCase: GetNotificationsUseCase,
    private val readNotificationUseCase: ReadNotificationUseCase,
    private val readAllNotificationsUseCase: ReadAllNotificationsUseCase,
    private val deleteNotificationUseCase: DeleteNotificationUseCase,
    private val deleteAllNotificationsUseCase: DeleteAllNotificationsUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private val pageSize = 20
    private var loadMoreJob: Job? = null

    init {
        getNotifications()
    }

    fun setFilter(filter: NotificationFilter) {
        if (_uiState.value.activeFilter == filter) return
        _uiState.update { it.copy(activeFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        if (_uiState.value.searchQuery == query) return
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearFilters() {
        _uiState.update {
            it.copy(
                activeFilter = NotificationFilter.ALL,
                searchQuery = ""
            )
        }
    }

    fun getNotifications(isRefresh: Boolean = false) {
        loadMoreJob?.cancel()
        _uiState.update { state ->
            state.copy(
                isLoading = !isRefresh && state.notifications.isEmpty(),
                isRefreshing = isRefresh,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val result = getNotificationsUseCase(
                    GetNotificationsParam(cursor = null, limit = pageSize)
                )
                result.fold(
                    onSuccess = { notifications ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                isLoadingMore = false,
                                notifications = notifications,
                                errorMessage = null,
                                isSuccess = true,
                                hasMore = notifications.size >= pageSize,
                                nextCursor = notifications.lastOrNull()?.id
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to load notifications") { message, _ ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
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
                handleException(e, defaultMessage = "Failed to load notifications") { message, _ ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = message
                        )
                    }
                }
            }
        }
    }

    fun refreshNotifications() {
        getNotifications(isRefresh = true)
    }

    fun loadNextPage() {
        val current = _uiState.value
        if (loadMoreJob?.isActive == true ||
            current.isLoadingMore ||
            !current.hasMore ||
            current.isLoading ||
            current.isRefreshing ||
            current.nextCursor.isNullOrBlank()
        ) {
            return
        }

        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                val response = getNotificationsUseCase(
                    GetNotificationsParam(cursor = current.nextCursor, limit = pageSize)
                )
                response.fold(
                    onSuccess = { fetched ->
                        _uiState.update { state ->
                            val existingIds = state.notifications.mapTo(mutableSetOf()) { it.id }
                            val uniqueNew = fetched.filterNot { it.id in existingIds }
                            state.copy(
                                notifications = state.notifications + uniqueNew,
                                isLoadingMore = false,
                                hasMore = fetched.size >= pageSize,
                                nextCursor = fetched.lastOrNull()?.id ?: state.nextCursor
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to load more notifications") { message, _ ->
                            _uiState.update {
                                it.copy(isLoadingMore = false, errorMessage = message)
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to load more notifications") { message, _ ->
                    _uiState.update {
                        it.copy(isLoadingMore = false, errorMessage = message)
                    }
                }
            }
        }
    }

    fun readNotification(notificationId: String) {
        val previous = _uiState.value.notifications
        val target = previous.firstOrNull { it.id == notificationId } ?: return
        if (target.isRead) return

        _uiState.update { state ->
            state.copy(
                notifications = state.notifications.map { item ->
                    if (item.id == notificationId) item.copy(isRead = true) else item
                }
            )
        }

        viewModelScope.launch {
            try {
                val result = readNotificationUseCase(ReadNotificationParam(notificationId))
                result.onFailure { error ->
                    if (error is CancellationException) throw error
                    handleException(error, defaultMessage = "Failed to mark notification as read") { message, _ ->
                        _uiState.update {
                            it.copy(
                                notifications = previous,
                                errorMessage = message
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to mark notification as read") { message, _ ->
                    _uiState.update {
                        it.copy(
                            notifications = previous,
                            errorMessage = message
                        )
                    }
                }
            }
        }
    }

    /**
     * Toggles read status: marks read via backend when unread; toggles unread locally when read.
     */
    fun toggleReadStatus(notificationId: String) {
        val target = _uiState.value.notifications.firstOrNull { it.id == notificationId } ?: return
        if (!target.isRead) {
            readNotification(notificationId)
        } else {
            _uiState.update { state ->
                state.copy(
                    notifications = state.notifications.map { item ->
                        if (item.id == notificationId) item.copy(isRead = false) else item
                    }
                )
            }
        }
    }

    fun readAllNotification() {
        val previous = _uiState.value.notifications
        if (previous.none { !it.isRead }) return

        _uiState.update { state ->
            state.copy(
                notifications = state.notifications.map { it.copy(isRead = true) },
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val result = readAllNotificationsUseCase()
                result.fold(
                    onSuccess = {
                        _uiState.update { it.copy(isSuccess = true) }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to mark all as read") { message, _ ->
                            _uiState.update {
                                it.copy(
                                    notifications = previous,
                                    errorMessage = message
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to mark all as read") { message, _ ->
                    _uiState.update {
                        it.copy(
                            notifications = previous,
                            errorMessage = message
                        )
                    }
                }
            }
        }
    }

    /**
     * Optimistically removes a notification and returns its original index for Undo.
     */
    fun removeNotification(notificationId: String): Pair<NotificationEntity, Int>? {
        val currentList = _uiState.value.notifications
        val index = currentList.indexOfFirst { it.id == notificationId }
        if (index == -1) return null
        val removed = currentList[index]

        _uiState.update { state ->
            state.copy(notifications = state.notifications.filterNot { it.id == notificationId })
        }
        return removed to index
    }

    /**
     * Restores a previously removed notification when the user taps Undo.
     */
    fun restoreNotification(notification: NotificationEntity, index: Int) {
        _uiState.update { state ->
            if (state.notifications.any { it.id == notification.id }) return@update state
            val updated = state.notifications.toMutableList()
            val insertAt = index.coerceIn(0, updated.size)
            updated.add(insertAt, notification)
            state.copy(notifications = updated)
        }
    }

    /**
     * Deletes a notification on the backend after optimistic removal / undo window expires.
     */
    fun commitDeleteNotification(notificationId: String, fallback: NotificationEntity? = null, fallbackIndex: Int = 0) {
        viewModelScope.launch {
            try {
                val result = deleteNotificationUseCase(DeleteNotificationParam(notificationId))
                result.onFailure { error ->
                    if (error is CancellationException) throw error
                    handleException(error, defaultMessage = "Failed to delete notification") { message, _ ->
                        if (fallback != null) {
                            restoreNotification(fallback, fallbackIndex)
                        }
                        _uiState.update { it.copy(errorMessage = message) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to delete notification") { message, _ ->
                    if (fallback != null) {
                        restoreNotification(fallback, fallbackIndex)
                    }
                    _uiState.update { it.copy(errorMessage = message) }
                }
            }
        }
    }

    fun deleteNotification(notificationId: String) {
        val removed = removeNotification(notificationId) ?: return
        commitDeleteNotification(notificationId, fallback = removed.first, fallbackIndex = removed.second)
    }

    fun deleteAllNotifications() {
        val previous = _uiState.value.notifications
        _uiState.update { it.copy(notifications = emptyList(), errorMessage = null) }

        viewModelScope.launch {
            try {
                val result = deleteAllNotificationsUseCase()
                result.fold(
                    onSuccess = {
                        _uiState.update { it.copy(isSuccess = true) }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to clear notifications") { message, _ ->
                            _uiState.update {
                                it.copy(
                                    notifications = previous,
                                    errorMessage = message
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to clear notifications") { message, _ ->
                    _uiState.update {
                        it.copy(
                            notifications = previous,
                            errorMessage = message
                        )
                    }
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val apiService = RetrofitClient.notificationApiService
                val remoteDataSource = NotificationRemoteDataSource(apiService)
                val repository = NotificationRepositoryImpl(
                    remoteDataSource = remoteDataSource
                )
                return NotificationViewModel(
                    getNotificationsUseCase = GetNotificationsUseCase(repository),
                    readNotificationUseCase = ReadNotificationUseCase(repository),
                    readAllNotificationsUseCase = ReadAllNotificationsUseCase(repository),
                    deleteNotificationUseCase = DeleteNotificationUseCase(repository),
                    deleteAllNotificationsUseCase = DeleteAllNotificationsUseCase(repository)
                ) as T
            }
        }
    }
}
