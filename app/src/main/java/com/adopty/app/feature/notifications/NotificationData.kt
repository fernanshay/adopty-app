package com.adopty.app.feature.notifications

import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.data.mapper.toBackendDateTime
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.Serializable
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Una notificación dentro de la app (HU-14). */
data class AppNotification(val id: Long, val title: String, val message: String, val read: Boolean, val createdAt: Instant)

/** NotificationResponseDTO del backend. El `type` no se usa todavía. */
@Serializable
data class NotificationDto(
    val idNotification: Long,
    val title: String = "",
    val message: String = "",
    val read: Boolean = false,
    val createdAt: String,
)

interface NotificationsApi {

    @GET("api/notifications")
    suspend fun notifications(): List<NotificationDto>

    /** Los dos `PATCH` responden 204 sin cuerpo. */
    @PATCH("api/notifications/{id}/read")
    suspend fun markRead(@Path("id") id: Long): Response<Unit>

    @PATCH("api/notifications/read-all")
    suspend fun markAllRead(): Response<Unit>
}

interface NotificationRepository {
    suspend fun notifications(): ApiResult<List<AppNotification>>
    suspend fun markRead(id: Long): ApiResult<Unit>
    suspend fun markAllRead(): ApiResult<Unit>
}

class RemoteNotificationRepository @Inject constructor(private val api: NotificationsApi) : NotificationRepository {

    override suspend fun notifications(): ApiResult<List<AppNotification>> =
        safeApiCall { api.notifications().map { it.toNotification() } }

    override suspend fun markRead(id: Long): ApiResult<Unit> = safeApiCall { api.markRead(id).orThrow() }

    override suspend fun markAllRead(): ApiResult<Unit> = safeApiCall { api.markAllRead().orThrow() }

    private fun Response<Unit>.orThrow() {
        if (!isSuccessful) throw HttpException(this)
    }

    /** El backend manda la hora sin zona: se toma la del celular. */
    private fun NotificationDto.toNotification() = AppNotification(
        id = idNotification,
        title = title,
        message = message,
        read = read,
        createdAt = createdAt.toBackendDateTime("createdAt").atZone(ZoneId.systemDefault()).toInstant(),
    )
}

@Module
@InstallIn(SingletonComponent::class)
object NotificationsModule {

    @Provides
    @Singleton
    fun provideNotificationsApi(retrofit: Retrofit): NotificationsApi = retrofit.create(NotificationsApi::class.java)

    @Provides
    @Singleton
    fun provideNotificationRepository(remote: RemoteNotificationRepository): NotificationRepository = remote
}
