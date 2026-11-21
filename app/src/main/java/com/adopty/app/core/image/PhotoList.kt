package com.adopty.app.core.image

/**
 * Lista ordenada de fotos elegidas (PUB_CA03, REP_CA03): de 1 a [MAX], la primera es la principal.
 * Genérica para probarla sin Android; la app la usa con `Uri`.
 */
object PhotoList {

    const val MAX = 5

    /** Agrega al final, sin repetir y sin pasar de [MAX]. */
    fun <T> add(current: List<T>, picked: List<T>): List<T> =
        (current + picked.filter { it !in current }.distinct()).take(MAX)

    fun <T> remove(current: List<T>, item: T): List<T> = current.filterNot { it == item }

    /** Pone [item] en el primer lugar y deja el resto en su orden. Si no está, no cambia nada. */
    fun <T> makePrimary(current: List<T>, item: T): List<T> =
        if (item in current) listOf(item) + current.filterNot { it == item } else current

    /** Cuántas fotos se pueden agregar todavía. */
    fun remaining(current: List<*>): Int = (MAX - current.size).coerceAtLeast(0)
}
