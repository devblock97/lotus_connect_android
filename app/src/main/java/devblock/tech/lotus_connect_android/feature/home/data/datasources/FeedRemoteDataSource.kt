package devblock.tech.lotus_connect_android.feature.home.data.datasources

import devblock.tech.lotus_connect_android.feature.home.data.service.FeedService
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail
import devblock.tech.lotus_connect_android.feature.home.domain.entities.ReactToPostRequest
import retrofit2.HttpException

interface FeedRemoteDataSource {
    suspend fun getFeed(): List<PostEntity>
    suspend fun addPostReaction(postId: String, reaction: String): PostReactionDetail
    suspend fun removePostReaction(postId: String): Boolean
    suspend fun getPostReactions(postId: String): List<PostReactionDetail>
}

class FeedRemoteDataSourceImpl(
    private val feedService: FeedService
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
}