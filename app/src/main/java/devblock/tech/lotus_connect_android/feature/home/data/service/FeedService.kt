package devblock.tech.lotus_connect_android.feature.home.data.service

import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail
import devblock.tech.lotus_connect_android.feature.home.domain.entities.ReactToPostRequest
import devblock.tech.lotus_connect_android.feature.home.domain.entities.RemovePostReactionResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface FeedService {
    @GET("feed")
    suspend fun getFeed(): Response<List<PostEntity>>

    @POST("posts/{postId}/reactions")
    suspend fun addPostReaction(
        @Path("postId") postId: String,
        @Body request: ReactToPostRequest
    ): Response<PostReactionDetail>

    @DELETE("posts/{postId}/reactions")
    suspend fun removePostReaction(
        @Path("postId") postId: String
    ): Response<RemovePostReactionResponse>

    @GET("posts/{postId}/reactions")
    suspend fun getPostReactions(
        @Path("postId") postId: String
    ): Response<List<PostReactionDetail>>
}