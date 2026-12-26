package devblock.tech.lotus_connect_android.feature.notifications.data.datasources

import devblock.tech.lotus_connect_android.feature.notifications.data.dto.NotificationResponseDto
import devblock.tech.lotus_connect_android.feature.notifications.data.service.NotificationService
import devblock.tech.lotus_connect_android.feature.notifications.domain.entities.NotificationEntity
import retrofit2.HttpException

class NotificationRemoteDataSource(
    private val notificationService: NotificationService
) {
    suspend fun getNotifications(cursor: String?, limit: Int): List<NotificationEntity> {
        val response = notificationService.getNotifications(cursor, limit)
        if (response.isSuccessful) {
            return response.body().orEmpty()
        }
        throw HttpException(response)
    }

    suspend fun deleteNotification(notificationId: String): NotificationResponseDto {
        val response = notificationService.deleteNotification(notificationId)
        if (response.isSuccessful) {
            return response.body() ?: NotificationResponseDto(success = true, message = "Deleted")
        }
        throw HttpException(response)
    }

    suspend fun readNotification(notificationId: String): NotificationResponseDto {
        val response = notificationService.readNotification(notificationId)
        if (response.isSuccessful) {
            return response.body() ?: NotificationResponseDto(success = true, message = "Marked as read")
        }
        throw HttpException(response)
    }

    suspend fun readAllNotifications(): NotificationResponseDto {
        val response = notificationService.readAllNotifications()
        if (response.isSuccessful) {
            return response.body() ?: NotificationResponseDto(success = true, message = "All marked as read")
        }
        throw HttpException(response)
    }

    suspend fun deleteAllNotifications(): NotificationResponseDto {
        val response = notificationService.deleteAllNotifications()
        if (response.isSuccessful) {
            return response.body() ?: NotificationResponseDto(success = true, message = "All deleted")
        }
        throw HttpException(response)
    }
}
