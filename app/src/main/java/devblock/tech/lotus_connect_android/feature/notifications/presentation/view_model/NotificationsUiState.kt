package devblock.tech.lotus_connect_android.feature.notifications.presentation.view_model

import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationEntity
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationFilter

data class NotificationsUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val notifications: List<NotificationEntity> = emptyList(),
    val activeFilter: NotificationFilter = NotificationFilter.ALL,
    val searchQuery: String = "",
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val nextCursor: String? = null,
    val hasMore: Boolean = false
) {
    val unreadCount: Int
        get() = notifications.count { !it.isRead }

    val requestCount: Int
        get() = notifications.count { it.matchesFilter(NotificationFilter.REQUESTS) && !it.isRead }

    val filteredNotifications: List<NotificationEntity>
        get() {
            val normalizedQuery = searchQuery.trim().lowercase()
            return notifications.filter { notification ->
                if (!notification.matchesFilter(activeFilter)) return@filter false
                if (normalizedQuery.isEmpty()) return@filter true
                notification.title.lowercase().contains(normalizedQuery) ||
                    notification.body.lowercase().contains(normalizedQuery) ||
                    (notification.actorName?.lowercase()?.contains(normalizedQuery) == true)
            }
        }
}
