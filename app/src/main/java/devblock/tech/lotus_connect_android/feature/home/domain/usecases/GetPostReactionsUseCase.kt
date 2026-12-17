package devblock.tech.lotus_connect_android.feature.home.domain.usecases

import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail
import devblock.tech.lotus_connect_android.feature.home.domain.repositories.FeedRepository

/**
 * Loads the list of user reactions for a specific post.
 */
class GetPostReactionsUseCase(
    private val repository: FeedRepository
) {
    suspend operator fun invoke(postId: String): Result<List<PostReactionDetail>> {
        if (postId.isBlank()) {
            return Result.failure(IllegalArgumentException("Post ID cannot be empty"))
        }
        return repository.getPostReactions(postId = postId)
    }
}
