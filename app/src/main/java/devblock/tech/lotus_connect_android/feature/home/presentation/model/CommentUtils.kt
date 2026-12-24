package devblock.tech.lotus_connect_android.feature.home.presentation.model

import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentSortOrder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object CommentUtils {

    fun sortComments(
        comments: List<CommentEntity>,
        sortOrder: CommentSortOrder
    ): List<CommentEntity> {
        return comments.sortedWith(
            compareByDescending<CommentEntity> { it.isPinned }
                .thenComparator { a, b ->
                    when (sortOrder) {
                        CommentSortOrder.POPULAR -> b.likeCount.compareTo(a.likeCount)
                        CommentSortOrder.NEWEST -> compareTimestampsDesc(a.createdAt, b.createdAt)
                        CommentSortOrder.OLDEST -> compareTimestampsAsc(a.createdAt, b.createdAt)
                    }
                }
        )
    }

    fun updateCommentInTree(
        list: List<CommentEntity>,
        targetId: String,
        updater: (CommentEntity) -> CommentEntity
    ): List<CommentEntity> {
        return list.map { comment ->
            if (comment.id == targetId) {
                updater(comment)
            } else if (comment.replies.isNotEmpty()) {
                val updatedReplies = comment.replies.map { reply ->
                    if (reply.id == targetId) updater(reply) else reply
                }
                if (updatedReplies != comment.replies) {
                    comment.copy(replies = updatedReplies)
                } else {
                    comment
                }
            } else {
                comment
            }
        }
    }

    fun removeCommentFromTree(
        list: List<CommentEntity>,
        commentId: String,
        parentId: String? = null
    ): List<CommentEntity> {
        if (!parentId.isNullOrBlank()) {
            return updateCommentInTree(list, parentId) { parent ->
                val newReplies = parent.replies.filterNot { it.id == commentId }
                val newCount = (parent.replyCount - 1).coerceAtLeast(newReplies.size)
                parent.copy(
                    replies = newReplies,
                    replyCount = newCount
                )
            }
        }
        return list.filterNot { it.id == commentId }
    }

    fun findCommentInTree(
        list: List<CommentEntity>,
        commentId: String
    ): CommentEntity? {
        for (comment in list) {
            if (comment.id == commentId) return comment
            for (reply in comment.replies) {
                if (reply.id == commentId) return reply
            }
        }
        return null
    }

    fun isEdited(createdAt: String, updatedAt: String?): Boolean {
        if (updatedAt.isNullOrBlank() || updatedAt == createdAt) return false
        val createdMs = parseIsoMillis(createdAt) ?: return false
        val updatedMs = parseIsoMillis(updatedAt) ?: return false
        return abs(updatedMs - createdMs) >= 60_000L
    }

    fun formatTimeAgo(isoTimestamp: String, nowMillis: Long = System.currentTimeMillis()): String {
        val createdMs = parseIsoMillis(isoTimestamp) ?: return "now"
        val diffSeconds = ((nowMillis - createdMs) / 1000L).coerceAtLeast(0L)
        val diffMinutes = diffSeconds / 60L
        val diffHours = diffMinutes / 60L
        val diffDays = diffHours / 24L

        return when {
            diffDays >= 365L -> "${diffDays / 365L}y"
            diffDays >= 30L -> "${diffDays / 30L}mo"
            diffDays >= 7L -> "${diffDays / 7L}w"
            diffDays >= 1L -> "${diffDays}d"
            diffHours >= 1L -> "${diffHours}h"
            diffMinutes >= 1L -> "${diffMinutes}m"
            else -> "now"
        }
    }

    fun currentIsoUtc(nowMillis: Long = System.currentTimeMillis()): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return format.format(nowMillis)
    }

    internal fun parseIsoMillis(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
        // Normalize fractional seconds longer than 3 digits (e.g., microseconds from Go/Postgres)
        val normalized = trimmed.replace(Regex("""(\.\d{3})\d+"""), "$1")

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

    private fun compareTimestampsDesc(a: String, b: String): Int {
        val aMs = parseIsoMillis(a)
        val bMs = parseIsoMillis(b)
        if (aMs != null && bMs != null) return bMs.compareTo(aMs)
        return b.compareTo(a)
    }

    private fun compareTimestampsAsc(a: String, b: String): Int {
        val aMs = parseIsoMillis(a)
        val bMs = parseIsoMillis(b)
        if (aMs != null && bMs != null) return aMs.compareTo(bMs)
        return a.compareTo(b)
    }
}
