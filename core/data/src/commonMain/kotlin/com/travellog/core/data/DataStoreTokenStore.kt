package com.travellog.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.travellog.core.network.AuthTokens
import com.travellog.core.network.TokenStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal const val PREFS_FILE_NAME = "travel_log_prefs.preferences_pb"

internal class DataStoreTokenStore(private val dataStore: DataStore<Preferences>) : TokenStore {

    val isSignedIn: Flow<Boolean> = dataStore.data.map { it[ACCESS] != null }

    override suspend fun get(): AuthTokens? {
        val prefs = dataStore.data.first()
        val access = prefs[ACCESS] ?: return null
        val refresh = prefs[REFRESH] ?: return null
        return AuthTokens(access, refresh)
    }

    override suspend fun save(tokens: AuthTokens) {
        dataStore.edit {
            it[ACCESS] = tokens.accessToken
            it[REFRESH] = tokens.refreshToken
        }
    }

    override suspend fun clear() {
        dataStore.edit {
            it.remove(ACCESS)
            it.remove(REFRESH)
        }
    }

    private companion object {
        val ACCESS = stringPreferencesKey("access_token")
        val REFRESH = stringPreferencesKey("refresh_token")
    }
}
