package com.adopty.app.navigation

import kotlinx.serialization.Serializable

// Rutas con tipo (Navigation Compose + kotlinx.serialization): el compilador valida los argumentos.

@Serializable data object FeedRoute
@Serializable data object MapRoute
@Serializable data object ReportRoute
@Serializable data object MessagesRoute
@Serializable data object ProfileRoute
@Serializable data class PetRoute(val petId: Long)
