package devblock.tech.lotus_connect_android.feature.contacts

import com.google.gson.Gson
import devblock.tech.lotus_connect_android.core.model.BaseResponseModel
import devblock.tech.lotus_connect_android.feature.contacts.data.datasources.ContactsRemoteDataSourceImpl
import devblock.tech.lotus_connect_android.feature.contacts.data.models.AcceptFriendRequest
import devblock.tech.lotus_connect_android.feature.contacts.data.models.RejectFriendRequest
import devblock.tech.lotus_connect_android.feature.contacts.data.models.SendFriendRequest
import devblock.tech.lotus_connect_android.feature.contacts.data.repositories.ContactsRepositoryImpl
import devblock.tech.lotus_connect_android.feature.contacts.data.service.ContactsService
import devblock.tech.lotus_connect_android.feature.contacts.domain.entities.CallLogEntity
import devblock.tech.lotus_connect_android.feature.contacts.domain.entities.Friend
import devblock.tech.lotus_connect_android.feature.contacts.domain.usecase.GetCallHistoryUseCase
import devblock.tech.lotus_connect_android.feature.contacts.presentation.model.CallHistoryUtils
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.util.TimeZone

class CallHistoryTest {

    private class FakeContactsService : ContactsService {
        var callHistoryResponse: Response<List<CallLogEntity>> = Response.success(emptyList())

        override suspend fun getFriendsList(): Response<List<Friend>> = Response.success(emptyList())
        override suspend fun sendFriendRequest(sendFriendRequest: SendFriendRequest): Response<BaseResponseModel> =
            Response.success(BaseResponseModel("success", ""))
        override suspend fun acceptFriend(acceptFriend: AcceptFriendRequest): Response<BaseResponseModel> =
            Response.success(BaseResponseModel("success", ""))
        override suspend fun rejectFriend(rejectFriend: RejectFriendRequest): Response<BaseResponseModel> =
            Response.success(BaseResponseModel("success", ""))
        override suspend fun deleteFriend(friendId: String): Response<BaseResponseModel> =
            Response.success(BaseResponseModel("success", ""))
        override suspend fun getRequestersList(): Response<List<Friend>> = Response.success(emptyList())
        override suspend fun getCallHistory(): Response<List<CallLogEntity>> = callHistoryResponse
    }

    @Test
    fun `callLogEntity deserializes both snake_case and camelCase payloads`() {
        val gson = Gson()
        val snakeCaseJson = """
            {
              "id": "call-1",
              "host_id": "user-2",
              "host_name": "Jane Doe",
              "username": "janedoe",
              "conversation_id": "conv-1",
              "channel_id": "chan-1",
              "is_video": true,
              "status": "ended",
              "created_at": "2026-12-18T10:00:00Z",
              "ended_at": "2026-12-18T10:02:15Z"
            }
        """.trimIndent()

        val camelCaseJson = """
            {
              "id": "call-2",
              "hostId": "user-1",
              "peerId": "user-3",
              "channelId": "chan-2",
              "isVideo": false,
              "status": "missed",
              "createdAt": "2026-12-18T09:00:00Z",
              "duration": 0
            }
        """.trimIndent()

        val snakeCall = gson.fromJson(snakeCaseJson, CallLogEntity::class.java)
        assertEquals("call-1", snakeCall.id)
        assertEquals("user-2", snakeCall.hostId)
        assertEquals("Jane Doe", snakeCall.hostName)
        assertTrue(snakeCall.isVideo)
        assertFalse(snakeCall.isMissed)
        assertEquals(135, CallHistoryUtils.computeDurationSeconds(snakeCall))
        assertEquals("2m 15s", CallHistoryUtils.formatDuration(135))

        val camelCall = gson.fromJson(camelCaseJson, CallLogEntity::class.java)
        assertEquals("call-2", camelCall.id)
        assertEquals("user-1", camelCall.hostId)
        assertEquals("user-3", camelCall.peerId)
        assertFalse(camelCall.isVideo)
        assertTrue(camelCall.isMissed)
        assertEquals("Missed", CallHistoryUtils.formatDuration(0))
    }

    @Test
    fun `groupByDay separates today yesterday and older calls`() {
        val utc = TimeZone.getTimeZone("UTC")
        val nowMillis = CallHistoryUtils.parseIsoTimestampMillis("2026-12-18T15:00:00Z")!!

        val todayCall = CallLogEntity(id = "1", createdAt = "2026-12-18T08:30:00Z")
        val yesterdayCall = CallLogEntity(id = "2", createdAt = "2026-12-17T22:00:00Z")
        val olderCall = CallLogEntity(id = "3", createdAt = "2026-12-15T11:00:00Z")

        val grouped = CallHistoryUtils.groupByDay(
            logs = listOf(todayCall, yesterdayCall, olderCall),
            nowMillis = nowMillis,
            timeZone = utc
        )

        assertEquals(listOf("1"), grouped.today.map { it.id })
        assertEquals(listOf("2"), grouped.yesterday.map { it.id })
        assertEquals(listOf("3"), grouped.older.map { it.id })
        assertEquals("8:30 AM", CallHistoryUtils.formatTime("2026-12-18T08:30:00Z", timeZone = utc))
    }

    @Test
    fun `resolvePeerName uses friend lookup for outgoing and hostName for incoming`() {
        val friends = listOf(
            Friend(
                id = "peer-1",
                username = "bob",
                email = "bob@example.com",
                fullName = "Bob Builder"
            )
        )

        val outgoingLog = CallLogEntity(
            id = "c1",
            hostId = "me-1",
            peerId = "peer-1",
            hostName = "My Self",
            username = "myself"
        )
        assertEquals(
            "Bob Builder",
            CallHistoryUtils.resolvePeerName(
                log = outgoingLog,
                friends = friends,
                currentUserId = "me-1",
                currentUsername = "myself",
                currentFullName = "My Self"
            )
        )

        val incomingLog = CallLogEntity(
            id = "c2",
            hostId = "stranger-1",
            hostName = "Alice Cooper",
            username = "alice"
        )
        assertEquals(
            "Alice Cooper",
            CallHistoryUtils.resolvePeerName(
                log = incomingLog,
                friends = friends,
                currentUserId = "me-1"
            )
        )
    }

    @Test
    fun `getCallHistoryUseCase returns history and propagates errors`() = runBlocking {
        val service = FakeContactsService()
        service.callHistoryResponse = Response.success(
            listOf(
                CallLogEntity(
                    id = "call-1",
                    hostId = "user-2",
                    hostName = "Jane Doe",
                    isVideo = true,
                    status = "ended",
                    createdAt = "2026-12-18T10:00:00Z"
                )
            )
        )

        val repository = ContactsRepositoryImpl(ContactsRemoteDataSourceImpl(service))
        val useCase = GetCallHistoryUseCase(repository)

        val success = useCase()
        assertTrue(success.isSuccess)
        assertEquals(1, success.getOrNull()?.size)

        service.callHistoryResponse = Response.error(
            500,
            """{"message":"Server error"}""".toResponseBody("application/json".toMediaType())
        )
        val failure = useCase()
        assertTrue(failure.isFailure)
    }
}
