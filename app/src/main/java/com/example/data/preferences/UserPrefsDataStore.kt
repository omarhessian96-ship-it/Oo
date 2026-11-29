package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "monaasba_prefs")

class UserPrefsDataStore(context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ROLE = stringPreferencesKey("role")
        val GEOFENCE_ACTIVE = booleanPreferencesKey("geofence_active")
    }

    val languageFlow: Flow<AppLanguage> = appContext.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val roleFlow: Flow<AppRole> = appContext.dataStore.data.map { prefs ->
        AppRole.fromCode(prefs[Keys.ROLE])
    }

    val geofenceActiveFlow: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.GEOFENCE_ACTIVE] ?: false
    }

    suspend fun setLanguage(language: AppLanguage) {
        appContext.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setRole(role: AppRole) {
        appContext.dataStore.edit { it[Keys.ROLE] = role.code }
    }

    suspend fun setGeofenceActive(active: Boolean) {
        appContext.dataStore.edit { it[Keys.GEOFENCE_ACTIVE] = active }
    }
}
