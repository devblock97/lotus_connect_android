package devblock.tech.lotus_connect_android.feature.home.domain.usecases

import devblock.tech.lotus_connect_android.feature.home.domain.repositories.FeedRepository

/**
 * Adds, updates, or removes the current user's reaction on a post.
 */
class ReactToPostUseCase(
    private val repository: FeedRepository
) {
    suspend operator fun invoke(
        postId: String,
        isLiked: Boolean,
        reaction: String? = null
    ): Result<Unit> {
        if (postId.isBlank()) {
            return Result.failure(IllegalArgumentException("Post ID cannot be empty"))
        }
        return if (isLiked) {
            val normalizedReaction = reaction?.trim()?.takeIf { it.isNotEmpty() } ?: "like"
            repository.addPostReaction(postId = postId, reaction = normalizedReaction).map { }
        } else {
            repository.removePostReaction(postId = postId).map { }
        }
    }
}
