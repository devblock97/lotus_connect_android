package devblock.tech.lotus_connect_android.feature.home.data.repositories

import devblock.tech.lotus_connect_android.feature.home.data.datasources.FeedRemoteDataSource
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