package devblock.tech.lotus_connect_android.feature.home.data.datasources

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.reflect.TypeToken
import devblock.tech.lotus_connect_android.feature.home.data.service.FeedService
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CreateCommentRequest
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail
import devblock.tech.lotus_connect_android.feature.home.domain.entities.ReactToCommentRequest
import devblock.tech.lotus_connect_android.feature.home.domain.entities.ReactToPostRequest
import devblock.tech.lotus_connect_android.feature.home.domain.entities.UpdateCommentRequest
import retrofit2.HttpException

interface FeedRemoteDataSource {
    suspend fun getFeed(): List<PostEntity>
    suspend fun addPostReaction(postId: String, reaction: String): PostReactionDetail
    suspend fun removePostReaction(postId: String): Boolean
    suspend fun getPostReactions(postId: String): List<PostReactionDetail>

    suspend fun getComments(
        postId: String,
        cursor: String? = null,
        limit: Int? = null,
        sort: String? = null
    ): List<CommentEntity>

    suspend fun createComment(
        postId: String,
        content: String,
        parentCommentId: String? = null,
        mediaUrl: String? = null
    ): CommentEntity

    suspend fun getCommentReplies(
        postId: String,
        commentId: String,
        cursor: String? = null,
        limit: Int? = null
    ): List<CommentEntity>

    suspend fun updateComment(
        postId: String,
        commentId: String,
        content: String,
        mediaUrl: String? = null
    ): CommentEntity

    suspend fun deleteComment(postId: String, commentId: String): Boolean

    suspend fun addCommentReaction(
        postId: String,
        commentId: String,
        reaction: String = "like"
    )

    suspend fun removeCommentReaction(postId: String, commentId: String)

    suspend fun pinComment(postId: String, commentId: String)

    suspend fun unpinComment(postId: String, commentId: String)
}

