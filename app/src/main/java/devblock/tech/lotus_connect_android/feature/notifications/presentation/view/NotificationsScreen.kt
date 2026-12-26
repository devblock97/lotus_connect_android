package devblock.tech.lotus_connect_android.feature.notifications.presentation.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationEntity
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationFilter
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationKind
import devblock.tech.lotus_connect_android.feature.notifications.presentation.model.NotificationUtils
import devblock.tech.lotus_connect_android.feature.notifications.presentation.view_model.NotificationViewModel
import devblock.tech.lotus_connect_android.feature.notifications.presentation.view_model.NotificationsUiState
import devblock.tech.lotus_connect_android.feature.notifications.presentation.widgets.NotificationOptionsSheet
import devblock.tech.lotus_connect_android.feature.notifications.presentation.widgets.NotificationSkeletonList
import devblock.tech.lotus_connect_android.feature.notifications.presentation.widgets.NotificationTile
import devblock.tech.lotus_connect_android.feature.notifications.presentation.widgets.NotificationsHeaderMenuSheet
import devblock.tech.lotus_connect_android.ui.theme.LotusTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    modifier: Modifier = Modifier,
    viewModel: NotificationViewModel,
    onNavigateToHome: () -> Unit = {},
    onNavigateToChat: () -> Unit = {},
    onNavigateToContacts: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = LotusTheme.mode.isDark
    val extraColors = LotusTheme.extraColors
    val accentColor = if (isDark) MaterialTheme.colorScheme.primary else Color(0xFF1877F2)
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }

    var isSearching by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var optionsTarget by remember { mutableStateOf<NotificationEntity?>(null) }

    val filtered = remember(uiState.notifications, uiState.activeFilter, uiState.searchQuery) {
        uiState.filteredNotifications
    }
    val groups = remember(filtered) {
        NotificationUtils.groupByTime(filtered)
    }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearError()
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 2
        }.collect { isNearBottom ->
            if (isNearBottom) {
                viewModel.loadNextPage()
            }
        }
    }

    LaunchedEffect(isSearching) {
        if (isSearching) {
            searchFocusRequester.requestFocus()
        }
    }

    val handleRemoveNotification: (NotificationEntity) -> Unit = { notification ->
        val removed = viewModel.removeNotification(notification.id)
        if (removed != null) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = "Notification removed",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.restoreNotification(removed.first, removed.second)
                } else {
                    viewModel.commitDeleteNotification(
                        notificationId = removed.first.id,
                        fallback = removed.first,
                        fallbackIndex = removed.second
                    )
                }
            }
        }
    }

    val handleNotificationTap: (NotificationEntity) -> Unit = { notification ->
        if (!notification.isRead) {
            viewModel.readNotification(notification.id)
        }
        when (notification.kind) {
            NotificationKind.CHAT -> onNavigateToChat()
            NotificationKind.MISSED_CALL,
            NotificationKind.CALL,
            NotificationKind.FRIEND_REQUEST,
            NotificationKind.FRIEND_ACCEPT -> onNavigateToContacts()
            NotificationKind.LIKE,
            NotificationKind.LOVE,
            NotificationKind.COMMENT,
            NotificationKind.MENTION,
            NotificationKind.POST,
            NotificationKind.STORY,
            NotificationKind.LIVESTREAM -> onNavigateToHome()
            NotificationKind.SYSTEM -> Unit
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            NotificationsHeader(
                unreadCount = uiState.unreadCount,
                isSearching = isSearching,
                accentColor = accentColor,
                onMarkAllRead = { viewModel.readAllNotification() },
                onMoreClick = { showHeaderMenu = true },
                onToggleSearch = {
                    if (isSearching) {
                        isSearching = false
                        viewModel.setSearchQuery("")
                    } else {
                        isSearching = true
                    }
                }
            )

            // Expandable Inline Search Bar
            AnimatedVisibility(
                visible = isSearching,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = {
                        Text(
                            text = "Search notifications...",
                            fontSize = 14.sp,
                            color = extraColors.textSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = extraColors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.setSearchQuery("") },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = extraColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .focusRequester(searchFocusRequester)
                )
            }

            // Filter Pills Bar
            NotificationFilterPillsBar(
                activeFilter = uiState.activeFilter,
                unreadCount = uiState.unreadCount,
                requestsCount = uiState.requestCount,
                accentColor = accentColor,
                onSelectFilter = { viewModel.setFilter(it) }
            )

            HorizontalDivider(
                color = extraColors.dividerSubtle,
                thickness = 0.5.dp
            )

            // Main Content
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.refreshNotifications() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    uiState.isLoading && uiState.notifications.isEmpty() -> {
                        NotificationSkeletonList()
                    }

                    filtered.isEmpty() -> {
                        NotificationsEmptyState(
                            uiState = uiState,
                            onResetFilters = {
                                isSearching = false
                                viewModel.clearFilters()
                            }
                        )
                    }

                    else -> {
                        val showMarkAllOnNew = uiState.unreadCount > 0 && groups.newItems.isNotEmpty()
                        val showMarkAllOnToday =
                            uiState.unreadCount > 0 && groups.newItems.isEmpty() && groups.todayItems.isNotEmpty()
                        val showMarkAllOnEarlier =
                            uiState.unreadCount > 0 &&
                                groups.newItems.isEmpty() &&
                                groups.todayItems.isEmpty() &&
                                groups.earlierItems.isNotEmpty()

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            if (groups.newItems.isNotEmpty()) {
                                item(key = "header_new") {
                                    NotificationSectionHeader(
                                        title = "New",
                                        accentColor = accentColor,
                                        trailingText = if (showMarkAllOnNew) "Mark all as read" else null,
                                        onTrailingClick = if (showMarkAllOnNew) {
                                            { viewModel.readAllNotification() }
                                        } else null
                                    )
                                }
                                items(
                                    items = groups.newItems,
                                    key = { "new_${it.id}" }
                                ) { notification ->
                                    NotificationTile(
                                        notification = notification,
                                        onClick = { handleNotificationTap(notification) },
                                        onMoreClick = { optionsTarget = notification },
                                        onToggleRead = { viewModel.toggleReadStatus(notification.id) },
                                        onRemove = { handleRemoveNotification(notification) },
                                        onAcceptRequest = if (notification.kind == NotificationKind.FRIEND_REQUEST) {
                                            {
                                                if (!notification.isRead) viewModel.readNotification(notification.id)
                                                onNavigateToContacts()
                                            }
                                        } else null,
                                        onDeclineRequest = if (notification.kind == NotificationKind.FRIEND_REQUEST) {
                                            { handleRemoveNotification(notification) }
                                        } else null,
                                        onViewCalls = if (notification.kind == NotificationKind.MISSED_CALL) {
                                            {
                                                if (!notification.isRead) viewModel.readNotification(notification.id)
                                                onNavigateToContacts()
                                            }
                                        } else null
                                    )
                                }
                            }

                            if (groups.todayItems.isNotEmpty()) {
                                item(key = "header_today") {
                                    NotificationSectionHeader(
                                        title = "Today",
                                        accentColor = accentColor,
                                        trailingText = if (showMarkAllOnToday) "Mark all as read" else null,
                                        onTrailingClick = if (showMarkAllOnToday) {
                                            { viewModel.readAllNotification() }
                                        } else null
                                    )
                                }
                                items(
                                    items = groups.todayItems,
                                    key = { "today_${it.id}" }
                                ) { notification ->
                                    NotificationTile(
                                        notification = notification,
                                        onClick = { handleNotificationTap(notification) },
                                        onMoreClick = { optionsTarget = notification },
                                        onToggleRead = { viewModel.toggleReadStatus(notification.id) },
                                        onRemove = { handleRemoveNotification(notification) },
                                        onAcceptRequest = if (notification.kind == NotificationKind.FRIEND_REQUEST) {
                                            {
                                                if (!notification.isRead) viewModel.readNotification(notification.id)
                                                onNavigateToContacts()
                                            }
                                        } else null,
                                        onDeclineRequest = if (notification.kind == NotificationKind.FRIEND_REQUEST) {
                                            { handleRemoveNotification(notification) }
                                        } else null,
                                        onViewCalls = if (notification.kind == NotificationKind.MISSED_CALL) {
                                            {
                                                if (!notification.isRead) viewModel.readNotification(notification.id)
                                                onNavigateToContacts()
                                            }
                                        } else null
                                    )
                                }
                            }

                            if (groups.earlierItems.isNotEmpty()) {
                                item(key = "header_earlier") {
                                    NotificationSectionHeader(
                                        title = "Earlier",
                                        accentColor = accentColor,
                                        trailingText = if (showMarkAllOnEarlier) "Mark all as read" else null,
                                        onTrailingClick = if (showMarkAllOnEarlier) {
                                            { viewModel.readAllNotification() }
                                        } else null
                                    )
                                }
                                items(
                                    items = groups.earlierItems,
                                    key = { "earlier_${it.id}" }
                                ) { notification ->
                                    NotificationTile(
                                        notification = notification,
                                        onClick = { handleNotificationTap(notification) },
                                        onMoreClick = { optionsTarget = notification },
                                        onToggleRead = { viewModel.toggleReadStatus(notification.id) },
                                        onRemove = { handleRemoveNotification(notification) },
                                        onAcceptRequest = if (notification.kind == NotificationKind.FRIEND_REQUEST) {
                                            {
                                                if (!notification.isRead) viewModel.readNotification(notification.id)
                                                onNavigateToContacts()
                                            }
                                        } else null,
                                        onDeclineRequest = if (notification.kind == NotificationKind.FRIEND_REQUEST) {
                                            { handleRemoveNotification(notification) }
                                        } else null,
                                        onViewCalls = if (notification.kind == NotificationKind.MISSED_CALL) {
                                            {
                                                if (!notification.isRead) viewModel.readNotification(notification.id)
                                                onNavigateToContacts()
                                            }
                                        } else null
                                    )
                                }
                            }

                            if (uiState.isLoadingMore) {
                                item(key = "notifications_loading_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.dp,
                                            color = accentColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }

    // Per-item Options Sheet
    optionsTarget?.let { target ->
        NotificationOptionsSheet(
            notification = target,
            onToggleRead = { viewModel.toggleReadStatus(target.id) },
            onRemove = { handleRemoveNotification(target) },
            onOpenSettings = onNavigateToSettings,
            onDismiss = { optionsTarget = null }
        )
    }

    // Header Menu Sheet
    if (showHeaderMenu) {
        NotificationsHeaderMenuSheet(
            hasUnread = uiState.unreadCount > 0,
            hasNotifications = uiState.notifications.isNotEmpty(),
            onMarkAllRead = { viewModel.readAllNotification() },
            onRefresh = { viewModel.refreshNotifications() },
            onClearAll = { showClearAllDialog = true },
            onOpenSettings = onNavigateToSettings,
            onDismiss = { showHeaderMenu = false }
        )
    }

    // Clear All Confirmation Dialog
    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear all notifications?") },
            text = { Text("This will remove all notifications from your list. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        viewModel.deleteAllNotifications()
                    }
                ) {
                    Text("Clear all", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun NotificationsHeader(
    unreadCount: Int,
    isSearching: Boolean,
    accentColor: Color,
    onMarkAllRead: () -> Unit,
    onMoreClick: () -> Unit,
    onToggleSearch: () -> Unit
) {
    val buttonBg = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Notifications",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        if (unreadCount > 0) {
            HeaderCircleButton(
                icon = Icons.Filled.DoneAll,
                contentDescription = "Mark all as read",
                backgroundColor = buttonBg,
                iconTint = accentColor,
                onClick = onMarkAllRead
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        HeaderCircleButton(
            icon = Icons.Filled.MoreHoriz,
            contentDescription = "More options",
            backgroundColor = buttonBg,
            iconTint = MaterialTheme.colorScheme.onSurface,
            onClick = onMoreClick
        )
        Spacer(modifier = Modifier.width(8.dp))

        HeaderCircleButton(
            icon = if (isSearching) Icons.Filled.Close else Icons.Filled.Search,
            contentDescription = if (isSearching) "Close search" else "Search notifications",
            backgroundColor = if (isSearching) accentColor.copy(alpha = 0.18f) else buttonBg,
            iconTint = if (isSearching) accentColor else MaterialTheme.colorScheme.onSurface,
            onClick = onToggleSearch
        )
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    backgroundColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun NotificationFilterPillsBar(
    activeFilter: NotificationFilter,
    unreadCount: Int,
    requestsCount: Int,
    accentColor: Color,
    onSelectFilter: (NotificationFilter) -> Unit
) {
    val isDark = LotusTheme.mode.isDark
    val extraColors = LotusTheme.extraColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NotificationFilter.entries.forEach { filter ->
            val isSelected = activeFilter == filter
            val badgeCount = when (filter) {
                NotificationFilter.UNREAD -> unreadCount
                NotificationFilter.REQUESTS -> requestsCount
                else -> 0
            }

            val bgColor = if (isSelected) {
                accentColor.copy(alpha = if (isDark) 0.22f else 0.13f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
            }
            val fgColor = if (isSelected) accentColor else extraColors.textSecondary

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(bgColor)
                    .clickable { onSelectFilter(filter) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = filter.label,
                    fontSize = 13.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = fgColor,
                    maxLines = 1
                )
                if (badgeCount > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) accentColor else Color(0xFFE41E3F))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else "$badgeCount",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected && isDark) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                Color.White
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationSectionHeader(
    title: String,
    accentColor: Color,
    trailingText: String? = null,
    onTrailingClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (trailingText != null && onTrailingClick != null) {
            TextButton(
                onClick = onTrailingClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = trailingText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor
                )
            }
        }
    }
}

@Composable
private fun NotificationsEmptyState(
    uiState: NotificationsUiState,
    onResetFilters: () -> Unit
) {
    val extraColors = LotusTheme.extraColors
    val hasActiveFilter = uiState.activeFilter != NotificationFilter.ALL ||
        uiState.searchQuery.trim().isNotEmpty()

    val (icon, title, subtitle) = when {
        uiState.searchQuery.trim().isNotEmpty() -> Triple(
            Icons.Filled.Search,
            "No matching notifications",
            "No notifications matched \"${uiState.searchQuery.trim()}\". Try a different keyword."
        )
        uiState.activeFilter == NotificationFilter.UNREAD -> Triple(
            Icons.Filled.DoneAll,
            "No unread notifications",
            "You've read all your recent notifications."
        )
        uiState.activeFilter == NotificationFilter.REQUESTS -> Triple(
            Icons.Filled.PeopleOutline,
            "No friend request alerts",
            "New friend requests and confirmations will appear here."
        )
        uiState.activeFilter == NotificationFilter.CALLS_AND_CHATS -> Triple(
            Icons.AutoMirrored.Filled.PhoneCallback,
            "No call or chat alerts",
            "Missed calls and direct message alerts will show up here."
        )
        else -> Triple(
            Icons.Filled.NotificationsNone,
            "You're all caught up",
            "When friends react to your posts, leave comments, or call you, you will see it here."
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = extraColors.textSecondary,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = extraColors.textSecondary,
            textAlign = TextAlign.Center
        )
        if (hasActiveFilter) {
            Spacer(modifier = Modifier.height(18.dp))
            FilledTonalButton(
                onClick = onResetFilters,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("See all notifications", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
