package com.adopty.app.feature.feed

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Parte social de PublicationResponseDTO (backend `8823d53`). */
@Serializable
data class PublicationSocialDto(
    val idPublication: Long,
    val petId: Long,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val likedByCurrentUser: Boolean = false,
)

@Serializable
data class CommentDto(
    val idComment: Long,
    val firstName: String? = null,
    val lastName: String? = null,
    val content: String,
)

@Serializable
data class CommentRequestDto(val content: String)

/** Likes y comentarios (HU-15, spec 11). */
interface SocialApi {
    @GET("api/publications/type")
    suspend fun getPublications(@Query("publicationType") type: String = "ADOPTION"): List<PublicationSocialDto>

    @POST("api/publications/{id}/like")
    suspend fun like(@Path("id") publicationId: Long): Response<Unit>

    @DELETE("api/publications/{id}/like")
    suspend fun unlike(@Path("id") publicationId: Long): Response<Unit>

    @GET("api/publications/{id}/comments")
    suspend fun getComments(@Path("id") publicationId: Long): List<CommentDto>

    @POST("api/publications/{id}/comments")
    suspend fun addComment(@Path("id") publicationId: Long, @Body request: CommentRequestDto): CommentDto
}
