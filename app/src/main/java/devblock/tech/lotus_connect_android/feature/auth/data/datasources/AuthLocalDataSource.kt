package devblock.tech.lotus_connect_android.feature.auth.data.datasources

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import devblock.tech.lotus_connect_android.core.network.SessionManager
import devblock.tech.lotus_connect_android.core.network.TokenStorage
import devblock.tech.lotus_connect_android.feature.auth.domain.entities.User

class AuthLocalDataSource(context: Context) : TokenStorage {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "auth_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveSession(accessToken: String, refreshToken: String, user: User) {
        prefs.edit {
            putString("access_token", accessToken)
                .putString("refresh_token", refreshToken)
                .putString("user_id", user.id)
                .putString("user_name", user.username)
                .putString("user_email", user.email)
                .putString("user_fullname", user.fullName)
                .putString("avatar", user.avatarUrl)
        }
        SessionManager.markSessionActive()
    }

    fun updateCachedUser(user: User) {
        prefs.edit {
            putString("user_id", user.id)
                .putString("user_name", user.username)
                .putString("user_email", user.email)
                .putString("user_fullname", user.fullName)
                .putString("avatar", user.avatarUrl)
        }
    }

    override fun saveTokens(accessToken: String, refreshToken: String) {
        prefs.edit {
            putString("access_token", accessToken)
                .putString("refresh_token", refreshToken)
        }
    }

    fun hasSession(): Boolean =
        !getAccessToken().isNullOrBlank() || !getRefreshToken().isNullOrBlank()

    override fun getAccessToken(): String? = prefs.getString("access_token", null)

    fun getCachedUser(): User? {
        val id = prefs.getString("user_id", null) ?: return null
        val username = prefs.getString("user_name", "") ?: ""
        val email = prefs.getString("user_email", "") ?: ""
        val fullName = prefs.getString("user_fullname", null)
        val avatar = prefs.getString("avatar", null)
        println("check avatar url get: $avatar")
        return User(
            id = id,
            username = username,
            email = email,
            fullName = fullName,
            avatarUrl = avatar
        )
    }

    override fun getRefreshToken(): String? = prefs.getString("refresh_token", null)

    override fun clearSession() {
        prefs.edit { clear() }
    }

    companion object {
        @Volatile
        private var instance: AuthLocalDataSource? = null

        fun getInstance(context: Context): AuthLocalDataSource {
            return instance ?: synchronized(this) {
                instance ?: AuthLocalDataSource(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}