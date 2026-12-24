package devblock.tech.lotus_connect_android.feature.home

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import devblock.tech.lotus_connect_android.feature.home.data.datasources.FeedRemoteDataSourceImpl
import devblock.tech.lotus_connect_android.feature.home.data.repositories.FeedRepositoryImpl
import devblock.tech.lotus_connect_android.feature.home.data.service.FeedService
import devblock.tech.lotus_connect_android.feature.home.domain.entities.Author
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CreateCommentRequest
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.PostReactionDetail
import devblock.tech.lotus_connect_android.feature.home.domain.entities.ReactToCommentRequest
import devblock.tech.lotus_connect_android.feature.home.domain.entities.ReactToPostRequest
import devblock.tech.lotus_connect_android.feature.home.domain.entities.RemovePostReactionResponse
import devblock.tech.lotus_connect_android.feature.home.domain.entities.UpdateCommentRequest
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.GetPostReactionsUseCase
import devblock.tech.lotus_connect_android.feature.home.domain.usecases.ReactToPostUseCase
import devblock.tech.lotus_connect_android.feature.home.presentation.model.PostReactionType
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class PostReactionTest {

    private class FakeFeedService : FeedService {
        var feedResult: Response<List<PostEntity>> = Response.success(emptyList())
        var addReactionResult: Response<PostReactionDetail>? = null
        var removeReactionResult: Response<RemovePostReactionResponse> =
            Response.success(RemovePostReactionResponse(success = true, message = "Reaction removed"))
        var getReactionsResult: Response<List<PostReactionDetail>> = Response.success(emptyList())

        var lastAddedPostId: String? = null
        var lastAddedReaction: String? = null
        var lastRemovedPostId: String? = null
        var lastFetchedReactionsPostId: String? = null

        override suspend fun getFeed(): Response<List<PostEntity>> = feedResult

        override suspend fun addPostReaction(
            postId: String,
            request: ReactToPostRequest
        ): Response<PostReactionDetail> {
            lastAddedPostId = postId
            lastAddedReaction = request.reaction
            return addReactionResult ?: Response.success(
                PostReactionDetail(
                    id = "rx-1",
                    postId = postId,
                    user = Author(
                        id = "u-1",
                        username = "janedoe",
                        fullName = "Jane Doe",
                        avatarUrl = null
                    ),
                    reaction = request.reaction,
                    createdAt = "2026-12-17T10:00:00Z"
                )
            )
        }

        override suspend fun removePostReaction(postId: String): Response<RemovePostReactionResponse> {
            lastRemovedPostId = postId
            return removeReactionResult
        }

        override suspend fun getPostReactions(postId: String): Response<List<PostReactionDetail>> {
            lastFetchedReactionsPostId = postId
            return getReactionsResult
        }

        override suspend fun getComments(
            postId: String,
            cursor: String?,
            limit: Int?,
            sort: String?
        ): Response<JsonElement> = Response.success(JsonParser.parseString("[]"))

        override suspend fun createComment(
            postId: String,
            request: CreateCommentRequest
        ): Response<JsonElement> = Response.success(
            JsonParser.parseString("""{"id":"c-1","postId":"$postId","content":"${request.content}"}""")
        )

        override suspend fun getCommentReplies(
            postId: String,
            commentId: String,
            cursor: String?,
            limit: Int?
        ): Response<JsonElement> = Response.success(JsonParser.parseString("[]"))

        override suspend fun updateComment(
            postId: String,
            commentId: String,
            request: UpdateCommentRequest
        ): Response<JsonElement> = Response.success(
            JsonParser.parseString("""{"id":"$commentId","postId":"$postId","content":"${request.content}"}""")
        )

        override suspend fun deleteComment(postId: String, commentId: String): Response<Unit> =
            Response.success(Unit)

        override suspend fun addCommentReaction(
            postId: String,
            commentId: String,
            request: ReactToCommentRequest
        ): Response<Unit> = Response.success(Unit)

        override suspend fun removeCommentReaction(postId: String, commentId: String): Response<Unit> =
            Response.success(Unit)

        override suspend fun pinComment(postId: String, commentId: String): Response<Unit> =
            Response.success(Unit)

        override suspend fun unpinComment(postId: String, commentId: String): Response<Unit> =
            Response.success(Unit)
    }

    @Test
    fun `postEntity deserializes userReaction as nullable string`() {
        val gson = Gson()
        val reactedJson = """
            {
              "id": "post-1",
              "author": {"id": "u-1", "username": "alice", "fullName": "Alice", "avatarUrl": null},
              "content": "Hello world",
              "mediaItems": [],
              "visibility": "public",
              "likeCount": 4,
              "commentCount": 1,
              "userHasLiked": true,
              "userReaction": "love",
              "createdAt": "2026-12-17T10:00:00Z",
              "updatedAt": "2026-12-17T10:00:00Z"
            }
        """.trimIndent()
        val unlikedJson = """
            {
              "id": "post-2",
              "author": {"id": "u-2", "username": "bob", "fullName": "Bob", "avatarUrl": null},
              "content": "Second post",
              "mediaItems": [],
              "visibility": "public",
              "likeCount": 0,
              "commentCount": 0,
              "userHasLiked": false,
              "userReaction": null,
              "createdAt": "2026-12-17T10:00:00Z",
              "updatedAt": "2026-12-17T10:00:00Z"
            }
        """.trimIndent()

        val reactedPost = gson.fromJson(reactedJson, PostEntity::class.java)
        assertTrue(reactedPost.userHasLiked)
        assertEquals("love", reactedPost.userReaction)
        assertEquals(4, reactedPost.likeCount)

        val unlikedPost = gson.fromJson(unlikedJson, PostEntity::class.java)
        assertFalse(unlikedPost.userHasLiked)
        assertNull(unlikedPost.userReaction)
        assertEquals(0, unlikedPost.likeCount)
    }

    @Test
    fun `postReactionType maps keys and emojis cleanly`() {
        assertEquals(PostReactionType.LOVE, PostReactionType.fromRaw("love"))
        assertEquals(PostReactionType.LOVE, PostReactionType.fromRaw("❤️"))
        assertEquals(PostReactionType.LIKE, PostReactionType.fromRaw("like"))
        assertEquals(PostReactionType.HAHA, PostReactionType.fromRaw("haha"))
        assertEquals(PostReactionType.WOW, PostReactionType.fromRaw("wow"))
        assertEquals(PostReactionType.SAD, PostReactionType.fromRaw("sad"))
        assertEquals(PostReactionType.ANGRY, PostReactionType.fromRaw("angry"))
        assertNull(PostReactionType.fromRaw(null))

        assertEquals("😂", PostReactionType.displayEmoji("haha"))
        assertEquals("🔥", PostReactionType.displayEmoji("🔥"))
        assertEquals("❤️", PostReactionType.displayEmoji(null))
    }

    @Test
    fun `reactToPostUseCase calls addPostReaction and removePostReaction properly`() = runBlocking {
        val service = FakeFeedService()
        val dataSource = FeedRemoteDataSourceImpl(service)
        val repository = FeedRepositoryImpl(dataSource)
        val useCase = ReactToPostUseCase(repository)

        val blankResult = useCase(postId = "  ", isLiked = true, reaction = "love")
        assertTrue(blankResult.isFailure)

        val addResult = useCase(postId = "post-1", isLiked = true, reaction = "haha")
        assertTrue(addResult.isSuccess)
        assertEquals("post-1", service.lastAddedPostId)
        assertEquals("haha", service.lastAddedReaction)

        val defaultReactionResult = useCase(postId = "post-2", isLiked = true, reaction = null)
        assertTrue(defaultReactionResult.isSuccess)
        assertEquals("post-2", service.lastAddedPostId)
        assertEquals("like", service.lastAddedReaction)

        val removeResult = useCase(postId = "post-1", isLiked = false, reaction = null)
        assertTrue(removeResult.isSuccess)
        assertEquals("post-1", service.lastRemovedPostId)
    }

    @Test
    fun `getPostReactionsUseCase returns reaction list and propagates http errors`() = runBlocking {
        val service = FakeFeedService()
        val sample = listOf(
            PostReactionDetail(
                id = "rx-1",
                postId = "post-1",
                user = Author("u-1", "alice", "Alice", null),
                reaction = "love",
                createdAt = "2026-12-17T10:00:00Z"
            )
        )
        service.getReactionsResult = Response.success(sample)

        val repository = FeedRepositoryImpl(FeedRemoteDataSourceImpl(service))
        val useCase = GetPostReactionsUseCase(repository)

        assertTrue(useCase("").isFailure)

        val success = useCase("post-1")
        assertTrue(success.isSuccess)
        assertEquals(1, success.getOrNull()?.size)
        assertEquals("post-1", service.lastFetchedReactionsPostId)

        service.getReactionsResult = Response.error(
            500,
            """{"message":"Internal error"}""".toResponseBody("application/json".toMediaType())
        )
        val failure = useCase("post-1")
        assertTrue(failure.isFailure)
        assertTrue(failure.exceptionOrNull() is HttpException)
    }
}
