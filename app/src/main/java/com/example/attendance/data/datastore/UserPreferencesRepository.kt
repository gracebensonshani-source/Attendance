package com.example.attendance.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

data class UserSettings(
    val theme: String = "system",
    val language: String = "en",
    val isBiometricEnabled: Boolean = false,
    val userName: String = "User",
    val userRole: String = "student",
    val cachedHolidayInfo: String = "No cached holiday data",
    val regUsername: String = "admin",
    val regPassword: String = "123456",
    val isRegistered: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object PreferencesKeys {
        val THEME = stringPreferencesKey("app_theme")
        val LANGUAGE = stringPreferencesKey("app_language")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_ROLE = stringPreferencesKey("user_role")
        val CACHED_HOLIDAY_INFO = stringPreferencesKey("cached_holiday_info")
        val REG_USERNAME = stringPreferencesKey("reg_username")
        val REG_PASSWORD = stringPreferencesKey("reg_password")
        val IS_REGISTERED = booleanPreferencesKey("is_registered")
    }

    val userSettingsFlow: Flow<UserSettings> = context.dataStore.data.map { preferences ->
        UserSettings(
            theme = preferences[PreferencesKeys.THEME] ?: "system",
            language = preferences[PreferencesKeys.LANGUAGE] ?: "en",
            isBiometricEnabled = preferences[PreferencesKeys.BIOMETRIC_ENABLED] ?: false,
            userName = preferences[PreferencesKeys.USER_NAME] ?: "User",
            userRole = preferences[PreferencesKeys.USER_ROLE] ?: "student",
            cachedHolidayInfo = preferences[PreferencesKeys.CACHED_HOLIDAY_INFO] ?: "No cached API data available",
            regUsername = preferences[PreferencesKeys.REG_USERNAME] ?: "admin",
            regPassword = preferences[PreferencesKeys.REG_PASSWORD] ?: "123456",
            isRegistered = preferences[PreferencesKeys.IS_REGISTERED] ?: false
        )
    }

    suspend fun setTheme(theme: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.THEME] = theme
        }
    }

    suspend fun setLanguage(language: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LANGUAGE] = language
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setUserProfile(name: String, role: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_NAME] = name
            preferences[PreferencesKeys.USER_ROLE] = role
        }
    }

    suspend fun setCachedHolidayInfo(info: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CACHED_HOLIDAY_INFO] = info
        }
    }

    suspend fun registerAccount(username: String, password: String, name: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.REG_USERNAME] = username
            preferences[PreferencesKeys.REG_PASSWORD] = password
            preferences[PreferencesKeys.USER_NAME] = name
            preferences[PreferencesKeys.IS_REGISTERED] = true
        }
    }
}