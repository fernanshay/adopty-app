package com.adopty.app.navigation

import kotlinx.serialization.serializer

private val authRouteNames: Set<String> = setOf(
    serializer<StartRoute>().descriptor.serialName,
    serializer<LoginRoute>().descriptor.serialName,
    serializer<RegisterRoute>().descriptor.serialName,
)

/** `true` si la ruta es inicio, login o registro. Sirve para no mandar al Login a quien ya está en él. */
fun isAuthRoute(currentRoute: String?): Boolean {
    if (currentRoute == null) return false
    // La ruta puede traer argumentos: "Nombre/{arg}" o "Nombre?arg={arg}".
    return currentRoute.substringBefore('/').substringBefore('?') in authRouteNames
}
