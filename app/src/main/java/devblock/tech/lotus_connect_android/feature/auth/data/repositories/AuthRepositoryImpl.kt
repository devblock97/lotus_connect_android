package devblock.tech.lotus_connect_android.feature.auth.data.repositories

import devblock.tech.lotus_connect_android.core.network.TokenRefreshManager
import devblock.tech.lotus_connect_android.feature.auth.data.datasources.AuthLocalDataSource
import devblock.tech.lotus_connect_android.feature.auth.data.datasources.AuthRemoteDataSource
import devblock.tech.lotus_connect_android.feature.auth.data.dto.LoginRequest
import devblock.tech.lotus_connect_android.feature.auth.data.dto.RegisterRequest
import devblock.tech.lotus_connect_android.feature.auth.domain.entities.User
import devblock.tech.lotus_connect_android.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AuthRepositoryImpl(
    private val remoteDataSource: AuthRemoteDataSource,
    private val localDataSource: AuthLocalDataSource,
    private val tokenRefreshManager: TokenRefreshManager? = null
) : AuthRepository {

    override suspend fun login(
        email: String,
        password: String,
        platform: String?,
        deviceToken: String?
    ): Result<User> = runCatching {
        val response = remoteDataSource.login(
            LoginRequest(
                email = email,
                password = password,
                platform = platform,
                deviceToken = deviceToken
            )
        )


        val domainUser = response.user.toDomain()

        localDataSource.saveSession(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken,
            user = domainUser
        )
        domainUser
    }

    override suspend fun register(
        fullName: String,
        username: String,
        email: String,
        password: String
    ): Result<User> = runCatching {
        val response = remoteDataSource.register(
            RegisterRequest(
                username = username,
                fullName = fullName,
                email = email,
                password = password
            )
        )

        val domainUser = response.toDomain()
        domainUser
    }

    override suspend fun logout(): Result<Unit> = runCatching {
        val refreshToken = localDataSource.getRefreshToken()
        // Clear local session before remote call so immediate UI logout never leaves stale auth state
        localDataSource.clearSession()

        if (!refreshToken.isNullOrEmpty()) {
            try {
                remoteDataSource.logout(refreshToken)
            } catch (e: Exception) {

            }
        }
    }

    override suspend fun getCachedUser(): User? {
        return localDataSource.getCachedUser()
    }

    override suspend fun ensureValidSession(): Boolean {
        localDataSource.getCachedUser() ?: return false
        if (!localDataSource.hasSession()) {
            localDataSource.clearSession()
            return false
        }

        val refreshManager = tokenRefreshManager
            ?: return !localDataSource.getAccessToken().isNullOrBlank()

        return withContext(Dispatchers.IO) {
            refreshManager.refreshSessionIfNeeded()
        }
    }

}