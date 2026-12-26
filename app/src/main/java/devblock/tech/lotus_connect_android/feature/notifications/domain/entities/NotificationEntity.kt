package devblock.tech.lotus_connect_android.feature.notifications.domain.entities

import com.google.gson.annotations.SerializedName

/**
 * Semantic notification categories matching Flutter's `NotificationKind`.
 */
enum class NotificationKind {
    LIKE,
    LOVE,
    COMMENT,
    MENTION,
    FRIEND_REQUEST,
    FRIEND_ACCEPT,
    MISSED_CALL,
    CALL,
    CHAT,
    LIVESTREAM,
    POST,
    STORY,
    SYSTEM
}

/**
 * Top-level filter pills on the Notifications screen matching Flutter's `NotificationFilter`.
 */
enum class NotificationFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    SOCIAL("Activity"),
    REQUESTS("Requests"),
    CALLS_AND_CHATS("Calls & Chats")
}

data class NotificationEntity(
    val id: String = "",
    @SerializedName("userId", alternate = ["user_id"]) val userId: String = "",
    val title: String = "",
    val body: String = "",
    @SerializedName("avatarUrl", alternate = ["avatar_url"]) val avatarUrl: String? = null,
    @SerializedName("createdAt", alternate = ["created_at"]) val createdAt: String = "",
    @SerializedName("isRead", alternate = ["is_read"]) val isRead: Boolean = false,
    val data: NotificationData? = null
) {
    /**
     * Resolves semantic [NotificationKind] from payload type/event or fallback title/body text.
     */
    val kind: NotificationKind
        get() {
            val rawType = (data?.type ?: data?.event).orEmpty().lowercase()
            val combinedText = "$title $body".lowercase()

            return when {
                rawType.contains("missed_call") ||
                    rawType == "missedcall" ||
                    combinedText.contains("missed call") ||
                    combinedText.contains("missed voice call") ||
                    combinedText.contains("missed video call") -> NotificationKind.MISSED_CALL

                rawType.contains("call") -> NotificationKind.CALL

                rawType == "friend_request" ||
                    rawType == "friendrequest" ||
                    combinedText.contains("friend request") ||
                    combinedText.contains("sent you a request") -> NotificationKind.FRIEND_REQUEST

                rawType == "friend_accept" ||
                    rawType == "friendaccept" ||
                    combinedText.contains("accepted your friend request") ||
                    combinedText.contains("are now friends") -> NotificationKind.FRIEND_ACCEPT

                rawType == "love" || rawType == "heart" -> NotificationKind.LOVE

                rawType.contains("like") ||
                    rawType.contains("reaction") ||
                    combinedText.contains("liked your") ||
                    combinedText.contains("reacted to your") -> NotificationKind.LIKE

                rawType.contains("mention") ||
                    rawType.contains("tag") ||
                    combinedText.contains("mentioned you") ||
                    combinedText.contains("tagged you") -> NotificationKind.MENTION

                rawType.contains("comment") ||
                    rawType.contains("reply") ||
                    combinedText.contains("commented on") ||
                    combinedText.contains("replied to") -> NotificationKind.COMMENT

                rawType.contains("live") ||
                    rawType.contains("stream") ||
                    combinedText.contains("is live") ||
                    combinedText.contains("started a live") -> NotificationKind.LIVESTREAM

                rawType.contains("story") -> NotificationKind.STORY
                rawType.contains("post") -> NotificationKind.POST

                rawType.contains("chat") ||
                    rawType.contains("message") ||
                    combinedText.contains("sent you a message") ||
                    combinedText.contains("new message") -> NotificationKind.CHAT

                else -> NotificationKind.SYSTEM
            }
        }

    /**
     * Checks whether this notification matches the given [filter].
     */
    fun matchesFilter(filter: NotificationFilter): Boolean = when (filter) {
        NotificationFilter.ALL -> true
        NotificationFilter.UNREAD -> !isRead
        NotificationFilter.SOCIAL -> kind == NotificationKind.LIKE ||
            kind == NotificationKind.LOVE ||
            kind == NotificationKind.COMMENT ||
            kind == NotificationKind.MENTION ||
            kind == NotificationKind.POST ||
            kind == NotificationKind.STORY ||
            kind == NotificationKind.LIVESTREAM
        NotificationFilter.REQUESTS -> kind == NotificationKind.FRIEND_REQUEST ||
            kind == NotificationKind.FRIEND_ACCEPT
        NotificationFilter.CALLS_AND_CHATS -> kind == NotificationKind.MISSED_CALL ||
            kind == NotificationKind.CALL ||
            kind == NotificationKind.CHAT
    }

    val actorName: String?
        get() = listOfNotNull(
            data?.senderName,
            data?.actorName,
            data?.callerName,
            data?.fullName,
            data?.username
        ).firstOrNull { it.isNotBlank() }?.trim()

    val actorAvatarUrl: String?
        get() = listOfNotNull(
            data?.senderAvatar,
            data?.actorAvatar,
            data?.avatarUrl,
            data?.userAvatar,
            avatarUrl
        ).firstOrNull { it.isNotBlank() }?.trim()

    val actorId: String?
        get() = listOfNotNull(
            data?.senderId,
            data?.actorId,
            data?.callerId,
            data?.fromUserId
        ).firstOrNull { it.isNotBlank() }?.trim()

    val conversationId: String?
        get() = data?.conversationId?.takeIf { it.isNotBlank() }?.trim()

    val postId: String?
        get() = data?.postId?.takeIf { it.isNotBlank() }?.trim()

    val previewImageUrl: String?
        get() = listOfNotNull(
            data?.thumbnailUrl,
            data?.imageUrl,
            data?.mediaUrl
        ).firstOrNull { it.isNotBlank() }?.trim()
}

