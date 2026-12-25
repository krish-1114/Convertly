package com.convertly.app.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("settings")

enum class ThemeMode { System, Light, Dark }
data class Settings(val theme: ThemeMode = ThemeMode.System, val saveHistory: Boolean = true)

class SettingsRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme")
    private val historyKey = booleanPreferencesKey("save_history")

    val settings = context.store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            Settings(ThemeMode.entries.firstOrNull { it.name == p[themeKey] } ?: ThemeMode.System, p[historyKey] ?: true)
        }

    suspend fun setTheme(mode: ThemeMode) { context.store.edit { it[themeKey] = mode.name } }
    suspend fun setSaveHistory(on: Boolean) { context.store.edit { it[historyKey] = on } }
}
