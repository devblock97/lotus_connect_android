package devblock.tech.lotus_connect_android.feature.chat.domain.entities

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class ConversationEntity(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("isGroup") val isGroup: Boolean,
    @SerializedName("peerId", alternate = ["peer_id"]) val peerId: String? = null,
    @SerializedName("avatarUrl", alternate = ["avatar_url"]) val avatarUrl: String? = null,
    @SerializedName("createdAt", alternate = ["created_at"]) val createdAt: String,
    @SerializedName("updatedAt", alternate = ["updated_at"]) val updatedAt: String,
) : Serializable