class FeedRemoteDataSourceImpl(
    private val feedService: FeedService,
    private val gson: Gson = Gson()
) : FeedRemoteDataSource {

    override suspend fun getFeed(): List<PostEntity> {
        val response = feedService.getFeed()
        if (response.isSuccessful && response.body() != null) {
            return response.body()!!
        }
        if (!response.isSuccessful) {
            throw HttpException(response)
        }
        throw Exception("Failed to get feed: empty response body")
    }

    override suspend fun addPostReaction(postId: String, reaction: String): PostReactionDetail {
        val response = feedService.addPostReaction(
            postId = postId,
            request = ReactToPostRequest(reaction = reaction)
        )
        if (response.isSuccessful && response.body() != null) {
            return response.body()!!
        }
        if (!response.isSuccessful) {
            throw HttpException(response)
        }
        throw Exception("Failed to react to post: empty response body")
    }

    override suspend fun removePostReaction(postId: String): Boolean {
        val response = feedService.removePostReaction(postId = postId)
        if (response.isSuccessful) {
            return response.body()?.success ?: true
        }
        throw HttpException(response)
    }

    override suspend fun getPostReactions(postId: String): List<PostReactionDetail> {
        val response = feedService.getPostReactions(postId = postId)
        if (response.isSuccessful && response.body() != null) {
            return response.body()!!
        }
        if (!response.isSuccessful) {
            throw HttpException(response)
        }
        return emptyList()
    }

    override suspend fun getComments(
        postId: String,
        cursor: String?,
        limit: Int?,
        sort: String?
    ): List<CommentEntity> {
        val response = feedService.getComments(
            postId = postId,
            cursor = cursor?.takeIf { it.isNotBlank() },
            limit = limit,
            sort = sort?.takeIf { it.isNotBlank() }
        )
        if (!response.isSuccessful) throw HttpException(response)
        return parseCommentList(response.body(), gson, listKeys = listOf("data", "items", "comments"))
    }

    override suspend fun createComment(
        postId: String,
        content: String,
        parentCommentId: String?,
        mediaUrl: String?
    ): CommentEntity {
        val response = feedService.createComment(
            postId = postId,
            request = CreateCommentRequest(
                content = content,
                parentCommentId = parentCommentId,
                parentCommentIdSnake = parentCommentId,
                mediaUrl = mediaUrl,
                mediaUrlSnake = mediaUrl
            )
        )
        if (!response.isSuccessful) throw HttpException(response)
        return parseCommentObject(response.body(), gson)
            ?: throw Exception("Invalid response format for created comment")
    }

    override suspend fun getCommentReplies(
        postId: String,
        commentId: String,
        cursor: String?,
        limit: Int?
    ): List<CommentEntity> {
        val response = feedService.getCommentReplies(
            postId = postId,
            commentId = commentId,
            cursor = cursor?.takeIf { it.isNotBlank() },
            limit = limit
        )
        if (!response.isSuccessful) throw HttpException(response)
        return parseCommentList(response.body(), gson, listKeys = listOf("data", "items", "replies"))
    }

    override suspend fun updateComment(
        postId: String,
        commentId: String,
        content: String,
        mediaUrl: String?
    ): CommentEntity {
        val response = feedService.updateComment(
            postId = postId,
            commentId = commentId,
            request = UpdateCommentRequest(
                content = content,
                mediaUrl = mediaUrl,
                mediaUrlSnake = mediaUrl
            )
        )
        if (!response.isSuccessful) throw HttpException(response)
        return parseCommentObject(response.body(), gson)
            ?: throw Exception("Invalid response format for updated comment")
    }

    override suspend fun deleteComment(postId: String, commentId: String): Boolean {
        val response = feedService.deleteComment(postId = postId, commentId = commentId)
        if (response.isSuccessful) return true
        throw HttpException(response)
    }

    override suspend fun addCommentReaction(postId: String, commentId: String, reaction: String) {
        val response = feedService.addCommentReaction(
            postId = postId,
            commentId = commentId,
            request = ReactToCommentRequest(reaction = reaction)
        )
        if (!response.isSuccessful) throw HttpException(response)
    }

    override suspend fun removeCommentReaction(postId: String, commentId: String) {
        val response = feedService.removeCommentReaction(postId = postId, commentId = commentId)
        if (!response.isSuccessful) throw HttpException(response)
    }

    override suspend fun pinComment(postId: String, commentId: String) {
        val response = feedService.pinComment(postId = postId, commentId = commentId)
        if (!response.isSuccessful) throw HttpException(response)
    }

    override suspend fun unpinComment(postId: String, commentId: String) {
        val response = feedService.unpinComment(postId = postId, commentId = commentId)
        if (!response.isSuccessful) throw HttpException(response)
    }

    companion object {
        private val commentListType = object : TypeToken<List<CommentEntity>>() {}.type

        internal fun parseCommentList(
            element: JsonElement?,
            gson: Gson = Gson(),
            listKeys: List<String> = listOf("data", "items", "comments", "replies")
        ): List<CommentEntity> {
            if (element == null || element.isJsonNull) return emptyList()
            if (element.isJsonArray) {
                return gson.fromJson(element, commentListType) ?: emptyList()
            }
            if (element.isJsonObject) {
                val obj = element.asJsonObject
                for (key in listKeys) {
                    val child = obj.get(key)
                    if (child != null && child.isJsonArray) {
                        return gson.fromJson(child, commentListType) ?: emptyList()
                    }
                }
            }
            return emptyList()
        }

        internal fun parseCommentObject(
            element: JsonElement?,
            gson: Gson = Gson()
        ): CommentEntity? {
            if (element == null || element.isJsonNull || !element.isJsonObject) return null
            val obj = element.asJsonObject
            val dataChild = obj.get("data")
            val target = if (dataChild != null && dataChild.isJsonObject) dataChild else obj
            return gson.fromJson(target, CommentEntity::class.java)
        }
    }
}