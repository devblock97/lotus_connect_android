package devblock.tech.lotus_connect_android.feature.home.domain.repositories

import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail

interface FeedRepository {
    suspend fun getFeed(): Result<List<PostEntity>>
    suspend fun addPostReaction(postId: String, reaction: String = "like"): Result<PostReactionDetail>
    suspend fun removePostReaction(postId: String): Result<Boolean>
    suspend fun getPostReactions(postId: String): Result<List<PostReactionDetail>>

    suspend fun getComments(
        postId: String,
        cursor: String? = null,
        limit: Int? = null,
        sort: String? = null
    ): Result<List<CommentEntity>>

    suspend fun createComment(
        postId: String,
        content: String,
        parentCommentId: String? = null,
        mediaUrl: String? = null
    ): Result<CommentEntity>

    suspend fun getCommentReplies(
        postId: String,
        commentId: String,
        cursor: String? = null,
        limit: Int? = null
    ): Result<List<CommentEntity>>

    suspend fun updateComment(
        postId: String,
        commentId: String,
        content: String,
        mediaUrl: String? = null
    ): Result<CommentEntity>

    suspend fun deleteComment(postId: String, commentId: String): Result<Boolean>

    suspend fun addCommentReaction(
        postId: String,
        commentId: String,
        reaction: String = "like"
    ): Result<Unit>

    suspend fun removeCommentReaction(postId: String, commentId: String): Result<Unit>

    suspend fun pinComment(postId: String, commentId: String): Result<Unit>

    suspend fun unpinComment(postId: String, commentId: String): Result<Unit>
}
