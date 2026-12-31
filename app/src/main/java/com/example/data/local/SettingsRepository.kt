package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "converter_settings")

data class AppSettings(
    val maxUploadMb: Int = 500,
    val aiDeepConversionEnabled: Boolean = true,
    val autoRepairBeforePackage: Boolean = true,
    val autoCleanupTempFiles: Boolean = true,
    val textureFilterPixelArt: Boolean = true,
    val defaultOutputFormat: String = "mcaddon"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val MAX_UPLOAD_MB = intPreferencesKey("max_upload_mb")
        val AI_DEEP_CONVERSION = booleanPreferencesKey("ai_deep_conversion")
        val AUTO_REPAIR = booleanPreferencesKey("auto_repair")
        val AUTO_CLEANUP = booleanPreferencesKey("auto_cleanup")
        val PIXEL_ART_FILTER = booleanPreferencesKey("pixel_art_filter")
        val DEFAULT_FORMAT = stringPreferencesKey("default_format")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            maxUploadMb = prefs[Keys.MAX_UPLOAD_MB] ?: 500,
            aiDeepConversionEnabled = prefs[Keys.AI_DEEP_CONVERSION] ?: true,
            autoRepairBeforePackage = prefs[Keys.AUTO_REPAIR] ?: true,
            autoCleanupTempFiles = prefs[Keys.AUTO_CLEANUP] ?: true,
            textureFilterPixelArt = prefs[Keys.PIXEL_ART_FILTER] ?: true,
            defaultOutputFormat = prefs[Keys.DEFAULT_FORMAT] ?: "mcaddon"
        )
    }

    suspend fun setMaxUploadMb(mb: Int) {
        context.settingsDataStore.edit { it[Keys.MAX_UPLOAD_MB] = mb.coerceIn(10, 1024) }
    }

    suspend fun setAiDeepConversion(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AI_DEEP_CONVERSION] = enabled }
    }

    suspend fun setAutoRepair(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_REPAIR] = enabled }
    }

    suspend fun setAutoCleanup(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_CLEANUP] = enabled }
    }

    suspend fun setPixelArtFilter(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PIXEL_ART_FILTER] = enabled }
    }

    suspend fun setDefaultOutputFormat(format: String) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_FORMAT] = format }
    }
}
