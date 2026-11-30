package com.adopty.app.feature.feed

import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.PostType
import com.adopty.app.domain.model.ReportType
import java.time.Duration
import java.time.LocalDateTime

/** Qué chip de estado lleva la tarjeta. */
enum class PostStatus { ADOPTION, LOST, FOUND }

/** Tiempo transcurrido desde la publicación, para "Hace 2 horas". La UI lo convierte en texto. */
sealed interface RelativeTime {
    data object JustNow : RelativeTime
    data class Minutes(val value: Int) : RelativeTime
    data class Hours(val value: Int) : RelativeTime
    data class Days(val value: Int) : RelativeTime
    data class Weeks(val value: Int) : RelativeTime
}

/** FEED_CA08: la insignia "96% compatible contigo" solo va en adopciones con puntaje. */
val FeedPost.showsCompatibilityBadge: Boolean
    get() = type == PostType.ADOPTION && compatibilityScore != null

val FeedPost.status: PostStatus
    get() = when {
        type == PostType.ADOPTION -> PostStatus.ADOPTION
        reportType == ReportType.LOST -> PostStatus.LOST
        else -> PostStatus.FOUND
    }

/** Una fecha futura (relojes desfasados) cuenta como "recién". */
fun relativeTime(from: LocalDateTime, now: LocalDateTime): RelativeTime {
    val minutes = Duration.between(from, now).toMinutes()
    return when {
        minutes < 1 -> RelativeTime.JustNow
        minutes < 60 -> RelativeTime.Minutes(minutes.toInt())
        minutes < 60 * 24 -> RelativeTime.Hours((minutes / 60).toInt())
        minutes < 60 * 24 * 7 -> RelativeTime.Days((minutes / (60 * 24)).toInt())
        else -> RelativeTime.Weeks((minutes / (60 * 24 * 7)).toInt())
    }
}

/**
 * FEED_CA07: pedir la página siguiente cuando falten [threshold] publicaciones o menos por mostrar.
 * [lastVisibleIndex] es -1 si todavía no hay nada visible.
 */
fun shouldLoadMore(lastVisibleIndex: Int, totalItems: Int, threshold: Int = 2): Boolean =
    lastVisibleIndex >= 0 && lastVisibleIndex >= totalItems - 1 - threshold

/** SOC_CA05: texto que se comparte. [headline] ya viene traducido; las partes vacías se omiten. */
fun shareText(headline: String, description: String, place: String?): String =
    listOfNotNull(headline, description, place).filter { it.isNotBlank() }.joinToString("\n")
