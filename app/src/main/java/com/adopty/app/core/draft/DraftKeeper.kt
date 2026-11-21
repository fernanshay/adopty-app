package com.adopty.app.core.draft

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Decide cuándo se guarda, se borra y se ofrece el borrador de un formulario, y ordena las escrituras: cada cambio
 * del usuario lanza una escritura y el candado las deja en el orden en que se pidieron (el `Mutex` es justo).
 * [empty] es el formulario sin tocar; un formulario igual a [empty] no es un borrador.
 */
class DraftKeeper<T : Any>(
    private val store: DraftStore<T>,
    private val empty: T,
) {
    private val mutex = Mutex()
    private var finished = false

    /** El borrador guardado, o `null` si no hay o está vacío (no vale la pena ofrecerlo). */
    suspend fun load(): T? = store.load()?.takeIf { it != empty }

    /** Guarda [draft]; si está vacío, borra el borrador. No hace nada después de [finish]. */
    suspend fun save(draft: T) = mutex.withLock {
        if (finished) return@withLock
        if (draft == empty) store.clear() else store.save(draft)
    }

    /** El usuario descartó el borrador: se borra, pero lo que escriba después se vuelve a guardar. */
    suspend fun discard() = mutex.withLock { store.clear() }

    /** El formulario terminó (se publicó): se borra y ya no se guarda nada más. */
    suspend fun finish() = mutex.withLock {
        finished = true
        store.clear()
    }
}
