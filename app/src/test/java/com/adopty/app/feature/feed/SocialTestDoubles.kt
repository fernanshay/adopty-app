package com.adopty.app.feature.feed

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.PostType
import com.adopty.app.feature.favorites.FavoriteItem
import com.adopty.app.feature.favorites.FavoritesRepository
import kotlinx.coroutines.delay

/** Parte social en memoria, coherente con los contadores de [FakeData]. */
class FakeSocialRepository : SocialRepository {
    var forcedError: ApiError? = null
    val likedPets = mutableSetOf<Long>()
    val likeCalls = mutableListOf<Pair<Long, Boolean>>()
    var comments: List<Comment> = emptyList()
    val sent = mutableListOf<String>()

    override suspend fun getSocialByPet(): ApiResult<Map<Long, PostSocial>> = result {
        FakeData.posts.filter { it.type == PostType.ADOPTION }.associate { post ->
            post.id to PostSocial(publicationId(post.id), post.likeCount, post.commentCount, post.id in likedPets)
        }
    }

    override suspend fun setLiked(publicationId: Long, liked: Boolean): ApiResult<Unit> {
        likeCalls += publicationId to liked
        delay(100)
        return result {}
    }

    override suspend fun getComments(publicationId: Long): ApiResult<List<Comment>> {
        delay(100)
        return result { comments }
    }

    override suspend fun addComment(publicationId: Long, content: String): ApiResult<Comment> {
        sent += content
        delay(100)
        return result { Comment(99, "Yo", content) }
    }

    private fun <T> result(data: () -> T): ApiResult<T> =
        forcedError?.let { ApiResult.Failure(it) } ?: ApiResult.Success(data())

    companion object {
        fun publicationId(petId: Long) = petId + 1000
    }
}

class FakeFavoritesRepository : FavoritesRepository {
    var forcedError: ApiError? = null
    val saved = mutableSetOf<Long>()
    var items: List<FavoriteItem> = emptyList()

    override suspend fun getSavedIds(): ApiResult<Set<Long>> = result { saved.toSet() }

    val savedPets = mutableSetOf<Long>()

    override suspend fun isPetSaved(petId: Long): ApiResult<Boolean> = result { petId in savedPets }

    override suspend fun setPetSaved(petId: Long, saved: Boolean): ApiResult<Unit> = result {
        if (saved) savedPets += petId else savedPets -= petId
    }

    override suspend fun getFavorites(): ApiResult<List<FavoriteItem>> {
        delay(100)
        return result { items }
    }

    override suspend fun setSaved(publicationId: Long, saved: Boolean): ApiResult<Unit> {
        delay(100)
        return result {
            if (saved) this.saved += publicationId else this.saved -= publicationId
        }
    }

    private fun <T> result(data: () -> T): ApiResult<T> =
        forcedError?.let { ApiResult.Failure(it) } ?: ApiResult.Success(data())
}
