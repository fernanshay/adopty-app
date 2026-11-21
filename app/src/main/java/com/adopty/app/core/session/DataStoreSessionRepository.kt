package com.adopty.app.core.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.adopty.app.domain.model.Role
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.time.Clock
import javax.inject.Inject

/** [SessionRepository] sobre DataStore. El reloj se inyecta para probar el vencimiento. */
class DataStoreSessionRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
) : SessionRepository {

    override suspend fun current(): Session? {
        val prefs = read()
        val token = prefs[TOKEN] ?: return null
        val expiresAt = prefs[EXPIRES_AT] ?: return null
        if (expiresAt <= clock.millis()) {
            clear()
            return null
        }
        val role = Role.entries.firstOrNull { it.name == prefs[ROLE] } ?: Role.USER
        return Session(token, role, expiresAt)
    }

    override suspend fun save(session: Session, email: String) {
        dataStore.edit {
            it[TOKEN] = session.token
            it[ROLE] = session.role.name
            it[EXPIRES_AT] = session.expiresAtMillis
            it[EMAIL] = email
        }
    }

    override suspend fun saveLastEmail(email: String) {
        dataStore.edit { it[EMAIL] = email }
    }

    override suspend fun clear() {
        dataStore.edit {
            it.remove(TOKEN)
            it.remove(ROLE)
            it.remove(EXPIRES_AT)
        }
    }

    override suspend fun lastEmail(): String? = read()[EMAIL]

    /** Si el archivo está dañado se trata como "sin sesión" en vez de cerrar la app. */
    private suspend fun read(): Preferences =
        dataStore.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.first()

    private companion object {
        val TOKEN = stringPreferencesKey("token")
        val ROLE = stringPreferencesKey("role")
        val EXPIRES_AT = longPreferencesKey("expires_at")
        val EMAIL = stringPreferencesKey("last_email")
    }
}
