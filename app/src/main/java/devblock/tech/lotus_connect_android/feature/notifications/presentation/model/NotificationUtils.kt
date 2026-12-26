package devblock.tech.lotus_connect_android.feature.notifications.presentation.model

import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationEntity
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationKind
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class NotificationTimeGroups(
    val newItems: List<NotificationEntity> = emptyList(),
    val todayItems: List<NotificationEntity> = emptyList(),
    val earlierItems: List<NotificationEntity> = emptyList()
)

object NotificationUtils {

    private const val SIX_HOURS_MS = 6L * 60L * 60L * 1000L

    fun groupByTime(
        items: List<NotificationEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): NotificationTimeGroups {
        val startOfToday = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val newItems = mutableListOf<NotificationEntity>()
        val todayItems = mutableListOf<NotificationEntity>()
        val earlierItems = mutableListOf<NotificationEntity>()

        for (item in items) {
            val createdMs = parseIsoMillis(item.createdAt)
            if (createdMs == null) {
                if (!item.isRead) newItems.add(item) else earlierItems.add(item)
                continue
            }
            val isToday = createdMs >= startOfToday
            val isWithinLast6Hours = (nowMillis - createdMs) in 0..SIX_HOURS_MS

            when {
                !item.isRead && (isToday || isWithinLast6Hours) -> newItems.add(item)
                isToday -> todayItems.add(item)
                else -> earlierItems.add(item)
            }
        }

        return NotificationTimeGroups(
            newItems = newItems,
            todayItems = todayItems,
            earlierItems = earlierItems
        )
    }

    fun formatRelativeTime(
        isoTimestamp: String,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val createdMs = parseIsoMillis(isoTimestamp) ?: return "Just now"
        val diffMs = (nowMillis - createdMs).coerceAtLeast(0L)
        val diffMinutes = diffMs / 60_000L
        val diffHours = diffMinutes / 60L
        val diffDays = diffHours / 24L

        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val itemCal = Calendar.getInstance().apply { timeInMillis = createdMs }
        val yesterdayCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }

        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        val itemDate = Date(createdMs)

        return when {
            diffMs < 60_000L -> "Just now"
            diffMinutes < 60L -> "${diffMinutes}m"
            diffHours < 24L && isSameDay(nowCal, itemCal) -> "${diffHours}h"
            isSameDay(yesterdayCal, itemCal) -> "Yesterday at ${timeFormat.format(itemDate)}"
            diffDays < 7L -> {
                val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(itemDate)
                "$dayName at ${timeFormat.format(itemDate)}"
            }
            nowCal.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR) -> {
                val monthDay = SimpleDateFormat("MMM d", Locale.getDefault()).format(itemDate)
                "$monthDay at ${timeFormat.format(itemDate)}"
            }
            else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(itemDate)
        }
    }

    fun categoryLabel(kind: NotificationKind): String? = when (kind) {
        NotificationKind.MISSED_CALL -> "Missed call"
        NotificationKind.CALL -> "Call"
        NotificationKind.FRIEND_REQUEST -> "Friend request"
        NotificationKind.FRIEND_ACCEPT -> "Friends"
        NotificationKind.LIVESTREAM -> "Live"
        NotificationKind.CHAT -> "Message"
        NotificationKind.LIKE,
        NotificationKind.LOVE,
        NotificationKind.COMMENT,
        NotificationKind.MENTION,
        NotificationKind.POST,
        NotificationKind.STORY,
        NotificationKind.SYSTEM -> null
    }

    fun extractInitials(text: String): String {
        val cleaned = text.replace(Regex("""[^\p{L}\p{N}\s]"""), "").trim()
        if (cleaned.isEmpty()) return ""
        val parts = cleaned.split(Regex("""\s+""")).filter { it.isNotEmpty() }
        return if (parts.size >= 2) {
            "${parts[0][0]}${parts[1][0]}".uppercase(Locale.getDefault())
        } else {
            cleaned.take(1).uppercase(Locale.getDefault())
        }
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    internal fun parseIsoMillis(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val normalized = trimmed.replace(Regex("""(\.\d{3})\d+"""), "$1")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    if (pattern.endsWith("'Z'") || !pattern.contains("XXX")) {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                }
                val parsed = parser.parse(normalized)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next format
            }
        }
        return null
    }
}
