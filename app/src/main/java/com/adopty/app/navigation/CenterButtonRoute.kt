package com.adopty.app.navigation

import com.adopty.app.domain.model.Role

/**
 * A dónde lleva el botón central de la barra inferior (PUB_CA01, REP_CA01). El backend solo deja crear reportes a
 * `USER` y `ADMIN`, así que un albergue (`SHELTER`) va directo a publicar una mascota.
 */
fun centerButtonRoute(role: Role?): Any = if (role == Role.SHELTER) PublicationNewRoute else ReportRoute
