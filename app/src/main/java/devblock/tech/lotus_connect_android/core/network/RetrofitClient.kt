package devblock.tech.lotus_connect_android.core.network

import devblock.tech.lotus_connect_android.feature.auth.data.dto.RefreshTokenRequest
import devblock.tech.lotus_connect_android.feature.auth.data.service.AuthApiService
import devblock.tech.lotus_connect_android.feature.chat.data.service.ChatService
import devblock.tech.lotus_connect_android.feature.contacts.data.service.ContactsService
import devblock.tech.lotus_connect_android.feature.home.data.service.FeedService
import devblock.tech.lotus_connect_android.feature.notifications.data.service.NotificationService
import devblock.tech.lotus_connect_android.feature.settings.data.service.ProfileService
import devblock.tech.lotus_connect_android.feature.stories.data.service.StoryService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val BASE_URL = "http://10.0.2.2:8080/api/v1/"

    @Volatile
    private var tokenStorage: TokenStorage? = null

    @Volatile
    private var sessionNotifier: SessionEventNotifier = SessionManager

    fun initialize(
        tokenStorage: TokenStorage,
        sessionNotifier: SessionEventNotifier = SessionManager
    ) {
        this.tokenStorage = tokenStorage
        this.sessionNotifier = sessionNotifier
    }

    private val dynamicTokenStorage = object : TokenStorage {
        override fun getAccessToken(): String? = tokenStorage?.getAccessToken()
        override fun getRefreshToken(): String? = tokenStorage?.getRefreshToken()
        override fun saveTokens(accessToken: String, refreshToken: String) {
            tokenStorage?.saveTokens(accessToken, refreshToken)
        }
        override fun clearSession() {
            tokenStorage?.clearSession()
        }
    }

    private val dynamicSessionNotifier = object : SessionEventNotifier {
        override fun markSessionActive() {
            sessionNotifier.markSessionActive()
        }
        override fun notifySessionExpired() {
            sessionNotifier.notifySessionExpired()
        }
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // Separate client without AuthInterceptor/TokenAuthenticator prevents recursive 401 refresh loops
    private val refreshOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val refreshAuthApiService: AuthApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(refreshOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AuthApiService::class.java)
    }

    val tokenRefreshManager: TokenRefreshManager by lazy {
        TokenRefreshManager(
            tokenStorage = dynamicTokenStorage,
            sessionNotifier = dynamicSessionNotifier,
            refreshCall = { refreshToken ->
                refreshAuthApiService.refreshToken(RefreshTokenRequest(refreshToken)).execute()
            }
        )
    }

    private val authInterceptor = AuthInterceptor {
        tokenStorage?.getAccessToken()
    }

    private val tokenAuthenticator = TokenAuthenticator(tokenRefreshManager)

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .addInterceptor(authInterceptor)
        .authenticator(tokenAuthenticator)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val authApiService: AuthApiService by lazy {
        retrofit.create(AuthApiService::class.java)
    }

    val notificationApiService: NotificationService by lazy {
        retrofit.create(NotificationService::class.java)
    }

    val contactsApiService: ContactsService by lazy {
        retrofit.create(ContactsService::class.java)
    }

    val chatApiService: ChatService by lazy {
        retrofit.create(ChatService::class.java)
    }

    val feedApiService: FeedService by lazy {
        retrofit.create(FeedService::class.java)
    }

    val profileService: ProfileService by lazy {
        retrofit.create(ProfileService::class.java)
    }

    val storyService: StoryService by lazy {
        retrofit.create(StoryService::class.java)
    }
}