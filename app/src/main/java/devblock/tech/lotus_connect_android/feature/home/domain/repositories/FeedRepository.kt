package devblock.tech.lotus_connect_android.feature.home.domain.repositories

import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail

interface FeedRepository {
    suspend fun getFeed(): Result<List<PostEntity>>
    suspend fun addPostReaction(postId: String, reaction: String = "like"): Result<PostReactionDetail>
    suspend fun removePostReaction(postId: String): Result<Boolean>
    suspend fun getPostReactions(postId: String): Result<List<PostReactionDetail>>
}
