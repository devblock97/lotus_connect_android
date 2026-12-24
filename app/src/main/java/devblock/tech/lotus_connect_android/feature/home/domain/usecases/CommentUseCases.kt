package devblock.tech.lotus_connect_android.feature.home.domain.usecases

import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentEntity
import devblock.tech.lotus_connect_android.feature.home.domain.repositories.FeedRepository

class GetCommentsUseCase(
    private val repository: FeedRepository
) {
    suspend operator fun invoke(
        postId: String,
        cursor: String? = null,
        limit: Int = 10,
        sort: String = "popular"
    ): Result<List<CommentEntity>> {
        if (postId.isBlank()) {
            return Result.failure(IllegalArgumentException("Post ID cannot be empty"))
        }
        return repository.getComments(
            postId = postId,
            cursor = cursor,
            limit = limit,
            sort = sort
        )
    }
}

class GetCommentRepliesUseCase(
    private val repository: FeedRepository
) {
    suspend operator fun invoke(
        postId: String,
        commentId: String,
        cursor: String? = null,
        limit: Int = 20
    ): Result<List<CommentEntity>> {
        if (postId.isBlank() || commentId.isBlank()) {
            return Result.failure(IllegalArgumentException("Post ID and Comment ID cannot be empty"))
        }
        return repository.getCommentReplies(
            postId = postId,
            commentId = commentId,
            cursor = cursor,
            limit = limit
        )
    }
}

class CreateCommentUseCase(
    private val repository: FeedRepository
) {
    suspend operator fun invoke(
        postId: String,
        content: String,
        parentCommentId: String? = null,
        mediaUrl: String? = null
    ): Result<CommentEntity> {
        if (postId.isBlank()) {
            return Result.failure(IllegalArgumentException("Post ID cannot be empty"))
        }
        val trimmedContent = content.trim()
        if (trimmedContent.isEmpty() && mediaUrl.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Comment content cannot be empty"))
        }
        return repository.createComment(
            postId = postId,
            content = trimmedContent,
            parentCommentId = parentCommentId?.takeIf { it.isNotBlank() },
            mediaUrl = mediaUrl?.takeIf { it.isNotBlank() }
        )
    }
}

class UpdateCommentUseCase(
    private val repository: FeedRepository
) {
    suspend operator fun invoke(
        postId: String,
        commentId: String,
        content: String,
        mediaUrl: String? = null
    ): Result<CommentEntity> {
        if (postId.isBlank() || commentId.isBlank()) {
            return Result.failure(IllegalArgumentException("Post ID and Comment ID cannot be empty"))
        }
        val trimmedContent = content.trim()
        if (trimmedContent.isEmpty() && mediaUrl.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Comment content cannot be empty"))
        }
        return repository.updateComment(
            postId = postId,
            commentId = commentId,
            content = trimmedContent,
            mediaUrl = mediaUrl
        )
    }
}

class DeleteCommentUseCase(
    private val repository: FeedRepository
) {
    suspend operator fun invoke(
        postId: String,
        commentId: String
    ): Result<Boolean> {
        if (postId.isBlank() || commentId.isBlank()) {
            return Result.failure(IllegalArgumentException("Post ID and Comment ID cannot be empty"))
        }
        return repository.deleteComment(postId = postId, commentId = commentId)
    }
}

class ReactToCommentUseCase(
    private val repository: FeedRepository
) {
    suspend operator fun invoke(
        postId: String,
        commentId: String,
        isRemove: Boolean = false,
        reaction: String = "like"
    ): Result<Unit> {
        if (postId.isBlank() || commentId.isBlank()) {
            return Result.failure(IllegalArgumentException("Post ID and Comment ID cannot be empty"))
        }
        return if (isRemove) {
            repository.removeCommentReaction(postId = postId, commentId = commentId).map { }
        } else {
            val normalized = reaction.trim().ifEmpty { "like" }
            repository.addCommentReaction(
                postId = postId,
                commentId = commentId,
                reaction = normalized
            ).map { }
        }
    }
}

class PinCommentUseCase(
    private val repository: FeedRepository
) {
    suspend operator fun invoke(
        postId: String,
        commentId: String,
        isPinned: Boolean
    ): Result<Unit> {
        if (postId.isBlank() || commentId.isBlank()) {
            return Result.failure(IllegalArgumentException("Post ID and Comment ID cannot be empty"))
        }
        return if (isPinned) {
            repository.pinComment(postId = postId, commentId = commentId).map { }
        } else {
            repository.unpinComment(postId = postId, commentId = commentId).map { }
        }
    }
}
