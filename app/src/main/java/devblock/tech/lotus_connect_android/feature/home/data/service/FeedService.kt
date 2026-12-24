package devblock.tech.lotus_connect_android.feature.home.data.service

import com.google.gson.JsonElement
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CreateCommentRequest
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail
import devblock.tech.lotus_connect_android.feature.home.domain.entities.ReactToCommentRequest
import devblock.tech.lotus_connect_android.feature.home.domain.entities.ReactToPostRequest
import devblock.tech.lotus_connect_android.feature.home.domain.entities.RemovePostReactionResponse
import devblock.tech.lotus_connect_android.feature.home.domain.entities.UpdateCommentRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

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

    @GET("posts/{postId}/comments")
    suspend fun getComments(
        @Path("postId") postId: String,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("sort") sort: String? = null
    ): Response<JsonElement>

    @POST("posts/{postId}/comments")
    suspend fun createComment(
        @Path("postId") postId: String,
        @Body request: CreateCommentRequest
    ): Response<JsonElement>

    @GET("posts/{postId}/comments/{commentId}/replies")
    suspend fun getCommentReplies(
        @Path("postId") postId: String,
        @Path("commentId") commentId: String,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null
    ): Response<JsonElement>

    @PUT("posts/{postId}/comments/{commentId}")
    suspend fun updateComment(
        @Path("postId") postId: String,
        @Path("commentId") commentId: String,
        @Body request: UpdateCommentRequest
    ): Response<JsonElement>

    @DELETE("posts/{postId}/comments/{commentId}")
    suspend fun deleteComment(
        @Path("postId") postId: String,
        @Path("commentId") commentId: String
    ): Response<Unit>

    @POST("posts/{postId}/comments/{commentId}/reactions")
    suspend fun addCommentReaction(
        @Path("postId") postId: String,
        @Path("commentId") commentId: String,
        @Body request: ReactToCommentRequest
    ): Response<Unit>

    @DELETE("posts/{postId}/comments/{commentId}/reactions")
    suspend fun removeCommentReaction(
        @Path("postId") postId: String,
        @Path("commentId") commentId: String
    ): Response<Unit>

    @POST("posts/{postId}/comments/{commentId}/pin")
    suspend fun pinComment(
        @Path("postId") postId: String,
        @Path("commentId") commentId: String
    ): Response<Unit>

    @DELETE("posts/{postId}/comments/{commentId}/pin")
    suspend fun unpinComment(
        @Path("postId") postId: String,
        @Path("commentId") commentId: String
    ): Response<Unit>
}