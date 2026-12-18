package devblock.tech.lotus_connect_android.feature.contacts.presentation.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import devblock.tech.lotus_connect_android.core.network.RetrofitClient
import devblock.tech.lotus_connect_android.core.view_model.BaseViewModel
import devblock.tech.lotus_connect_android.feature.auth.data.datasources.AuthLocalDataSource
import devblock.tech.lotus_connect_android.feature.contacts.data.datasources.ContactsRemoteDataSourceImpl
import devblock.tech.lotus_connect_android.feature.contacts.data.repositories.ContactsRepositoryImpl
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.AcceptFriendParam
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.AcceptFriendUseCase
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.DeleteFriendParam
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.DeleteFriendUseCase
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.GetCallHistoryUseCase
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.GetFriendUseCase
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.GetRequestersListUseCase
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.RejectFriendParam
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.RejectFriendUseCase
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.SendFriendRequestParam
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.SendFriendRequestUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ContactsViewModel(
    private val getFriendUseCase: GetFriendUseCase,
    private val sendFriendRequestUseCase: SendFriendRequestUseCase,
    private val acceptFriendUseCase: AcceptFriendUseCase,
    private val rejectFriendUseCase: RejectFriendUseCase,
    private val deleteFriendUseCase: DeleteFriendUseCase,
    private val getRequestersListUseCase: GetRequestersListUseCase,
    private val getCallHistoryUseCase: GetCallHistoryUseCase,
    currentUserId: String? = null,
    currentUsername: String? = null,
    currentFullName: String? = null
): BaseViewModel() {

    private val _uiState = MutableStateFlow(
        ContactsUiState(
            currentUserId = currentUserId,
            currentUsername = currentUsername,
            currentFullName = currentFullName
        )
    )
    val uiState: StateFlow<ContactsUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        getFriendsList()
        getRequestersList()
        getCallHistory()
    }

    fun getFriendsList() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = getFriendUseCase()

            result.fold(
                onSuccess = { friends ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            friends = friends
                        )
                    }
                },
                onFailure = { error ->
                    handleException(error, defaultMessage = "Failed to load friends list") { message, _ ->
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                errorMessage = message
                            )
                        }
                    }
                }
            )
        }
    }

    fun getRequestersList() {
        viewModelScope.launch {
            _uiState.update { it.copy(isPendingLoading = true, errorMessage = null) }

            val result = getRequestersListUseCase()

            result.fold(
                onSuccess = { requesters ->
                    _uiState.update { state ->
                        state.copy(
                            isPendingLoading = false,
                            pendingRequests = requesters
                        )
                    }
                },
                onFailure = { error ->
                    handleException(error, defaultMessage = "Failed to get requesters list") { message, _ ->
                        _uiState.update { state ->
                            state.copy(
                                isPendingLoading = false,
                                errorMessage = message
                            )
                        }
                    }
                }
            )
        }
    }

    fun acceptFriend(friendId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, activeActionFriendId = friendId, errorMessage = null) }

            val result = acceptFriendUseCase(
                param = AcceptFriendParam(friendId = friendId)
            )

            result.fold(
                onSuccess = { data ->
                    _uiState.update { state ->
                        state.copy(
                            isActionLoading = false,
                            activeActionFriendId = null,
                            pendingRequests = state.pendingRequests.filterNot { it.id == friendId },
                            actionSuccessMessage = data.message.ifBlank { "Friend request accepted" }
                        )
                    }
                    getFriendsList()
                    getRequestersList()
                },
                onFailure = { error ->
                    handleException(error, defaultMessage = "Failed to accept friend") { message, _ ->
                        _uiState.update { state ->
                            state.copy(
                                isActionLoading = false,
                                activeActionFriendId = null,
                                errorMessage = message
                            )
                        }
                    }
                }
            )
        }
    }

    fun rejectFriend(friendId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, activeActionFriendId = friendId, errorMessage = null) }

            val result = rejectFriendUseCase(
                param = RejectFriendParam(friendId = friendId)
            )

            result.fold(
                onSuccess = { data ->
                    _uiState.update { state ->
                        state.copy(
                            isActionLoading = false,
                            activeActionFriendId = null,
                            pendingRequests = state.pendingRequests.filterNot { it.id == friendId },
                            actionSuccessMessage = data.message.ifBlank { "Friend request declined" }
                        )
                    }
                    getRequestersList()
                },
                onFailure = { error ->
                    handleException(error, defaultMessage = "Failed to reject friend") { message, _ ->
                        _uiState.update { state ->
                            state.copy(
                                isActionLoading = false,
                                activeActionFriendId = null,
                                errorMessage = message
                            )
                        }
                    }
                }
            )
        }
    }

    fun sendFriendRequest(username: String, onComplete: (Boolean) -> Unit = {}) {
        val trimmed = username.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Username cannot be empty") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }

            val result = sendFriendRequestUseCase(
                param = SendFriendRequestParam(username = trimmed)
            )

            result.fold(
                onSuccess = { data ->
                    _uiState.update { state ->
                        state.copy(
                            isActionLoading = false,
                            actionSuccessMessage = data.message.ifBlank { "Friend request sent to $trimmed" }
                        )
                    }
                    getRequestersList()
                    onComplete(true)
                },
                onFailure = { error ->
                    handleException(error, defaultMessage = "Failed to send friend request") { message, _ ->
                        _uiState.update { state ->
                            state.copy(
                                isActionLoading = false,
                                errorMessage = message
                            )
                        }
                    }
                    onComplete(false)
                }
            )
        }
    }

    fun deleteFriend(friendId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, activeActionFriendId = friendId, errorMessage = null) }

            val result = deleteFriendUseCase(
                param = DeleteFriendParam(friendId = friendId)
            )

            result.fold(
                onSuccess = { data ->
                    _uiState.update { state ->
                        state.copy(
                            isActionLoading = false,
                            activeActionFriendId = null,
                            friends = state.friends.filterNot { it.id == friendId },
                            actionSuccessMessage = data.message.ifBlank { "Friend removed" }
                        )
                    }
                    getFriendsList()
                },
                onFailure = { error ->
                    handleException(error, defaultMessage = "Failed to delete friend") { message, _ ->
                        _uiState.update { state ->
                            state.copy(
                                isActionLoading = false,
                                activeActionFriendId = null,
                                errorMessage = message
                            )
                        }
                    }
                }
            )
        }
    }

    fun getCallHistory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isHistoryLoading = true, errorMessage = null) }
            try {
                val result = getCallHistoryUseCase()
                result.fold(
                    onSuccess = { history ->
                        _uiState.update { state ->
                            state.copy(
                                isHistoryLoading = false,
                                callHistory = history
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        handleException(error, defaultMessage = "Failed to load call history") { message, _ ->
                            _uiState.update { state ->
                                state.copy(
                                    isHistoryLoading = false,
                                    errorMessage = message
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleException(e, defaultMessage = "Failed to load call history") { message, _ ->
                    _uiState.update { state ->
                        state.copy(
                            isHistoryLoading = false,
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

    fun clearActionSuccessMessage() {
        _uiState.update { it.copy(actionSuccessMessage = null) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val application = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                val cachedUser = application?.let {
                    AuthLocalDataSource.getInstance(it.applicationContext).getCachedUser()
                }
                return createViewModel(
                    currentUserId = cachedUser?.id,
                    currentUsername = cachedUser?.username,
                    currentFullName = cachedUser?.fullName
                ) as T
            }

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return createViewModel(null, null, null) as T
            }

            private fun createViewModel(
                currentUserId: String?,
                currentUsername: String?,
                currentFullName: String?
            ): ContactsViewModel {
                val apiService = RetrofitClient.contactsApiService
                val remoteDataSource = ContactsRemoteDataSourceImpl(apiService)
                val repository = ContactsRepositoryImpl(
                    remoteDataSource = remoteDataSource
                )
                return ContactsViewModel(
                    getFriendUseCase = GetFriendUseCase(repository),
                    sendFriendRequestUseCase = SendFriendRequestUseCase(repository),
                    acceptFriendUseCase = AcceptFriendUseCase(repository),
                    rejectFriendUseCase = RejectFriendUseCase(repository),
                    deleteFriendUseCase = DeleteFriendUseCase(repository),
                    getRequestersListUseCase = GetRequestersListUseCase(repository),
                    getCallHistoryUseCase = GetCallHistoryUseCase(repository),
                    currentUserId = currentUserId,
                    currentUsername = currentUsername,
                    currentFullName = currentFullName
                )
            }
        }
    }
}