package com.kukakang.siagarujuk.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kukakang.siagarujuk.data.remote.NetworkMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Preferensi pengguna: sesi login, mode hemat data, batas durasi klip, simulasi jaringan. */
data class UserPrefs(
    /** ID Pegawai yang sedang masuk; null = belum masuk. */
    val userId: String?,
    val dataSaver: Boolean,
    val clipLimitMinutes: Int,
    /** Izin notifikasi hanya diminta sekali, saat pertama masuk beranda. */
    val notificationAsked: Boolean,
    val networkMode: NetworkMode = NetworkMode.NORMAL,
)

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPrefsDataStore(private val context: Context) {

    val prefs: Flow<UserPrefs> = context.userPrefsDataStore.data.map { p ->
        UserPrefs(
            userId = p[KEY_USER_ID],
            dataSaver = p[KEY_DATA_SAVER] ?: false,
            clipLimitMinutes = (p[KEY_CLIP_LIMIT] ?: DEFAULT_CLIP_MINUTES)
                .coerceIn(MIN_CLIP_MINUTES, MAX_CLIP_MINUTES),
            notificationAsked = p[KEY_NOTIFICATION_ASKED] ?: false,
            networkMode = NetworkMode.entries.firstOrNull { it.name == p[KEY_NETWORK_MODE] } ?: NetworkMode.NORMAL,
        )
    }

    suspend fun setUserId(userId: String?) {
        context.userPrefsDataStore.edit { if (userId == null) it.remove(KEY_USER_ID) else it[KEY_USER_ID] = userId }
    }

    suspend fun setDataSaver(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[KEY_DATA_SAVER] = enabled }
    }

    suspend fun setClipLimitMinutes(minutes: Int) {
        context.userPrefsDataStore.edit {
            it[KEY_CLIP_LIMIT] = minutes.coerceIn(MIN_CLIP_MINUTES, MAX_CLIP_MINUTES)
        }
    }

    suspend fun setNetworkMode(mode: NetworkMode) {
        context.userPrefsDataStore.edit { it[KEY_NETWORK_MODE] = mode.name }
    }

    suspend fun setNotificationAsked() {
        context.userPrefsDataStore.edit { it[KEY_NOTIFICATION_ASKED] = true }
    }

    companion object {
        const val DEFAULT_CLIP_MINUTES = 2
        const val MIN_CLIP_MINUTES = 1
        const val MAX_CLIP_MINUTES = 3

        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_NETWORK_MODE = stringPreferencesKey("network_mode")
        private val KEY_DATA_SAVER = booleanPreferencesKey("data_saver")
        private val KEY_CLIP_LIMIT = intPreferencesKey("clip_limit_minutes")
        private val KEY_NOTIFICATION_ASKED = booleanPreferencesKey("notification_asked")
    }
}
