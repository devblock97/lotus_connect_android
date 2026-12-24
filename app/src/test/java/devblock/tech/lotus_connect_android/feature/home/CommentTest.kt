package devblock.tech.lotus_connect_android.feature.home

import com.google.gson.JsonParser
import devblock.tech.lotus_connect_android.feature.home.data.datasources.FeedRemoteDataSourceImpl
import devblock.tech.lotus_connect_android.feature.home.domain.entities.Author
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentEntity
import devblock.tech.lotus_connect_android.feature.home.domain.entities.CommentSortOrder
import devblock.tech.lotus_connect_android.feature.home.presentation.model.CommentUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentTest {

    private fun sampleAuthor(id: String = "u1", username: String = "alice") = Author(
        id = id,
        username = username,
        fullName = username.replaceFirstChar { it.uppercase() },
        avatarUrl = null
    )

    private fun sampleComment(
        id: String,
        parentId: String? = null,
        likeCount: Int = 0,
        isPinned: Boolean = false,
        createdAt: String = "2026-12-24T10:00:00Z",
        replies: List<CommentEntity> = emptyList(),
        replyCount: Int = replies.size
    ) = CommentEntity(
        id = id,
        postId = "p1",
        author = sampleAuthor(),
        parentCommentId = parentId,
        content = "Comment $id",
        likeCount = likeCount,
        isPinned = isPinned,
        createdAt = createdAt,
        replies = replies,
        replyCount = replyCount
    )

    @Test
    fun parseCommentList_supportsRawArrayAndWrappedObjects() {
        val rawArray = JsonParser.parseString(
            """
            [
              {
                "id": "c1",
                "post_id": "p1",
                "author": {"id": "u1", "username": "alice", "fullName": "Alice", "avatarUrl": null},
                "content": "Hello",
                "like_count": 5,
                "reply_count": 1,
                "is_pinned": true,
                "user_has_liked": true,
                "user_reaction": "love",
                "created_at": "2026-12-24T10:00:00Z"
              }
            ]
            """.trimIndent()
        )
        val parsedArray = FeedRemoteDataSourceImpl.parseCommentList(rawArray)
        assertEquals(1, parsedArray.size)
        assertEquals("c1", parsedArray[0].id)
        assertEquals("p1", parsedArray[0].postId)
        assertEquals(5, parsedArray[0].likeCount)
        assertEquals(1, parsedArray[0].replyCount)
        assertTrue(parsedArray[0].isPinned)
        assertTrue(parsedArray[0].userHasLiked)
        assertEquals("love", parsedArray[0].userReaction)

        val wrappedComments = JsonParser.parseString(
            """{"comments":[{"id":"c2","postId":"p1","content":"Hi"}]}"""
        )
        val parsedWrapped = FeedRemoteDataSourceImpl.parseCommentList(wrappedComments)
        assertEquals(1, parsedWrapped.size)
        assertEquals("c2", parsedWrapped[0].id)

        val wrappedData = JsonParser.parseString(
            """{"data":{"id":"c3","postId":"p1","content":"Created"}}"""
        )
        val parsedObject = FeedRemoteDataSourceImpl.parseCommentObject(wrappedData)
        assertNotNull(parsedObject)
        assertEquals("c3", parsedObject?.id)
    }

    @Test
    fun sortComments_keepsPinnedFirstAcrossAllSortModes() {
        val cOld = sampleComment("old", likeCount = 2, createdAt = "2026-12-20T08:00:00Z")
        val cPopular = sampleComment("popular", likeCount = 20, createdAt = "2026-12-22T08:00:00Z")
        val cNew = sampleComment("new", likeCount = 1, createdAt = "2026-12-24T08:00:00Z")
        val cPinned = sampleComment("pinned", likeCount = 0, isPinned = true, createdAt = "2026-12-21T08:00:00Z")
        val items = listOf(cOld, cPopular, cNew, cPinned)

        assertEquals(
            listOf("pinned", "popular", "old", "new"),
            CommentUtils.sortComments(items, CommentSortOrder.POPULAR).map { it.id }
        )
        assertEquals(
            listOf("pinned", "new", "popular", "old"),
            CommentUtils.sortComments(items, CommentSortOrder.NEWEST).map { it.id }
        )
        assertEquals(
            listOf("pinned", "old", "popular", "new"),
            CommentUtils.sortComments(items, CommentSortOrder.OLDEST).map { it.id }
        )
    }

    @Test
    fun treeOperations_findUpdateAndRemoveRootAndReplies() {
        val r1 = sampleComment("r1", parentId = "c1", likeCount = 1)
        val c1 = sampleComment("c1", replies = listOf(r1), replyCount = 1)
        val c2 = sampleComment("c2")
        val tree = listOf(c1, c2)

        assertEquals("r1", CommentUtils.findCommentInTree(tree, "r1")?.id)
        assertNull(CommentUtils.findCommentInTree(tree, "missing"))

        val updated = CommentUtils.updateCommentInTree(tree, "r1") { it.copy(likeCount = 9) }
        assertEquals(9, CommentUtils.findCommentInTree(updated, "r1")?.likeCount)

        val removedReply = CommentUtils.removeCommentFromTree(updated, commentId = "r1", parentId = "c1")
        assertTrue(removedReply.first().replies.isEmpty())
        assertEquals(0, removedReply.first().replyCount)

        val removedRoot = CommentUtils.removeCommentFromTree(tree, commentId = "c2", parentId = null)
        assertEquals(listOf("c1"), removedRoot.map { it.id })
    }

    @Test
    fun formatTimeAgo_andIsEdited_workWithIsoTimestamps() {
        val nowMs = CommentUtils.parseIsoMillis("2026-12-24T12:00:00Z")!!
        assertEquals("now", CommentUtils.formatTimeAgo("2026-12-24T11:59:40Z", nowMs))
        assertEquals("5m", CommentUtils.formatTimeAgo("2026-12-24T11:55:00Z", nowMs))
        assertEquals("3h", CommentUtils.formatTimeAgo("2026-12-24T09:00:00Z", nowMs))
        assertEquals("2d", CommentUtils.formatTimeAgo("2026-12-22T12:00:00Z", nowMs))

        assertFalse(CommentUtils.isEdited("2026-12-24T10:00:00Z", "2026-12-24T10:00:30Z"))
        assertTrue(CommentUtils.isEdited("2026-12-24T10:00:00Z", "2026-12-24T10:05:00Z"))
    }
}
