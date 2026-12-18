package devblock.tech.lotus_connect_android.feature.contacts.presentation.model

import devblock.tech.lotus_connect_android.feature.contacts.domain.entities.CallLogEntity
import devblock.tech.lotus_connect_android.feature.contacts.domain.entities.Friend
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class GroupedCallHistory(
    val today: List<CallLogEntity> = emptyList(),
    val yesterday: List<CallLogEntity> = emptyList(),
    val older: List<CallLogEntity> = emptyList()
) {
    val isEmpty: Boolean
        get() = today.isEmpty() && yesterday.isEmpty() && older.isEmpty()
}

object CallHistoryUtils {

    private val isoFormats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX"
    )

    fun parseIsoTimestampMillis(raw: String?): Long? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        for (pattern in isoFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    if (pattern.endsWith("'Z'")) {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                }
                val date = sdf.parse(value)
                if (date != null) return date.time
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return null
    }

    fun groupByDay(
        logs: List<CallLogEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): GroupedCallHistory {
        val todayCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = todayCal.timeInMillis

        val yesterdayCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayStart = yesterdayCal.timeInMillis

        val today = mutableListOf<CallLogEntity>()
        val yesterday = mutableListOf<CallLogEntity>()
        val older = mutableListOf<CallLogEntity>()

        for (log in logs) {
            val timestamp = parseIsoTimestampMillis(log.createdAt)
            if (timestamp == null) {
                older.add(log)
                continue
            }
            when {
                timestamp >= todayStart -> today.add(log)
                timestamp >= yesterdayStart -> yesterday.add(log)
                else -> older.add(log)
            }
        }

        return GroupedCallHistory(
            today = today,
            yesterday = yesterday,
            older = older
        )
    }

    fun isOutgoing(log: CallLogEntity, currentUserId: String?): Boolean {
        return !currentUserId.isNullOrBlank() && log.hostId == currentUserId
    }

    fun resolvePeerFriend(
        log: CallLogEntity,
        friends: List<Friend>,
        currentUserId: String?
    ): Friend? {
        val outgoing = isOutgoing(log, currentUserId)
        val candidateId = if (outgoing) {
            log.peerId
        } else {
            log.hostId.takeIf { it.isNotBlank() } ?: log.peerId
        }
        if (!candidateId.isNullOrBlank()) {
            friends.firstOrNull { it.id == candidateId }?.let { return it }
        }
        val rawUsername = log.username?.trim().orEmpty()
        if (rawUsername.isNotEmpty()) {
            friends.firstOrNull { it.username.equals(rawUsername, ignoreCase = true) }?.let { return it }
        }
        return null
    }

    fun resolvePeerName(
        log: CallLogEntity,
        friends: List<Friend>,
        currentUserId: String?,
        currentUsername: String? = null,
        currentFullName: String? = null
    ): String {
        val outgoing = isOutgoing(log, currentUserId)
        val matchedFriend = resolvePeerFriend(log, friends, currentUserId)
        if (matchedFriend != null) {
            return matchedFriend.fullName.ifBlank { matchedFriend.username }
        }

        if (!outgoing) {
            val hostName = log.hostName?.trim().orEmpty()
            if (hostName.isNotEmpty()) return hostName

            val username = log.username?.trim().orEmpty()
            if (username.isNotEmpty()) return username

            if (log.hostId.isNotBlank()) {
                val shortId = if (log.hostId.length > 8) log.hostId.take(8) else log.hostId
                return "User $shortId"
            }
        } else {
            val peerId = log.peerId?.trim().orEmpty()
            if (peerId.isNotEmpty()) {
                val shortId = if (peerId.length > 8) peerId.take(8) else peerId
                return "User $shortId"
            }
            val hostName = log.hostName?.trim().orEmpty()
            if (hostName.isNotEmpty() && hostName != currentFullName && hostName != currentUsername) {
                return hostName
            }
            val username = log.username?.trim().orEmpty()
            if (username.isNotEmpty() && username != currentUsername) {
                return username
            }
        }

        return "Unknown user"
    }

    fun computeDurationSeconds(log: CallLogEntity): Int {
        if (log.duration != null && log.duration > 0) {
            return log.duration
        }
        val startMs = parseIsoTimestampMillis(log.createdAt) ?: return 0
        val endMs = parseIsoTimestampMillis(log.endedAt) ?: return 0
        return ((endMs - startMs) / 1000L).toInt().coerceAtLeast(0)
    }

    fun formatDuration(seconds: Int): String {
        if (seconds <= 0) return "Missed"
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return if (minutes > 0) {
            "${minutes}m ${remainingSeconds}s"
        } else {
            "${remainingSeconds}s"
        }
    }

    fun formatTime(
        createdAt: String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val millis = parseIsoTimestampMillis(createdAt) ?: return ""
        val sdf = SimpleDateFormat("h:mm a", Locale.US).apply {
            this.timeZone = timeZone
        }
        return sdf.format(Date(millis))
    }
}
