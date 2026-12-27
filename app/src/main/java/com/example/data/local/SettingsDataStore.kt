package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "madanyar_settings")

data class AppPreferences(
    val activeMineId: Long = 0L,
    val darkMode: Boolean = false,
    val persianDigits: Boolean = true,
    val appLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = true,
    val masterPinHash: String = "",
    val activeUserId: Long = 0L,
    val lastBackupAt: Long = 0L
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val ACTIVE_MINE_ID = longPreferencesKey("active_mine_id")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val PERSIAN_DIGITS = booleanPreferencesKey("persian_digits")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val MASTER_PIN_HASH = stringPreferencesKey("master_pin_hash")
        val ACTIVE_USER_ID = longPreferencesKey("active_user_id")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
    }

    val preferences: Flow<AppPreferences> = context.settingsDataStore.data.map { p ->
        AppPreferences(
            activeMineId = p[Keys.ACTIVE_MINE_ID] ?: 0L,
            darkMode = p[Keys.DARK_MODE] ?: false,
            persianDigits = p[Keys.PERSIAN_DIGITS] ?: true,
            appLockEnabled = p[Keys.APP_LOCK_ENABLED] ?: false,
            biometricEnabled = p[Keys.BIOMETRIC_ENABLED] ?: true,
            masterPinHash = p[Keys.MASTER_PIN_HASH] ?: "",
            activeUserId = p[Keys.ACTIVE_USER_ID] ?: 0L,
            lastBackupAt = p[Keys.LAST_BACKUP_AT] ?: 0L
        )
    }

    suspend fun setActiveMineId(id: Long) {
        context.settingsDataStore.edit { it[Keys.ACTIVE_MINE_ID] = id }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setPersianDigits(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PERSIAN_DIGITS] = enabled }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setMasterPinHash(hash: String) {
        context.settingsDataStore.edit { it[Keys.MASTER_PIN_HASH] = hash }
    }

    suspend fun setActiveUserId(id: Long) {
        context.settingsDataStore.edit { it[Keys.ACTIVE_USER_ID] = id }
    }

    suspend fun setLastBackupAt(timestamp: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_BACKUP_AT] = timestamp }
    }
}
