package devblock.tech.lotus_connect_android.core.network

import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class TokenAuthenticator(
    private val tokenRefreshManager: TokenRefreshManager
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        val request = response.request
        val path = request.url.encodedPath

        if (isExcludedAuthEndpoint(path)) {
            return null
        }

        // Stop after one auth retry so a persistently failing token cannot loop forever
        if (responseCount(response) >= MAX_RETRY_COUNT) {
            return null
        }

        val failedAccessToken = extractAccessToken(request)
        val newAccessToken = tokenRefreshManager.refreshTokenForFailedRequest(failedAccessToken)
            ?: return null

        return rebuildRequestWithToken(request, newAccessToken)
    }

    private fun isExcludedAuthEndpoint(path: String): Boolean {
        return path.contains("/auth/login") ||
            path.contains("/auth/register") ||
            path.contains("/auth/refresh") ||
            path.contains("/auth/logout")
    }

    private fun extractAccessToken(request: Request): String? {
        val authHeader = request.header("Authorization")
        if (!authHeader.isNullOrBlank() && authHeader.startsWith("Bearer ", ignoreCase = true)) {
            return authHeader.substring(7).trim()
        }
        return request.url.queryParameter("token")
    }

    private fun rebuildRequestWithToken(request: Request, newAccessToken: String): Request {
        val builder = request.newBuilder()
            .header("Authorization", "Bearer $newAccessToken")

        // WebSocket handshakes pass the access token in the query string as well
        if (request.url.queryParameter("token") != null) {
            val updatedUrl = request.url.newBuilder()
                .setQueryParameter("token", newAccessToken)
                .build()
            builder.url(updatedUrl)
        }

        return builder.build()
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    companion object {
        private const val MAX_RETRY_COUNT = 2
    }
}
