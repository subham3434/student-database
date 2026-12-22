package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.campusDataStore by preferencesDataStore(name = "campus_sms_prefs")

data class LocalPreferences(
    val sidebarCollapsed: Boolean = false,
    val darkMode: Boolean = false,
    val reducedMotion: Boolean = false,
    val showDockMagnify: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val SIDEBAR_COLLAPSED = booleanPreferencesKey("sidebar_collapsed")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val SHOW_DOCK_MAGNIFY = booleanPreferencesKey("show_dock_magnify")
    }

    val preferences: Flow<LocalPreferences> = context.campusDataStore.data.map { prefs ->
        LocalPreferences(
            sidebarCollapsed = prefs[Keys.SIDEBAR_COLLAPSED] ?: false,
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            showDockMagnify = prefs[Keys.SHOW_DOCK_MAGNIFY] ?: false
        )
    }

    suspend fun setSidebarCollapsed(collapsed: Boolean) {
        context.campusDataStore.edit { it[Keys.SIDEBAR_COLLAPSED] = collapsed }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.campusDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.campusDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setShowDockMagnify(enabled: Boolean) {
        context.campusDataStore.edit { it[Keys.SHOW_DOCK_MAGNIFY] = enabled }
    }
}
