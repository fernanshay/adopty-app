package com.adopty.app.navigation

import kotlinx.serialization.Serializable

// Rutas con tipo (Navigation Compose + kotlinx.serialization): el compilador valida los argumentos.

// Acceso (spec 00): no son pestañas y no llevan barra inferior.

/** Pantalla inicial: lee la sesión guardada y decide a dónde ir (AUTH_CA08). */
@Serializable data object StartRoute

/** Login. Los argumentos eligen el aviso que se muestra arriba (AUTH_CA06 y AUTH_CA13). */
@Serializable data class LoginRoute(val sessionExpired: Boolean = false, val accountCreated: Boolean = false)

@Serializable data object RegisterRoute

@Serializable data object FeedRoute
@Serializable data object MapRoute
@Serializable data object ReportRoute
@Serializable data object MessagesRoute
@Serializable data object ProfileRoute
@Serializable data class PetRoute(val petId: Long)

/** Chat con un albergue (spec 04, 4B). Se abre desde la lista de Mensajes o al contactar desde un perfil. */
@Serializable data class ChatRoute(val conversationId: Long)

/** Publicar mascota (spec 10). Solo la ve un albergue: el botón central lo lleva aquí (PUB_CA01). */
@Serializable data object PublicationNewRoute

/** Detalle de un reporte: provisional hasta que tenga spec (spec 01, FEED_CA09). */
@Serializable data class ReportDetailRoute(val reportId: Long)

// Rutas de las funcionalidades del sprint 5 que todavía no tienen una entrada en la interfaz.

/** Reporte guiado con asistente (HU-08). */
@Serializable data object ReportAssistantRoute

/** Lista de favoritos (HU-16). */
@Serializable data object FavoritesRoute

/** Notificaciones dentro de la app (HU-14). */
@Serializable data object NotificationsRoute

/** Solicitudes que recibe un albergue (HU-11). */
@Serializable data object ShelterRequestsRoute

/** Test de adopción: provisional hasta S5 (spec 05). Se llega desde PET_CA02. */
@Serializable data object AdoptionTestRoute
