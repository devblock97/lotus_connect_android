package devblock.tech.lotus_connect_android.feature.notifications

import com.google.gson.Gson
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationData
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationEntity
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationFilter
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationKind
import devblock.tech.lotus_connect_android.feature.notifications.presentation.model.NotificationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NotificationTest {

    @Test
    fun deserializesSnakeCaseAndCamelCaseAndHandlesNullData() {
        val gson = Gson()
        val json = """
            {
              "id": "n1",
              "user_id": "u1",
              "title": "Alice",
              "body": "liked your photo",
              "is_read": false,
              "created_at": "2026-12-26T10:00:00Z",
              "data": {
                "type": "like",
                "sender_name": "Alice Nguyen",
                "sender_avatar": "https://example.com/alice.jpg",
                "post_id": "p1",
                "thumbnail_url": "https://example.com/thumb.jpg"
              }
            }
        """.trimIndent()
        val entity = gson.fromJson(json, NotificationEntity::class.java)
        assertEquals("n1", entity.id)
        assertEquals("u1", entity.userId)
        assertFalse(entity.isRead)
        assertEquals(NotificationKind.LIKE, entity.kind)
        assertEquals("Alice Nguyen", entity.actorName)
        assertEquals("https://example.com/alice.jpg", entity.actorAvatarUrl)
        assertEquals("p1", entity.postId)
        assertEquals("https://example.com/thumb.jpg", entity.previewImageUrl)

        val minimalJson = """{"id":"n2","title":"System","body":"Welcome"}"""
        val minimal = gson.fromJson(minimalJson, NotificationEntity::class.java)
        assertNull(minimal.data)
        assertEquals(NotificationKind.SYSTEM, minimal.kind)
    }

    @Test
    fun resolvesNotificationKindAndMatchesFilters() {
        val missedCall = NotificationEntity(
            id = "1",
            title = "Bob",
            body = "Missed voice call",
            isRead = false,
            data = NotificationData(type = "missed_call")
        )
        val friendReq = NotificationEntity(
            id = "2",
            title = "Carol",
            body = "sent you a friend request",
            isRead = true,
            data = NotificationData(type = "friend_request")
        )
        val comment = NotificationEntity(
            id = "3",
            title = "Dan",
            body = "commented on your post",
            isRead = false,
            data = NotificationData(type = "comment")
        )

        assertEquals(NotificationKind.MISSED_CALL, missedCall.kind)
        assertTrue(missedCall.matchesFilter(NotificationFilter.ALL))
        assertTrue(missedCall.matchesFilter(NotificationFilter.UNREAD))
        assertTrue(missedCall.matchesFilter(NotificationFilter.CALLS_AND_CHATS))
        assertFalse(missedCall.matchesFilter(NotificationFilter.SOCIAL))

        assertEquals(NotificationKind.FRIEND_REQUEST, friendReq.kind)
        assertTrue(friendReq.matchesFilter(NotificationFilter.REQUESTS))
        assertFalse(friendReq.matchesFilter(NotificationFilter.UNREAD))

        assertEquals(NotificationKind.COMMENT, comment.kind)
        assertTrue(comment.matchesFilter(NotificationFilter.SOCIAL))
        assertFalse(comment.matchesFilter(NotificationFilter.REQUESTS))
    }

    @Test
    fun groupByTime_splitsNewTodayAndEarlier() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 26, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMs = nowCal.timeInMillis

        val twoHoursAgo = formatUtc(nowMs - 2L * 3600_000L)
        val threeHoursAgo = formatUtc(nowMs - 3L * 3600_000L)
        val twoDaysAgo = formatUtc(nowMs - 48L * 3600_000L)

        val unreadRecent = NotificationEntity(id = "new1", createdAt = twoHoursAgo, isRead = false)
        val readToday = NotificationEntity(id = "today1", createdAt = threeHoursAgo, isRead = true)
        val oldRead = NotificationEntity(id = "old1", createdAt = twoDaysAgo, isRead = true)

        val groups = NotificationUtils.groupByTime(
            items = listOf(unreadRecent, readToday, oldRead),
            nowMillis = nowMs
        )

        assertEquals(listOf("new1"), groups.newItems.map { it.id })
        assertEquals(listOf("today1"), groups.todayItems.map { it.id })
        assertEquals(listOf("old1"), groups.earlierItems.map { it.id })
    }

    @Test
    fun extractInitials_andFormatRelativeTime_workCleanly() {
        assertEquals("AN", NotificationUtils.extractInitials("Alice Nguyen"))
        assertEquals("B", NotificationUtils.extractInitials("Bob"))
        assertEquals("", NotificationUtils.extractInitials("!!!"))

        val nowMs = NotificationUtils.parseIsoMillis("2026-12-26T12:00:00Z")!!
        assertEquals("Just now", NotificationUtils.formatRelativeTime("2026-12-26T11:59:30Z", nowMs))
        assertEquals("15m", NotificationUtils.formatRelativeTime("2026-12-26T11:45:00Z", nowMs))
        assertEquals("3h", NotificationUtils.formatRelativeTime("2026-12-26T09:00:00Z", nowMs))
    }

    private fun formatUtc(millis: Long): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        return sdf.format(java.util.Date(millis))
    }
}
