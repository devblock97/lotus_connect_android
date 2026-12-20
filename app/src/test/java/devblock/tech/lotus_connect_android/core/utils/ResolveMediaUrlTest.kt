package devblock.tech.lotus_connect_android.core.utils

import com.google.gson.Gson
import devblock.tech.lotus_connect_android.feature.chat.domain.entities.ConversationEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResolveMediaUrlTest {

    @Test
    fun `resolveMediaUrl rewrites localhost and relative paths for emulator`() {
        assertNull(resolveMediaUrl(null))
        assertNull(resolveMediaUrl("   "))
        assertEquals(
            "http://10.0.2.2:8080/uploads/avatar.jpg",
            resolveMediaUrl("/uploads/avatar.jpg")
        )
        assertEquals(
            "http://10.0.2.2:8080/uploads/avatar.jpg",
            resolveMediaUrl("http://localhost:8080/uploads/avatar.jpg")
        )
        assertEquals(
            "http://10.0.2.2:8080/uploads/avatar.jpg",
            resolveMediaUrl("http://127.0.0.1:8080/uploads/avatar.jpg")
        )
        assertEquals(
            "http://10.0.2.2:8080/uploads/avatar.jpg",
            resolveMediaUrl("https://localhost:8443/uploads/avatar.jpg")
        )
        assertEquals(
            "http://10.0.2.2:8080/uploads/avatar.jpg",
            resolveMediaUrl("https://127.0.0.1:8443/uploads/avatar.jpg")
        )
        assertEquals(
            "https://cdn.example.com/avatar.jpg",
            resolveMediaUrl("https://cdn.example.com/avatar.jpg")
        )
    }

    @Test
    fun `conversationEntity supports both camelCase and snake_case avatarUrl`() {
        val gson = Gson()
        val camel = gson.fromJson(
            """{"id":"1","title":"Alice","isGroup":false,"avatarUrl":"http://localhost:8080/a.jpg","createdAt":"2026-12-20T00:00:00Z","updatedAt":"2026-12-20T00:00:00Z"}""",
            ConversationEntity::class.java
        )
        val snake = gson.fromJson(
            """{"id":"2","title":"Bob","isGroup":false,"avatar_url":"http://127.0.0.1:8080/b.jpg","created_at":"2026-12-20T00:00:00Z","updated_at":"2026-12-20T00:00:00Z"}""",
            ConversationEntity::class.java
        )

        assertEquals("http://localhost:8080/a.jpg", camel.avatarUrl)
        assertEquals("http://127.0.0.1:8080/b.jpg", snake.avatarUrl)
    }
}
