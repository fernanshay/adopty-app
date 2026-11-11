package com.adopty.app.navigation

import kotlinx.serialization.Serializable

// Rutas con tipo (Navigation Compose + kotlinx.serialization): el compilador valida los argumentos.

@Serializable data object FeedRoute
@Serializable data object MapRoute
@Serializable data object ReportRoute
@Serializable data object MessagesRoute
@Serializable data object ProfileRoute
@Serializable data class PetRoute(val petId: Long)

/** Detalle de un reporte: provisional hasta que tenga spec (spec 01, FEED_CA09). */
@Serializable data class ReportDetailRoute(val reportId: Long)
