package devblock.tech.lotus_connect_android.feature.contacts.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import devblock.tech.lotus_connect_android.core.theme.AppColor
import devblock.tech.lotus_connect_android.core.utils.resolveMediaUrl
import devblock.tech.lotus_connect_android.feature.contacts.domain.entities.CallLogEntity
import devblock.tech.lotus_connect_android.feature.contacts.domain.entities.Friend
import devblock.tech.lotus_connect_android.feature.contacts.presentation.model.CallHistoryUtils

@Composable
fun HistoryCard(
    log: CallLogEntity,
    friends: List<Friend>,
    currentUserId: String?,
    currentUsername: String?,
    currentFullName: String?,
    onCallClick: (peerName: String, isVideo: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val peerFriend = remember(log, friends, currentUserId) {
        CallHistoryUtils.resolvePeerFriend(log, friends, currentUserId)
    }
    val peerName = remember(log, friends, currentUserId, currentUsername, currentFullName) {
        CallHistoryUtils.resolvePeerName(
            log = log,
            friends = friends,
            currentUserId = currentUserId,
            currentUsername = currentUsername,
            currentFullName = currentFullName
        )
    }
    val resolvedAvatar = remember(peerFriend?.avatarUrl) {
        resolveMediaUrl(peerFriend?.avatarUrl)
    }
    val initials = peerName.take(1).uppercase().ifEmpty { "?" }

    val isMissed = log.isMissed
    val isOutgoing = CallHistoryUtils.isOutgoing(log, currentUserId)
    val durationSeconds = remember(log) { CallHistoryUtils.computeDurationSeconds(log) }
    val durationText = remember(durationSeconds) { CallHistoryUtils.formatDuration(durationSeconds) }
    val timeText = remember(log.createdAt) { CallHistoryUtils.formatTime(log.createdAt) }

    val badgeIcon = when {
        isMissed -> Icons.Filled.Close
        isOutgoing -> Icons.Filled.ArrowUpward
        else -> Icons.Filled.ArrowDownward
    }
    val badgeColor = when {
        isMissed -> AppColor.ErrorRed
        isOutgoing -> AppColor.BrandBlue
        else -> AppColor.SuccessGreen
    }

    val cardColor = MaterialTheme.colorScheme.surface

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(46.dp)) {
                if (!resolvedAvatar.isNullOrBlank()) {
                    AsyncImage(
                        model = resolvedAvatar,
                        contentDescription = peerName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isMissed) AppColor.ErrorRed.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = if (isMissed) AppColor.ErrorRed
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .border(2.dp, cardColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = peerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                val subtitleColor = if (isMissed) {
                    AppColor.ErrorRed
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (log.isVideo) Icons.Outlined.Videocam else Icons.Outlined.Phone,
                        contentDescription = null,
                        tint = subtitleColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (log.isVideo) "Video call" else "Voice call",
                        color = subtitleColor,
                        fontSize = 12.5.sp
                    )
                    if (isMissed || durationSeconds > 0) {
                        Text(
                            text = " • $durationText",
                            color = subtitleColor,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }

            if (timeText.isNotEmpty()) {
                Text(
                    text = timeText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.width(10.dp))
            }

            IconButton(
                onClick = { onCallClick(peerName, log.isVideo) },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            ) {
                Icon(
                    imageVector = if (log.isVideo) Icons.Rounded.Videocam else Icons.Rounded.Phone,
                    contentDescription = if (log.isVideo) "Video call" else "Voice call",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
