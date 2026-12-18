package devblock.tech.lotus_connect_android.feature.contacts.domain.entities

import com.google.gson.annotations.SerializedName

/**
 * Domain/DTO entity representing a historical call record from `GET /calls/history`.
 */
data class CallLogEntity(
    val id: String = "",
    @SerializedName(value = "host_id", alternate = ["hostId", "callerId", "caller_id"])
    val hostId: String = "",
    @SerializedName(value = "peer_id", alternate = ["peerId", "recipientId", "recipient_id", "calleeId", "callee_id"])
    val peerId: String? = null,
    @SerializedName(value = "host_name", alternate = ["hostName"])
    val hostName: String? = null,
    val username: String? = null,
    @SerializedName(value = "conversation_id", alternate = ["conversationId"])
    val conversationId: String? = null,
    @SerializedName(value = "channel_id", alternate = ["channelId"])
    val channelId: String = "",
    @SerializedName(value = "is_video", alternate = ["isVideo"])
    val isVideo: Boolean = false,
    val status: String = "initiated",
    @SerializedName(value = "created_at", alternate = ["createdAt"])
    val createdAt: String = "",
    @SerializedName(value = "ended_at", alternate = ["endedAt"])
    val endedAt: String? = null,
    val duration: Int? = null
) {
    val isMissed: Boolean
        get() = status.equals("missed", ignoreCase = true) ||
            status.equals("rejected", ignoreCase = true)
}
