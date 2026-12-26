package devblock.tech.lotus_connect_android.feature.notifications.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.HideSource
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationEntity
import devblock.tech.lotus_connect_android.ui.theme.LotusTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationOptionsSheet(
    notification: NotificationEntity,
    onToggleRead: () -> Unit,
    onRemove: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val extraColors = LotusTheme.extraColors
    val displayTitle = notification.title.trim()
    val displayBody = notification.body.trim()
    val summary = when {
        displayTitle.isNotEmpty() && displayBody.isNotEmpty() -> "$displayTitle • $displayBody"
        displayTitle.isNotEmpty() -> displayTitle
        else -> displayBody
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = extraColors.surfaceSheet,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = extraColors.textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(
                    color = extraColors.dividerSubtle,
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            SheetOptionTile(
                icon = if (notification.isRead) Icons.Filled.MarkChatUnread else Icons.Filled.CheckCircleOutline,
                title = if (notification.isRead) "Mark as unread" else "Mark as read",
                subtitle = if (notification.isRead) {
                    "Keep this notification highlighted as new"
                } else {
                    "Clear the unread indicator for this notification"
                },
                onClick = {
                    onDismiss()
                    onToggleRead()
                }
            )
            SheetOptionTile(
                icon = Icons.Filled.HideSource,
                title = "Remove this notification",
                subtitle = "Hide this alert from your notifications list",
                onClick = {
                    onDismiss()
                    onRemove()
                }
            )
            SheetOptionTile(
                icon = Icons.Filled.Tune,
                title = "Notification settings",
                subtitle = "Manage push and in-app alert preferences",
                onClick = {
                    onDismiss()
                    onOpenSettings()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsHeaderMenuSheet(
    hasUnread: Boolean,
    hasNotifications: Boolean,
    onMarkAllRead: () -> Unit,
    onRefresh: () -> Unit,
    onClearAll: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val extraColors = LotusTheme.extraColors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = extraColors.surfaceSheet,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            if (hasUnread) {
                SheetOptionTile(
                    icon = Icons.Filled.DoneAll,
                    title = "Mark all as read",
                    subtitle = "Clear unread badges across all notifications",
                    onClick = {
                        onDismiss()
                        onMarkAllRead()
                    }
                )
            }
            SheetOptionTile(
                icon = Icons.Filled.Refresh,
                title = "Refresh notifications",
                subtitle = "Fetch the latest activity from Lotus Connect",
                onClick = {
                    onDismiss()
                    onRefresh()
                }
            )
            if (hasNotifications) {
                SheetOptionTile(
                    icon = Icons.Filled.DeleteSweep,
                    title = "Clear all notifications",
                    subtitle = "Remove all notifications from your list",
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = {
                        onDismiss()
                        onClearAll()
                    }
                )
            }
            SheetOptionTile(
                icon = Icons.Filled.Settings,
                title = "Notification settings",
                subtitle = "Choose what alerts you receive",
                onClick = {
                    onDismiss()
                    onOpenSettings()
                }
            )
        }
    }
}

@Composable
private fun SheetOptionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    val extraColors = LotusTheme.extraColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                color = extraColors.textSecondary
            )
        }
    }
}
