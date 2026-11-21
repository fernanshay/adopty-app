package com.adopty.app.domain.model

import java.time.LocalDateTime

enum class PostType { ADOPTION, REPORT }

/** Chips del feed (spec 01, FEED_CA05). */
enum class FeedFilter { ALL, ADOPTION, LOST, FOUND }

data class PostAuthor(
    val id: Long,
    val name: String,
    val avatarUrl: String?,
    val verified: Boolean,
)

/** Datos de la mascota que muestra la tarjeta. En reportes [id] es nulo (el animal no está registrado). */
data class PostPet(
    val id: Long?,
    val name: String,
    /** Nulo en reportes del backend real (el reporte no indica especie). */
    val specie: Specie?,
    val breed: String,
    val ageYears: Int?,
    val photoUrls: List<String>,
)

/**
 * Tarjeta del Feed (spec 01): una publicación de adopción o un reporte (ver GLOSSARY.md).
 * [id] es el id de la mascota (ADOPTION, porque el backend no envía id de publicación y una mascota tiene una
 * sola publicación activa) o el id del reporte (REPORT); como vienen de tablas distintas, la clave única en la
 * lista es [key].
 */
data class FeedPost(
    val id: Long,
    val type: PostType,
    /** Nulo con el backend real: la publicación no trae autor (ver api-contract.md → F1). */
    val author: PostAuthor?,
    val pet: PostPet,
    /** Nulo con el backend real: ni la mascota ni la publicación tienen distrito. */
    val district: String?,
    val createdAt: LocalDateTime,
    val description: String,
    val tags: List<String>,
    val hashtags: List<String>,
    val compatibilityScore: Int?,
    val aiBadge: String?,
    val lastSeenText: String?,
    val reportType: ReportType?,
    val likeCount: Int,
    val commentCount: Int,
    val likedByMe: Boolean,
    val savedByMe: Boolean,
) {
    val key: String get() = "$type-$id"
}

/** Una página del feed. [hasMore] indica si hay que pedir la siguiente (FEED_CA07). */
data class FeedPage(
    val posts: List<FeedPost>,
    val page: Int,
    val hasMore: Boolean,
)
