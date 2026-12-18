package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PlayerProfile(
    val id: String,
    val name: String,
    val avatarIndex: Int,
    val photoPath: String? = null
)

data class UserSettings(
    val playerName: String = "Pemain 1",
    val avatarIndex: Int = 0,
    val photoPath: String? = null,
    val isMuted: Boolean = false,
    val musicVolume: Float = 0.35f,
    val sfxVolume: Float = 0.80f,
    val lightweightGlass: Boolean = false,
    val profiles: List<PlayerProfile> = listOf(PlayerProfile("default_1", "Pemain 1", 0)),
    val activeProfileId: String = "default_1"
)

class PreferencesRepository(private val appContext: Context) {
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("flux_party_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private fun loadSettings(): UserSettings {
        val fallbackName = prefs.getString(KEY_PLAYER_NAME, "Pemain 1")?.takeIf { it.isNotBlank() } ?: "Pemain 1"
        val fallbackAvatar = prefs.getInt(KEY_AVATAR_INDEX, 0).coerceIn(0, 5)
        val loadedProfiles = parseProfiles(prefs.getString(KEY_PROFILES, null))
            .ifEmpty { listOf(PlayerProfile("default_1", fallbackName, fallbackAvatar)) }
        val savedActiveId = prefs.getString(KEY_ACTIVE_PROFILE_ID, null)
        val activeProfile = loadedProfiles.firstOrNull { it.id == savedActiveId } ?: loadedProfiles.first()

        return UserSettings(
            playerName = activeProfile.name,
            avatarIndex = activeProfile.avatarIndex,
            photoPath = activeProfile.photoPath?.takeIf { File(it).exists() },
            isMuted = prefs.getBoolean(KEY_MUTED, false),
            musicVolume = prefs.getFloat(KEY_MUSIC_VOL, 0.35f).coerceIn(0f, 1f),
            sfxVolume = prefs.getFloat(KEY_SFX_VOL, 0.80f).coerceIn(0f, 1f),
            lightweightGlass = prefs.getBoolean(KEY_LIGHT_GLASS, false),
            profiles = loadedProfiles,
            activeProfileId = activeProfile.id
        )
    }

