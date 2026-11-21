package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.data.mapper.toFeedPost
import com.adopty.app.data.remote.FeedApi
import com.adopty.app.data.remote.PetApi
import com.adopty.app.data.remote.dto.PetResponseDto
import com.adopty.app.data.remote.dto.ReportResponseDto
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.domain.model.FeedPage
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.PostType
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import retrofit2.HttpException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Feed con el backend real (spec 01, F1). El backend no tiene un feed unificado: se combinan las
 * publicaciones de adopción (cada una con su mascota, pedidas en paralelo) y los reportes abiertos, ordenados del
 * más reciente al más antiguo. El backend no pagina, así que todo llega en la página 0.
 * Los "me gusta" se guardan en memoria hasta que exista F2.
 */
@Singleton
class RemoteFeedRepository @Inject constructor(
    private val feedApi: FeedApi,
    private val petApi: PetApi,
) : FeedRepository {

    private val likedKeys: MutableSet<String> = ConcurrentHashMap.newKeySet()

    override suspend fun getFeed(filter: FeedFilter, page: Int): ApiResult<FeedPage> {
        if (page > 0) return ApiResult.Success(FeedPage(emptyList(), page, hasMore = false))
        return safeApiCall {
            coroutineScope {
                val adoption = if (filter == FeedFilter.ALL || filter == FeedFilter.ADOPTION) {
                    async { adoptionPosts() }
                } else {
                    null
                }
                val reports = when (filter) {
                    // La lista completa `GET /api/reports` ya no existe: se piden los dos tipos.
                    FeedFilter.ALL -> async {
                        listOf(REPORT_LOST, REPORT_FOUND)
                            .map { type -> async { feedApi.getReportsByType(type) } }
                            .awaitAll()
                            .flatten()
                    }
                    FeedFilter.LOST, FeedFilter.FOUND -> async { feedApi.getReportsByType(filter.name) }
                    FeedFilter.ADOPTION -> null
                }
                val openReports = reports?.await().orEmpty().filter { it.status != STATUS_CLOSED }
                val posts = adoption?.await().orEmpty() + openReports.map { it.toPost() }
                FeedPage(posts.sortedByDescending { it.createdAt }, page = 0, hasMore = false)
            }
        }
    }

    override suspend fun setLiked(post: FeedPost, liked: Boolean): ApiResult<Unit> {
        if (liked) likedKeys += post.key else likedKeys -= post.key
        return ApiResult.Success(Unit)
    }

    private suspend fun adoptionPosts(): List<FeedPost> = coroutineScope {
        feedApi.getPublications()
            .map { publication ->
                async {
                    petOrNull(publication.petId)?.let { pet ->
                        publication.toFeedPost(pet, likedByMe = key(PostType.ADOPTION, publication.petId) in likedKeys)
                    }
                }
            }
            .awaitAll()
            .filterNotNull()
    }

    /** Si la mascota de una publicación ya no existe (404), esa publicación se omite. */
    private suspend fun petOrNull(petId: Long): PetResponseDto? = try {
        petApi.getPet(petId)
    } catch (e: HttpException) {
        if (e.code() == HTTP_NOT_FOUND) null else throw e
    }

    private fun ReportResponseDto.toPost() =
        toFeedPost(likedByMe = key(PostType.REPORT, idReport) in likedKeys)

    /** Igual que [FeedPost.key]. */
    private fun key(type: PostType, id: Long) = "$type-$id"

    private companion object {
        const val HTTP_NOT_FOUND = 404
        const val REPORT_LOST = "LOST"
        const val REPORT_FOUND = "FOUND"

        /** Un reporte cerrado (el animal ya apareció o se resolvió) deja de mostrarse. */
        const val STATUS_CLOSED = "CLOSED"
    }
}
