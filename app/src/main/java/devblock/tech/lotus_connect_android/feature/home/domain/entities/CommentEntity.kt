package devblock.tech.lotus_connect_android.feature.home.domain.entities

import com.google.gson.annotations.SerializedName

/**
 * Available sorting modes for comments corresponding to backend CommentQuery.
 */
enum class CommentSortOrder(
    val queryValue: String,
    val label: String
) {
    POPULAR(queryValue = "popular", label = "Top comments"),
    NEWEST(queryValue = "newest", label = "Newest first"),
    OLDEST(queryValue = "oldest", label = "Oldest first")
}

/**
 * Domain/UI model representing a comment or reply on a post.
 */
data class CommentEntity(
    val id: String = "",
    @SerializedName("postId", alternate = ["post_id"]) val postId: String = "",
    val author: Author = Author(id = "", username = "user", fullName = "", avatarUrl = null),
    @SerializedName("parentCommentId", alternate = ["parent_comment_id"]) val parentCommentId: String? = null,
    val content: String = "",
    @SerializedName("mediaUrl", alternate = ["media_url"]) val mediaUrl: String? = null,
    @SerializedName("likeCount", alternate = ["like_count"]) val likeCount: Int = 0,
    @SerializedName("replyCount", alternate = ["reply_count"]) val replyCount: Int = 0,
    @SerializedName("isPinned", alternate = ["is_pinned"]) val isPinned: Boolean = false,
    @SerializedName("pinnedAt", alternate = ["pinned_at"]) val pinnedAt: String? = null,
    @SerializedName("userHasLiked", alternate = ["user_has_liked"]) val userHasLiked: Boolean = false,
    @SerializedName("userReaction", alternate = ["user_reaction"]) val userReaction: String? = null,
    @SerializedName("createdAt", alternate = ["created_at"]) val createdAt: String = "",
    @SerializedName("updatedAt", alternate = ["updated_at"]) val updatedAt: String? = null,
    val replies: List<CommentEntity> = emptyList(),
    @Transient val isRepliesExpanded: Boolean = false,
    @Transient val isLoadingReplies: Boolean = false,
    @Transient val isOptimistic: Boolean = false
) {
    val isRoot: Boolean
        get() = parentCommentId.isNullOrBlank()

    val hasReplies: Boolean
        get() = replyCount > 0 || replies.isNotEmpty()

    val hasMedia: Boolean
        get() = !mediaUrl.isNullOrBlank()
}

data class CreateCommentRequest(
    val content: String,
    @SerializedName("parentCommentId") val parentCommentId: String? = null,
    @SerializedName("parent_comment_id") val parentCommentIdSnake: String? = null,
    @SerializedName("mediaUrl") val mediaUrl: String? = null,
    @SerializedName("media_url") val mediaUrlSnake: String? = null
)

data class UpdateCommentRequest(
    val content: String,
    @SerializedName("mediaUrl") val mediaUrl: String? = null,
    @SerializedName("media_url") val mediaUrlSnake: String? = null
)

data class ReactToCommentRequest(
    val reaction: String = "like"
)