    private fun parseProfiles(json: String?): List<PlayerProfile> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: "Pemain"
                    val avatar = obj.optInt("avatarIndex", 0).coerceIn(0, 5)
                    val photo = obj.optString("photoPath").takeIf { it.isNotBlank() && File(it).exists() }
                    add(PlayerProfile(id = id, name = name, avatarIndex = avatar, photoPath = photo))
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun saveProfiles(profiles: List<PlayerProfile>, activeId: String) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("avatarIndex", p.avatarIndex)
                put("photoPath", p.photoPath ?: "")
            })
        }
        val active = profiles.firstOrNull { it.id == activeId } ?: profiles.first()
        prefs.edit()
            .putString(KEY_PROFILES, arr.toString())
            .putString(KEY_ACTIVE_PROFILE_ID, active.id)
            .putString(KEY_PLAYER_NAME, active.name)
            .putInt(KEY_AVATAR_INDEX, active.avatarIndex)
            .apply()

        _settings.value = _settings.value.copy(
            profiles = profiles,
            activeProfileId = active.id,
            playerName = active.name,
            avatarIndex = active.avatarIndex,
            photoPath = active.photoPath?.takeIf { File(it).exists() }
        )
    }

    fun updatePlayerName(name: String) {
        val cleaned = name.trim().ifBlank { "Pemain 1" }.take(20)
        val current = _settings.value
        val updated = current.profiles.map {
            if (it.id == current.activeProfileId) it.copy(name = cleaned) else it
        }
        saveProfiles(updated, current.activeProfileId)
    }

    fun updateAvatarIndex(index: Int) {
        val clamped = index.coerceIn(0, 5)
        val current = _settings.value
        val updated = current.profiles.map {
            if (it.id == current.activeProfileId) it.copy(avatarIndex = clamped) else it
        }
        saveProfiles(updated, current.activeProfileId)
    }

    fun updateActiveProfilePhoto(photoUri: Uri): Boolean {
        val current = _settings.value
        val savedPath = saveResizedProfilePhoto(appContext, current.activeProfileId, photoUri) ?: return false
        val updated = current.profiles.map {
            if (it.id == current.activeProfileId) it.copy(photoPath = savedPath) else it
        }
        saveProfiles(updated, current.activeProfileId)
        return true
    }

    fun clearActiveProfilePhoto() {
        val current = _settings.value
        val active = current.profiles.firstOrNull { it.id == current.activeProfileId }
        active?.photoPath?.let { path ->
            runCatching { File(path).delete() }
        }
        val updated = current.profiles.map {
            if (it.id == current.activeProfileId) it.copy(photoPath = null) else it
        }
        saveProfiles(updated, current.activeProfileId)
    }

    fun addProfile(name: String, avatarIndex: Int, photoUri: Uri? = null) {
        val cleaned = name.trim().ifBlank { "Pemain Baru" }.take(20)
        val clamped = avatarIndex.coerceIn(0, 5)
        val newId = "prof_${UUID.randomUUID().toString().take(8)}"
        val savedPhoto = if (photoUri != null) saveResizedProfilePhoto(appContext, newId, photoUri) else null
        val newProfile = PlayerProfile(
            id = newId,
            name = cleaned,
            avatarIndex = clamped,
            photoPath = savedPhoto
        )
        val updated = _settings.value.profiles + newProfile
        saveProfiles(updated, newProfile.id)
    }

    fun selectProfile(profileId: String) {
        val profiles = _settings.value.profiles
        if (profiles.any { it.id == profileId }) {
            saveProfiles(profiles, profileId)
        }
    }

    fun deleteProfile(profileId: String) {
        val profiles = _settings.value.profiles
        if (profiles.size <= 1) return
        profiles.firstOrNull { it.id == profileId }?.photoPath?.let { path ->
            runCatching { File(path).delete() }
        }
        val remaining = profiles.filterNot { it.id == profileId }
        val nextActive = if (_settings.value.activeProfileId == profileId) {
            remaining.first().id
        } else {
            _settings.value.activeProfileId
        }
        saveProfiles(remaining, nextActive)
    }

    fun toggleMute() {
        setMuted(!_settings.value.isMuted)
    }

    fun setMuted(muted: Boolean) {
        prefs.edit().putBoolean(KEY_MUTED, muted).apply()
        _settings.value = _settings.value.copy(isMuted = muted)
    }

    fun setMusicVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_MUSIC_VOL, v).apply()
        _settings.value = _settings.value.copy(musicVolume = v)
    }

    fun setSfxVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_SFX_VOL, v).apply()
        _settings.value = _settings.value.copy(sfxVolume = v)
    }

    fun setLightweightGlass(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIGHT_GLASS, enabled).apply()
        _settings.value = _settings.value.copy(lightweightGlass = enabled)
    }

    companion object {
        private const val KEY_PLAYER_NAME = "player_name"
        private const val KEY_AVATAR_INDEX = "avatar_index"
        private const val KEY_PROFILES = "saved_profiles_json"
        private const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
        private const val KEY_MUTED = "is_muted"
        private const val KEY_MUSIC_VOL = "music_volume"
        private const val KEY_SFX_VOL = "sfx_volume"
        private const val KEY_LIGHT_GLASS = "lightweight_glass"

        /**
         * Copies and downscales a picked Photo Picker image into app-private storage (max 256x256 JPEG).
         * Requires zero storage permissions.
         */
        fun saveResizedProfilePhoto(context: Context, profileId: String, uri: Uri): String? {
            return try {
                val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null

                // Center-crop square then scale to 256x256
                val side = minOf(raw.width, raw.height)
                val xOff = (raw.width - side) / 2
                val yOff = (raw.height - side) / 2
                val squared = Bitmap.createBitmap(raw, xOff, yOff, side, side)
                val resized = Bitmap.createScaledBitmap(squared, 256, 256, true)

                val outFile = File(avatarsDir, "profile_${profileId}_${System.currentTimeMillis()}.jpg")
                // Remove old files for same profileId so storage stays clean
                avatarsDir.listFiles { f -> f.name.startsWith("profile_${profileId}_") }?.forEach {
                    runCatching { it.delete() }
                }
                FileOutputStream(outFile).use { fos ->
                    resized.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                }
                if (raw != squared) raw.recycle()
                if (squared != resized) squared.recycle()
                resized.recycle()
                outFile.absolutePath
            } catch (_: Throwable) {
                null
            }
        }
    }
}
