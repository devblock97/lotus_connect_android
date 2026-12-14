package devblock.tech.lotus_connect_android.core.network

import devblock.tech.lotus_connect_android.feature.auth.data.dto.RefreshTokenResponseDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class TokenRefreshManagerAndAuthenticatorTest {

    private class FakeTokenStorage(
        @Volatile var storedAccessToken: String? = "old-access",
        @Volatile var storedRefreshToken: String? = "old-refresh"
    ) : TokenStorage {
        var clearedCount = 0

        override fun getAccessToken(): String? = storedAccessToken
        override fun getRefreshToken(): String? = storedRefreshToken

        override fun saveTokens(accessToken: String, refreshToken: String) {
            this.storedAccessToken = accessToken
            this.storedRefreshToken = refreshToken
        }

        override fun clearSession() {
            storedAccessToken = null
            storedRefreshToken = null
            clearedCount++
        }
    }

    private class RecordingSessionNotifier : SessionEventNotifier {
        val activeMarks = AtomicInteger(0)
        val expiredCount = AtomicInteger(0)

        override fun markSessionActive() {
            activeMarks.incrementAndGet()
        }

        override fun notifySessionExpired() {
            expiredCount.incrementAndGet()
        }
    }

    private fun buildHttpResponse(
        request: Request,
        code: Int,
        priorResponse: okhttp3.Response? = null
    ): okhttp3.Response {
        return okhttp3.Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 401) "Unauthorized" else "OK")
            .priorResponse(priorResponse)
            .build()
    }

    private fun buildExpiredJwt(): String {
        // {"alg":"HS256","typ":"JWT"}.{"exp":1000}.sig
        return "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjEwMDB9.sig"
    }

    private fun buildValidJwt(): String {
        // {"alg":"HS256","typ":"JWT"}.{"exp":9999999999}.sig
        return "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjk5OTk5OTk5OTl9.sig"
    }

    @Test
    fun `refreshTokenForFailedRequest rotates both tokens on 200`() {
        val storage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = "old-refresh")
        val notifier = RecordingSessionNotifier()
        val manager = TokenRefreshManager(storage, notifier) { sentRefresh ->
            assertEquals("old-refresh", sentRefresh)
            Response.success(RefreshTokenResponseDto("new-access", "new-refresh"))
        }

        val result = manager.refreshTokenForFailedRequest("old-access")

        assertEquals("new-access", result)
        assertEquals("new-access", storage.storedAccessToken)
        assertEquals("new-refresh", storage.storedRefreshToken)
        assertEquals(0, storage.clearedCount)
        assertEquals(0, notifier.expiredCount.get())
        assertEquals(1, notifier.activeMarks.get())
    }

    @Test
    fun `refreshTokenForFailedRequest clears session and notifies on 401 expired refresh token`() {
        val storage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = "expired-refresh")
        val notifier = RecordingSessionNotifier()
        val manager = TokenRefreshManager(storage, notifier) {
            Response.error(401, """{"message":"Refresh token expired"}""".toResponseBody("application/json".toMediaType()))
        }

        val result = manager.refreshTokenForFailedRequest("old-access")

        assertNull(result)
        assertNull(storage.storedAccessToken)
        assertNull(storage.storedRefreshToken)
        assertEquals(1, storage.clearedCount)
        assertEquals(1, notifier.expiredCount.get())
    }

    @Test
    fun `refreshTokenForFailedRequest clears session on 403 400 missing refresh token or empty body`() {
        listOf(400, 403).forEach { statusCode ->
            val storage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = "bad-refresh")
            val notifier = RecordingSessionNotifier()
            val manager = TokenRefreshManager(storage, notifier) {
                Response.error(statusCode, "{}".toResponseBody("application/json".toMediaType()))
            }

            assertNull(manager.refreshTokenForFailedRequest("old-access"))
            assertNull(storage.storedAccessToken)
            assertNull(storage.storedRefreshToken)
            assertEquals(1, notifier.expiredCount.get())
        }

        val missingRefreshStorage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = null)
        val missingNotifier = RecordingSessionNotifier()
        val refreshCalls = AtomicInteger(0)
        val missingManager = TokenRefreshManager(missingRefreshStorage, missingNotifier) {
            refreshCalls.incrementAndGet()
            Response.success(RefreshTokenResponseDto("a", "b"))
        }
        assertNull(missingManager.refreshTokenForFailedRequest("old-access"))
        assertEquals(0, refreshCalls.get())
        assertEquals(1, missingNotifier.expiredCount.get())

        val blankAccessStorage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = "rt-1")
        val blankNotifier = RecordingSessionNotifier()
        val blankManager = TokenRefreshManager(blankAccessStorage, blankNotifier) {
            Response.success(RefreshTokenResponseDto("", "rt-2"))
        }
        assertNull(blankManager.refreshTokenForFailedRequest("old-access"))
        assertNull(blankAccessStorage.storedRefreshToken)
        assertEquals(1, blankNotifier.expiredCount.get())
    }

    @Test
    fun `refreshTokenForFailedRequest keeps session on transient network IOException`() {
        val storage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = "valid-refresh")
        val notifier = RecordingSessionNotifier()
        val manager = TokenRefreshManager(storage, notifier) {
            throw IOException("Network timeout")
        }

        val result = manager.refreshTokenForFailedRequest("old-access")

        assertNull(result)
        assertEquals("old-access", storage.storedAccessToken)
        assertEquals("valid-refresh", storage.storedRefreshToken)
        assertEquals(0, storage.clearedCount)
        assertEquals(0, notifier.expiredCount.get())
    }

    @Test
    fun `refreshTokenForFailedRequest keeps session on 500 server error`() {
        val storage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = "valid-refresh")
        val notifier = RecordingSessionNotifier()
        val manager = TokenRefreshManager(storage, notifier) {
            Response.error(500, "Server error".toResponseBody("text/plain".toMediaType()))
        }

        val result = manager.refreshTokenForFailedRequest("old-access")

        assertNull(result)
        assertEquals("old-access", storage.storedAccessToken)
        assertEquals("valid-refresh", storage.storedRefreshToken)
        assertEquals(0, storage.clearedCount)
        assertEquals(0, notifier.expiredCount.get())
    }

    @Test
    fun `concurrent 401 requests invoke refresh endpoint only once for rotation`() {
        val storage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = "rt-1")
        val notifier = RecordingSessionNotifier()
        val refreshCalls = AtomicInteger(0)

        val manager = TokenRefreshManager(storage, notifier) { sentRefresh ->
            refreshCalls.incrementAndGet()
            assertEquals("rt-1", sentRefresh)
            Thread.sleep(50)
            Response.success(RefreshTokenResponseDto("new-access", "rt-2"))
        }

        val threads = 8
        val executor = Executors.newFixedThreadPool(threads)
        val startLatch = CountDownLatch(1)
        val futures = (1..threads).map {
            executor.submit(Callable {
                startLatch.await()
                manager.refreshTokenForFailedRequest("old-access")
            })
        }
        startLatch.countDown()

        val results = futures.map { it.get(5, TimeUnit.SECONDS) }
        executor.shutdownNow()

        assertEquals(1, refreshCalls.get())
        assertTrue(results.all { it == "new-access" })
        assertEquals("new-access", storage.storedAccessToken)
        assertEquals("rt-2", storage.storedRefreshToken)
    }

    @Test
    fun `concurrent 401 failures clear session and emit expiration only once`() {
        val storage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = "expired-rt")
        val bus = SessionEventBus()
        val refreshCalls = AtomicInteger(0)

        val manager = TokenRefreshManager(storage, bus) {
            refreshCalls.incrementAndGet()
            Thread.sleep(40)
            Response.error(401, "{}".toResponseBody("application/json".toMediaType()))
        }

        val threads = 4
        val executor = Executors.newFixedThreadPool(threads)
        val startLatch = CountDownLatch(1)
        val futures = (1..threads).map {
            executor.submit(Callable {
                startLatch.await()
                manager.refreshTokenForFailedRequest("old-access")
            })
        }
        startLatch.countDown()

        val results = futures.map { it.get(5, TimeUnit.SECONDS) }
        executor.shutdownNow()

        assertEquals(1, refreshCalls.get())
        assertTrue(results.all { it == null })
        assertNull(storage.storedRefreshToken)

        runBlocking {
            val firstEvent = withTimeoutOrNull(500) { bus.sessionExpiredEvents.first() }
            assertNotNull(firstEvent)
            val duplicateEvent = withTimeoutOrNull(100) { bus.sessionExpiredEvents.first() }
            assertNull(duplicateEvent)
        }
    }

    @Test
    fun `startup refreshSessionIfNeeded skips refresh for valid jwt and clears for expired refresh`() {
        val validStorage = FakeTokenStorage(storedAccessToken = buildValidJwt(), storedRefreshToken = "rt-1")
        val refreshCalls = AtomicInteger(0)
        val validManager = TokenRefreshManager(validStorage, RecordingSessionNotifier()) {
            refreshCalls.incrementAndGet()
            Response.success(RefreshTokenResponseDto("a", "b"))
        }

        assertTrue(validManager.refreshSessionIfNeeded(nowSeconds = 2000L))
        assertEquals(0, refreshCalls.get())

        val expiredStorage = FakeTokenStorage(storedAccessToken = buildExpiredJwt(), storedRefreshToken = "expired-rt")
        val notifier = RecordingSessionNotifier()
        val expiredManager = TokenRefreshManager(expiredStorage, notifier) {
            Response.error(401, "{}".toResponseBody("application/json".toMediaType()))
        }

        assertFalse(expiredManager.refreshSessionIfNeeded(nowSeconds = 2000L))
        assertNull(expiredStorage.storedAccessToken)
        assertNull(expiredStorage.storedRefreshToken)
        assertEquals(1, notifier.expiredCount.get())

        val offlineExpiredStorage = FakeTokenStorage(storedAccessToken = buildExpiredJwt(), storedRefreshToken = "valid-rt")
        val offlineNotifier = RecordingSessionNotifier()
        val offlineManager = TokenRefreshManager(offlineExpiredStorage, offlineNotifier) {
            throw IOException("Offline")
        }
        assertTrue(offlineManager.refreshSessionIfNeeded(nowSeconds = 2000L))
        assertEquals("valid-rt", offlineExpiredStorage.storedRefreshToken)
        assertEquals(0, offlineNotifier.expiredCount.get())
    }

    @Test
    fun `authenticator retries standard api and websocket requests with new token`() {
        val storage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = "rt-1")
        val notifier = RecordingSessionNotifier()
        val manager = TokenRefreshManager(storage, notifier) {
            Response.success(RefreshTokenResponseDto("fresh-access", "rt-2"))
        }
        val authenticator = TokenAuthenticator(manager)

        val apiRequest = Request.Builder()
            .url("http://10.0.2.2:8080/api/v1/feed")
            .header("Authorization", "Bearer old-access")
            .build()
        val retriedApi = authenticator.authenticate(null, buildHttpResponse(apiRequest, 401))
        assertNotNull(retriedApi)
        assertEquals("Bearer fresh-access", retriedApi?.header("Authorization"))

        // Second consecutive 401 should stop retrying to avoid infinite loop
        val prior401 = buildHttpResponse(apiRequest, 401)
        val second401 = buildHttpResponse(retriedApi!!, 401, priorResponse = prior401)
        assertNull(authenticator.authenticate(null, second401))

        // WebSocket request also updates query parameter `token`
        val storageWs = FakeTokenStorage(storedAccessToken = "old-ws", storedRefreshToken = "rt-1")
        val managerWs = TokenRefreshManager(storageWs, notifier) {
            Response.success(RefreshTokenResponseDto("fresh-ws", "rt-2"))
        }
        val wsAuthenticator = TokenAuthenticator(managerWs)
        val wsRequest = Request.Builder()
            .url("http://10.0.2.2:8080/api/v1/ws?token=old-ws")
            .header("Authorization", "Bearer old-ws")
            .build()
        val retriedWs = wsAuthenticator.authenticate(null, buildHttpResponse(wsRequest, 401))
        assertNotNull(retriedWs)
        assertEquals("Bearer fresh-ws", retriedWs?.header("Authorization"))
        assertEquals("fresh-ws", retriedWs?.url?.queryParameter("token"))
    }

    @Test
    fun `authenticator skips login register refresh and logout endpoints`() {
        val storage = FakeTokenStorage(storedAccessToken = "old-access", storedRefreshToken = "rt-1")
        val notifier = RecordingSessionNotifier()
        val refreshCalls = AtomicInteger(0)
        val manager = TokenRefreshManager(storage, notifier) {
            refreshCalls.incrementAndGet()
            Response.success(RefreshTokenResponseDto("new", "new-rt"))
        }
        val authenticator = TokenAuthenticator(manager)

        listOf("auth/login", "auth/register", "auth/refresh", "auth/logout").forEach { endpoint ->
            val request = Request.Builder()
                .url("http://10.0.2.2:8080/api/v1/$endpoint")
                .build()
            assertNull(authenticator.authenticate(null, buildHttpResponse(request, 401)))
        }

        assertEquals(0, refreshCalls.get())
        assertEquals(0, notifier.expiredCount.get())
    }

    @Test
    fun `authInterceptor attaches token on protected routes and skips auth routes`() {
        val interceptor = AuthInterceptor { "token-123" }

        fun captureSentRequest(url: String): Request {
            lateinit var captured: Request
            val initial = Request.Builder().url(url).build()
            val chain = object : Interceptor.Chain {
                override fun request(): Request = initial
                override fun proceed(request: Request): okhttp3.Response {
                    captured = request
                    return buildHttpResponse(request, 200)
                }
                override fun connection(): Connection? = null
                override fun call(): okhttp3.Call = throw UnsupportedOperationException()
                override fun connectTimeoutMillis(): Int = 0
                override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
                override fun readTimeoutMillis(): Int = 0
                override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
                override fun writeTimeoutMillis(): Int = 0
                override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
            }
            interceptor.intercept(chain)
            return captured
        }

        assertEquals(
            "Bearer token-123",
            captureSentRequest("http://10.0.2.2:8080/api/v1/feed").header("Authorization")
        )
        assertNull(captureSentRequest("http://10.0.2.2:8080/api/v1/auth/login").header("Authorization"))
        assertNull(captureSentRequest("http://10.0.2.2:8080/api/v1/auth/register").header("Authorization"))
        assertNull(captureSentRequest("http://10.0.2.2:8080/api/v1/auth/refresh").header("Authorization"))
    }

    @Test
    fun `sessionEventBus markSessionActive drains unconsumed expiration event`() {
        val bus = SessionEventBus()
        bus.notifySessionExpired()
        bus.markSessionActive()

        runBlocking {
            val event = withTimeoutOrNull(100) { bus.sessionExpiredEvents.first() }
            assertNull(event)
        }
    }
}
