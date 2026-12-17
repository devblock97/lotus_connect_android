package devblock.tech.lotus_connect_android.feature.home.domain.entities

import com.google.gson.annotations.SerializedName


data class PostEntity(
    val id: String,
    val author: Author,
    val content: String,
    @SerializedName("mediaItems") val mediaItems: List<MediaEntity> = emptyList(),
    val visibility: String,
    @SerializedName("likeCount") val likeCount: Int = 0,
    @SerializedName("commentCount") val commentCount: Int = 0,
    @SerializedName("userHasLiked") val userHasLiked: Boolean = false,
    @SerializedName("userReaction") val userReaction: String? = null,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("updatedAt") val updatedAt: String,
)

data class PostReactionDetail(
    val id: String,
    @SerializedName("postId") val postId: String,
    val user: Author,
    val reaction: String,
    @SerializedName("createdAt") val createdAt: String
)

data class ReactToPostRequest(
    val reaction: String = "like"
)

data class RemovePostReactionResponse(
    val success: Boolean = true,
    val message: String = ""
)

data class Author(
    val id: String,
    val username: String,
    @SerializedName("fullName") val fullName: String,
    @SerializedName("avatarUrl") val avatarUrl: String?,
)

data class MediaEntity(
    val url: String,
    @SerializedName("thumbnailUrl", alternate = ["thumbnail_url"]) val thumbnailUrl: String? = null,
    @SerializedName("fileName", alternate = ["file_name"]) val fileName: String? = null,
    @SerializedName("fileSize", alternate = ["file_size"]) val fileSize: Long? = null,
    @SerializedName("mimeType", alternate = ["mime_type"]) val mimeType: String? = null,
    @SerializedName("duration") val duration: Int? = null,
    @SerializedName("width") val width: Int? = null,
    @SerializedName("height") val height: Int? = null,
) {
    val isVideo: Boolean
        get() {
            val mime = mimeType?.lowercase().orEmpty()
            if (mime.startsWith("video/") ||
                mime == "application/x-mpegurl" ||
                mime == "application/vnd.apple.mpegurl"
            ) {
                return true
            }
            val cleanPath = url.substringBefore('?').substringBefore('#').lowercase()
            return cleanPath.endsWith(".mp4") ||
                cleanPath.endsWith(".mov") ||
                cleanPath.endsWith(".m4v") ||
                cleanPath.endsWith(".webm") ||
                cleanPath.endsWith(".avi") ||
                cleanPath.endsWith(".mkv") ||
                cleanPath.endsWith(".3gp") ||
                cleanPath.endsWith(".m3u8") ||
                (duration != null && duration > 0)
        }

    val aspectRatio: Float
        get() {
            val w = width
            val h = height
            if (w != null && h != null && w > 0 && h > 0) {
                return (w.toFloat() / h.toFloat()).coerceIn(0.8f, 1.91f)
            }
            return 1f
        }
}