data class NotificationData(
    @SerializedName("callId", alternate = ["call_id"]) val callId: String? = null,
    @SerializedName("conversationId", alternate = ["conversation_id"]) val conversationId: String? = null,
    @SerializedName("callerId", alternate = ["caller_id"]) val callerId: String? = null,
    @SerializedName("messageId", alternate = ["message_id"]) val messageId: String? = null,
    val type: String? = null,
    val event: String? = null,
    @SerializedName("senderId", alternate = ["sender_id"]) val senderId: String? = null,
    @SerializedName("actorId", alternate = ["actor_id"]) val actorId: String? = null,
    @SerializedName("fromUserId", alternate = ["from_user_id"]) val fromUserId: String? = null,
    @SerializedName("senderName", alternate = ["sender_name"]) val senderName: String? = null,
    @SerializedName("actorName", alternate = ["actor_name"]) val actorName: String? = null,
    @SerializedName("callerName", alternate = ["caller_name"]) val callerName: String? = null,
    @SerializedName("fullName", alternate = ["full_name"]) val fullName: String? = null,
    val username: String? = null,
    @SerializedName("senderAvatar", alternate = ["sender_avatar"]) val senderAvatar: String? = null,
    @SerializedName("actorAvatar", alternate = ["actor_avatar"]) val actorAvatar: String? = null,
    @SerializedName("avatarUrl", alternate = ["avatar_url"]) val avatarUrl: String? = null,
    @SerializedName("userAvatar", alternate = ["user_avatar"]) val userAvatar: String? = null,
    @SerializedName("postId", alternate = ["post_id"]) val postId: String? = null,
    @SerializedName("thumbnailUrl", alternate = ["thumbnail_url"]) val thumbnailUrl: String? = null,
    @SerializedName("imageUrl", alternate = ["image_url"]) val imageUrl: String? = null,
    @SerializedName("mediaUrl", alternate = ["media_url"]) val mediaUrl: String? = null
)
