package devblock.tech.lotus_connect_android.core.network

import devblock.tech.lotus_connect_android.feature.auth.data.dto.RefreshTokenResponseDto
import retrofit2.Response
import java.io.IOException

/**
 * Coordinates thread-safe refresh token rotation so concurrent 401 responses trigger only
 * one `/auth/refresh` request and share the resulting rotated token pair.
 */
class TokenRefreshManager(
    private val tokenStorage: TokenStorage,
    private val sessionNotifier: SessionEventNotifier,
    private val refreshCall: (refreshToken: String) -> Response<RefreshTokenResponseDto>
) {
    private val lock = Any()

    /**
     * Refreshes the access token after a failed 401 request. If another thread already rotated
     * the access token since [failedAccessToken] was sent, returns the newer token without
     * spending the rotated refresh token again.
     */
    fun refreshTokenForFailedRequest(failedAccessToken: String?): String? {
        synchronized(lock) {
            val currentAccessToken = tokenStorage.getAccessToken()
            if (!currentAccessToken.isNullOrBlank() && currentAccessToken != failedAccessToken) {
                return currentAccessToken
            }
            return performRefreshLocked()
        }
    }

    /**
     * Validates or proactively refreshes an expired access token at startup.
     * Returns `true` if a valid session remains (including when refresh fails transiently due to
     * network/5xx errors), or `false` if the refresh token is missing/expired and session was cleared.
     */
    fun refreshSessionIfNeeded(
        nowSeconds: Long = System.currentTimeMillis() / 1000L
    ): Boolean {
        synchronized(lock) {
            val accessToken = tokenStorage.getAccessToken()
            if (!accessToken.isNullOrBlank() && !JwtUtils.isTokenExpired(accessToken, nowSeconds = nowSeconds)) {
                sessionNotifier.markSessionActive()
                return true
            }

            val refreshedToken = performRefreshLocked()
            if (refreshedToken != null) {
                return true
            }

            // Keep session on transient network/server errors; clear only when server rejected tokens
            return !tokenStorage.getRefreshToken().isNullOrBlank()
        }
    }

    private fun performRefreshLocked(): String? {
        val currentRefreshToken = tokenStorage.getRefreshToken()
        if (currentRefreshToken.isNullOrBlank()) {
            expireSession()
            return null
        }

        return try {
            val response = refreshCall(currentRefreshToken)
            if (response.isSuccessful) {
                val body = response.body()
                val newAccessToken = body?.accessToken?.takeIf { it.isNotBlank() }
                if (newAccessToken != null) {
                    val newRefreshToken = body.refreshToken?.takeIf { it.isNotBlank() } ?: currentRefreshToken
                    tokenStorage.saveTokens(
                        accessToken = newAccessToken,
                        refreshToken = newRefreshToken
                    )
                    sessionNotifier.markSessionActive()
                    newAccessToken
                } else {
                    expireSession()
                    null
                }
            } else if (response.code() in REJECTED_STATUS_CODES) {
                expireSession()
                null
            } else {
                null
            }
        } catch (_: IOException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun expireSession() {
        tokenStorage.clearSession()
        sessionNotifier.notifySessionExpired()
    }

    companion object {
        private val REJECTED_STATUS_CODES = setOf(400, 401, 403)
    }
}
