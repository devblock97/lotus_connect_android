package devblock.tech.lotus_connect_android.feature.home.presentation.model

import androidx.compose.ui.graphics.Color
import devblock.tech.lotus_connect_android.core.theme.AppColor

/**
 * Supported post reactions aligned with backend and Flutter Lotus Connect conventions.
 */
enum class PostReactionType(
    val key: String,
    val emoji: String,
    val label: String,
    val accentColor: Color
) {
    LOVE(key = "love", emoji = "❤️", label = "Love", accentColor = AppColor.LikeRed),
    LIKE(key = "like", emoji = "👍", label = "Like", accentColor = AppColor.BrandBlue),
    HAHA(key = "haha", emoji = "😂", label = "Haha", accentColor = Color(0xFFF7B928)),
    WOW(key = "wow", emoji = "😮", label = "Wow", accentColor = Color(0xFFF7B928)),
    SAD(key = "sad", emoji = "😢", label = "Sad", accentColor = Color(0xFFF7B928)),
    ANGRY(key = "angry", emoji = "😠", label = "Angry", accentColor = Color(0xFFE9502F));

    companion object {
        fun fromRaw(raw: String?): PostReactionType? {
            val normalized = raw?.trim()?.lowercase().orEmpty()
            if (normalized.isEmpty()) return null
            return when (normalized) {
                "love", "❤️", "❤", "heart" -> LOVE
                "like", "👍" -> LIKE
                "haha", "😂" -> HAHA
                "wow", "😮" -> WOW
                "sad", "😢" -> SAD
                "angry", "😠", "😡" -> ANGRY
                else -> null
            }
        }

        fun displayEmoji(raw: String?): String {
            val mapped = fromRaw(raw)
            if (mapped != null) return mapped.emoji
            val trimmed = raw?.trim().orEmpty()
            return trimmed.ifEmpty { LOVE.emoji }
        }

        fun displayLabel(raw: String?): String {
            return fromRaw(raw)?.label ?: "Like"
        }
    }
}
