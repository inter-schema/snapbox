package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.FileNamingRule
import com.example.data.model.QualityPreset
import com.example.data.model.SubjectFolder
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.snapBoxDataStore: DataStore<Preferences> by preferencesDataStore(name = "snapbox_settings")

data class PkcePendingSession(
    val appKey: String,
    val codeVerifier: String,
    val state: String,
    val useRedirectUri: Boolean
)

class SettingsRepository(
    private val context: Context,
    private val dataStore: DataStore<Preferences> = context.applicationContext.snapBoxDataStore
) {

    private val fastBootPrefs = context.getSharedPreferences("snapbox_fast_boot", Context.MODE_PRIVATE)

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val DROPBOX_CONNECTED = booleanPreferencesKey("dropbox_connected")
        val DROPBOX_DISPLAY_NAME = stringPreferencesKey("dropbox_display_name")
        val DROPBOX_EMAIL = stringPreferencesKey("dropbox_email")
        val DROPBOX_ACCESS_TOKEN = stringPreferencesKey("dropbox_access_token")
        val DROPBOX_REFRESH_TOKEN = stringPreferencesKey("dropbox_refresh_token")
        val DROPBOX_APP_KEY = stringPreferencesKey("dropbox_app_key")
        val PKCE_CODE_VERIFIER = stringPreferencesKey("pkce_code_verifier")
        val PKCE_STATE = stringPreferencesKey("pkce_state")
        val PKCE_USE_REDIRECT = booleanPreferencesKey("pkce_use_redirect")
        val BASE_FOLDER = stringPreferencesKey("base_folder")
        val SELECTED_SUBJECT = stringPreferencesKey("selected_subject")
        val AUTO_SUBJECT_SUBFOLDER = booleanPreferencesKey("auto_subject_subfolder")
        val QUALITY_PRESET = stringPreferencesKey("quality_preset")
        val FILE_NAMING_RULE = stringPreferencesKey("file_naming_rule")
        val WIFI_ONLY_UPLOAD = booleanPreferencesKey("wifi_only_upload")
        val DELETE_LOCAL_AFTER_UPLOAD = booleanPreferencesKey("delete_local_after_upload")
        val SHOW_GRID_LINES = booleanPreferencesKey("show_grid_lines")
    }

    /**
     * Synchronous check used at app startup so that once initial setup is done,
     * opening the app launches the Camera screen on the very first frame (0ms delay).
     */
    fun hasCompletedOnboardingSync(): Boolean {
        return fastBootPrefs.getBoolean("has_completed_onboarding", false)
    }

    val settingsFlow: Flow<UserSettings> = dataStore.data.map { prefs ->
        val completed = prefs[Keys.HAS_COMPLETED_ONBOARDING]
            ?: fastBootPrefs.getBoolean("has_completed_onboarding", false)
        // Keep fast-boot mirror in sync
        if (completed != fastBootPrefs.getBoolean("has_completed_onboarding", false)) {
            fastBootPrefs.edit().putBoolean("has_completed_onboarding", completed).apply()
        }
        UserSettings(
            hasCompletedOnboarding = completed,
            dropboxConnected = prefs[Keys.DROPBOX_CONNECTED] ?: false,
            dropboxDisplayName = prefs[Keys.DROPBOX_DISPLAY_NAME] ?: "",
            dropboxEmail = prefs[Keys.DROPBOX_EMAIL] ?: "",
            dropboxAccessToken = prefs[Keys.DROPBOX_ACCESS_TOKEN] ?: "",
            dropboxAppKey = prefs[Keys.DROPBOX_APP_KEY] ?: "",
            baseFolder = prefs[Keys.BASE_FOLDER] ?: "/SnapBox",
            selectedSubject = prefs[Keys.SELECTED_SUBJECT]?.let { name ->
                runCatching { SubjectFolder.valueOf(name) }.getOrNull()
            } ?: SubjectFolder.MATH,
            autoSubjectSubfolder = prefs[Keys.AUTO_SUBJECT_SUBFOLDER] ?: true,
            qualityPreset = prefs[Keys.QUALITY_PRESET]?.let { name ->
                runCatching { QualityPreset.valueOf(name) }.getOrNull()
            } ?: QualityPreset.SHARP,
            fileNamingRule = prefs[Keys.FILE_NAMING_RULE]?.let { name ->
                runCatching { FileNamingRule.valueOf(name) }.getOrNull()
            } ?: FileNamingRule.DATE_SUBJECT_SEQ,
            wifiOnlyUpload = prefs[Keys.WIFI_ONLY_UPLOAD] ?: false,
            deleteLocalAfterUpload = prefs[Keys.DELETE_LOCAL_AFTER_UPLOAD] ?: false,
            showGridLines = prefs[Keys.SHOW_GRID_LINES] ?: true
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        fastBootPrefs.edit().putBoolean("has_completed_onboarding", completed).apply()
        dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun savePkcePending(
        appKey: String,
        codeVerifier: String,
        state: String,
        useRedirectUri: Boolean = true
    ) {
        dataStore.edit {
            it[Keys.DROPBOX_APP_KEY] = appKey.trim()
            it[Keys.PKCE_CODE_VERIFIER] = codeVerifier
            it[Keys.PKCE_STATE] = state
            it[Keys.PKCE_USE_REDIRECT] = useRedirectUri
        }
    }

    suspend fun getPkcePending(): PkcePendingSession {
        val prefs = dataStore.data.first()
        return PkcePendingSession(
            appKey = prefs[Keys.DROPBOX_APP_KEY] ?: "",
            codeVerifier = prefs[Keys.PKCE_CODE_VERIFIER] ?: "",
            state = prefs[Keys.PKCE_STATE] ?: "",
            useRedirectUri = prefs[Keys.PKCE_USE_REDIRECT] ?: true
        )
    }

    suspend fun getRefreshTokenInfo(): Pair<String, String> {
        val prefs = dataStore.data.first()
        return (prefs[Keys.DROPBOX_APP_KEY] ?: "") to (prefs[Keys.DROPBOX_REFRESH_TOKEN] ?: "")
    }

    suspend fun saveDropboxConnection(
        accessToken: String,
        displayName: String,
        email: String,
        appKey: String = "",
        refreshToken: String = ""
    ) {
        fastBootPrefs.edit().putBoolean("has_completed_onboarding", true).apply()
        dataStore.edit {
            it[Keys.HAS_COMPLETED_ONBOARDING] = true
            it[Keys.DROPBOX_CONNECTED] = true
            it[Keys.DROPBOX_ACCESS_TOKEN] = accessToken.trim()
            it[Keys.DROPBOX_DISPLAY_NAME] = displayName
            it[Keys.DROPBOX_EMAIL] = email
            if (appKey.isNotBlank()) {
                it[Keys.DROPBOX_APP_KEY] = appKey.trim()
            }
            if (refreshToken.isNotBlank()) {
                it[Keys.DROPBOX_REFRESH_TOKEN] = refreshToken.trim()
            }
            it.remove(Keys.PKCE_CODE_VERIFIER)
            it.remove(Keys.PKCE_STATE)
        }
    }

    suspend fun updateAccessToken(newAccessToken: String) {
        dataStore.edit {
            it[Keys.DROPBOX_ACCESS_TOKEN] = newAccessToken.trim()
        }
    }

    suspend fun disconnectDropbox() {
        dataStore.edit {
            it[Keys.DROPBOX_CONNECTED] = false
            it.remove(Keys.DROPBOX_ACCESS_TOKEN)
            it.remove(Keys.DROPBOX_REFRESH_TOKEN)
            it.remove(Keys.DROPBOX_DISPLAY_NAME)
            it.remove(Keys.DROPBOX_EMAIL)
            it.remove(Keys.PKCE_CODE_VERIFIER)
            it.remove(Keys.PKCE_STATE)
        }
    }

    suspend fun setSelectedSubject(subject: SubjectFolder) {
        dataStore.edit { it[Keys.SELECTED_SUBJECT] = subject.name }
    }

    suspend fun setBaseFolder(folder: String) {
        val normalized = if (folder.startsWith("/")) folder.trimEnd('/') else "/${folder.trimEnd('/')}"
        dataStore.edit {
            it[Keys.BASE_FOLDER] = if (normalized.isBlank() || normalized == "/") "/SnapBox" else normalized
        }
    }

    suspend fun setAutoSubjectSubfolder(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_SUBJECT_SUBFOLDER] = enabled }
    }

    suspend fun setQualityPreset(preset: QualityPreset) {
        dataStore.edit { it[Keys.QUALITY_PRESET] = preset.name }
    }

    suspend fun setFileNamingRule(rule: FileNamingRule) {
        dataStore.edit { it[Keys.FILE_NAMING_RULE] = rule.name }
    }

    suspend fun setWifiOnlyUpload(enabled: Boolean) {
        dataStore.edit { it[Keys.WIFI_ONLY_UPLOAD] = enabled }
    }

    suspend fun setDeleteLocalAfterUpload(enabled: Boolean) {
        dataStore.edit { it[Keys.DELETE_LOCAL_AFTER_UPLOAD] = enabled }
    }

    suspend fun setShowGridLines(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_GRID_LINES] = enabled }
    }
}
