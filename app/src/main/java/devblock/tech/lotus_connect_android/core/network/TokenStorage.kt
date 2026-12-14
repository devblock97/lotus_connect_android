package devblock.tech.lotus_connect_android.core.network

/**
 * Abstraction over persisted authentication tokens so network components stay testable
 * without depending on Android Keystore or SharedPreferences directly.
 */
interface TokenStorage {
    fun getAccessToken(): String?
    fun getRefreshToken(): String?
    fun saveTokens(accessToken: String, refreshToken: String)
    fun clearSession()
}
