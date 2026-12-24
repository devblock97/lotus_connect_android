package devblock.tech.lotus_connect_android.feature.home.data.repositories

import devblock.tech.lotus_connect_android.feature.home.data.datasources.FeedRemoteDataSource
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail
import devblock.tech.lotus_connect_android.feature.home.domain.repositories.FeedRepository
import kotlinx.coroutines.CancellationException

class FeedRepositoryImpl(
    val remoteDataSource: FeedRemoteDataSource
) : FeedRepository {

    override suspend fun getFeed(): Result<List<PostEntity>> = safeCall {
        remoteDataSource.getFeed()
    }

    override suspend fun addPostReaction(
        postId: String,
        reaction: String
    ): Result<PostReactionDetail> = safeCall {
        remoteDataSource.addPostReaction(postId = postId, reaction = reaction)
    }

    override suspend fun removePostReaction(postId: String): Result<Boolean> = safeCall {
        remoteDataSource.removePostReaction(postId = postId)
    }

    override suspend fun getPostReactions(postId: String): Result<List<PostReactionDetail>> = safeCall {
        remoteDataSource.getPostReactions(postId = postId)
    }

    override suspend fun getComments(
        postId: String,
        cursor: String?,
        limit: Int?,
        sort: String?
    ): Result<List<CommentEntity>> = safeCall {
        remoteDataSource.getComments(postId = postId, cursor = cursor, limit = limit, sort = sort)
    }

    override suspend fun createComment(
        postId: String,
        content: String,
        parentCommentId: String?,
        mediaUrl: String?
    ): Result<CommentEntity> = safeCall {
        remoteDataSource.createComment(
            postId = postId,
            content = content,
            parentCommentId = parentCommentId,
            mediaUrl = mediaUrl
        )
    }

    override suspend fun getCommentReplies(
        postId: String,
        commentId: String,
        cursor: String?,
        limit: Int?
    ): Result<List<CommentEntity>> = safeCall {
        remoteDataSource.getCommentReplies(
            postId = postId,
            commentId = commentId,
            cursor = cursor,
            limit = limit
        )
    }

    override suspend fun updateComment(
        postId: String,
        commentId: String,
        content: String,
        mediaUrl: String?
    ): Result<CommentEntity> = safeCall {
        remoteDataSource.updateComment(
            postId = postId,
            commentId = commentId,
            content = content,
            mediaUrl = mediaUrl
        )
    }

    override suspend fun deleteComment(postId: String, commentId: String): Result<Boolean> = safeCall {
        remoteDataSource.deleteComment(postId = postId, commentId = commentId)
    }

    override suspend fun addCommentReaction(
        postId: String,
        commentId: String,
        reaction: String
    ): Result<Unit> = safeCall {
        remoteDataSource.addCommentReaction(
            postId = postId,
            commentId = commentId,
            reaction = reaction
        )
    }

    override suspend fun removeCommentReaction(postId: String, commentId: String): Result<Unit> = safeCall {
        remoteDataSource.removeCommentReaction(postId = postId, commentId = commentId)
    }

    override suspend fun pinComment(postId: String, commentId: String): Result<Unit> = safeCall {
        remoteDataSource.pinComment(postId = postId, commentId = commentId)
    }

    override suspend fun unpinComment(postId: String, commentId: String): Result<Unit> = safeCall {
        remoteDataSource.unpinComment(postId = postId, commentId = commentId)
    }

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }
}