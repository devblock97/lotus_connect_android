package devblock.tech.lotus_connect_android.feature.notifications.data.repositories

import devblock.tech.lotus_connect_android.feature.notifications.data.datasources.NotificationRemoteDataSource
import devblock.tech.lotus_connect_android.feature.notifications.data.dto.NotificationResponseDto
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationEntity
import devblock.tech.lotus_connect_android.feature.notifications.domain.repositories.NotificationRepository
import kotlinx.coroutines.CancellationException

class NotificationRepositoryImpl(
    private val remoteDataSource: NotificationRemoteDataSource
) : NotificationRepository {

    override suspend fun getNotifications(
        cursor: String?,
        limit: Int
    ): Result<List<NotificationEntity>> = safeCall {
        remoteDataSource.getNotifications(cursor, limit)
    }

    override suspend fun markAsRead(notificationId: String): Result<NotificationResponseDto> = safeCall {
        remoteDataSource.readNotification(notificationId)
    }

    override suspend fun deleteNotification(notificationId: String): Result<NotificationResponseDto> = safeCall {
        remoteDataSource.deleteNotification(notificationId)
    }

    override suspend fun readAllNotifications(): Result<NotificationResponseDto> = safeCall {
        remoteDataSource.readAllNotifications()
    }

    override suspend fun deleteAllNotifications(): Result<NotificationResponseDto> = safeCall {
        remoteDataSource.deleteAllNotifications()
    }

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }
}
