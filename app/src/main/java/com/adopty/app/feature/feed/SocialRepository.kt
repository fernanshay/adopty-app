package com.adopty.app.feature.feed

import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject

data class PostSocial(
    val publicationId: Long,
    val likeCount: Int,
    val commentCount: Int,
    val likedByMe: Boolean,
)

data class Comment(val id: Long, val author: String, val content: String)

interface SocialRepository {
    /** Likes y comentarios de las publicaciones activas, por id de mascota. */
    suspend fun getSocialByPet(): ApiResult<Map<Long, PostSocial>>
    suspend fun setLiked(publicationId: Long, liked: Boolean): ApiResult<Unit>
    suspend fun getComments(publicationId: Long): ApiResult<List<Comment>>
    suspend fun addComment(publicationId: Long, content: String): ApiResult<Comment>
}

class RemoteSocialRepository @Inject constructor(private val api: SocialApi) : SocialRepository {

    override suspend fun getSocialByPet(): ApiResult<Map<Long, PostSocial>> = safeApiCall {
        api.getPublications().associate {
            it.petId to PostSocial(it.idPublication, it.likesCount, it.commentsCount, it.likedByCurrentUser)
        }
    }

    /** Un 409 al marcar o un 404 al quitar significan que ya estaba como se pedía (SOC_CA02). */
    override suspend fun setLiked(publicationId: Long, liked: Boolean): ApiResult<Unit> = safeApiCall {
        if (liked) {
            api.like(publicationId).orThrow(alreadyDone = 409)
        } else {
            api.unlike(publicationId).orThrow(alreadyDone = 404)
        }
    }

    override suspend fun getComments(publicationId: Long): ApiResult<List<Comment>> =
        safeApiCall { api.getComments(publicationId).map { it.toComment() } }

    override suspend fun addComment(publicationId: Long, content: String): ApiResult<Comment> =
        safeApiCall { api.addComment(publicationId, CommentRequestDto(content)).toComment() }

    private fun CommentDto.toComment() = Comment(
        id = idComment,
        author = listOfNotNull(firstName, lastName).joinToString(" "),
        content = content,
    )

    private fun Response<Unit>.orThrow(alreadyDone: Int) {
        if (!isSuccessful && code() != alreadyDone) throw HttpException(this)
    }
}
