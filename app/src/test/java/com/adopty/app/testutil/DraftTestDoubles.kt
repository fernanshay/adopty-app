package com.adopty.app.testutil

import com.adopty.app.core.draft.DraftStore

/** Almacén de borradores en memoria que cuenta las escrituras. */
class FakeDraftStore<T>(var stored: T? = null) : DraftStore<T> {
    var saves = 0
    var clears = 0

    override suspend fun load(): T? = stored

    override suspend fun save(draft: T) {
        saves++
        stored = draft
    }

    override suspend fun clear() {
        clears++
        stored = null
    }
}
