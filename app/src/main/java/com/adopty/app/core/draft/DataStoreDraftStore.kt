package com.adopty.app.core.draft

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException

/**
 * [DraftStore] sobre DataStore: el borrador se guarda como JSON bajo [key]. Varios formularios pueden compartir el mismo
 * DataStore si usan claves distintas. Un borrador dañado o ilegible se ignora en vez de cerrar la app.
 */
class DataStoreDraftStore<T>(
    private val dataStore: DataStore<Preferences>,
    key: String,
    private val serializer: KSerializer<T>,
    private val json: Json = Json { ignoreUnknownKeys = true }, // un borrador de una versión anterior sigue siendo legible
) : DraftStore<T> {

    private val preferenceKey = stringPreferencesKey(key)

    override suspend fun load(): T? {
        val prefs = dataStore.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.first()
        val raw = prefs[preferenceKey] ?: return null
        return try {
            json.decodeFromString(serializer, raw)
        } catch (e: SerializationException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    override suspend fun save(draft: T) {
        dataStore.edit { it[preferenceKey] = json.encodeToString(serializer, draft) }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(preferenceKey) }
    }
}
