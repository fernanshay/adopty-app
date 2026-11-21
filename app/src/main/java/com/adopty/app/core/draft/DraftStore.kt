package com.adopty.app.core.draft

/**
 * Borrador de un formulario (PUB_CA10 y REP_CA09). Guarda solo textos y elecciones, **no las fotos**: las `Uri` del
 * Photo Picker son permisos temporales y no sobreviven a cerrar sesión, así que las fotos se eligen de nuevo.
 */
interface DraftStore<T> {
    suspend fun load(): T?
    suspend fun save(draft: T)
    suspend fun clear()
}
