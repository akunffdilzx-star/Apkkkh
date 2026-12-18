package com.example.ui.screens

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.example.audio.FluxAudioEngine
import com.example.audio.MicController
import com.example.audio.MicState
import com.example.audio.SoundEffect
import com.example.data.GameId
import com.example.data.PreferencesRepository
import com.example.data.UserSettings
import com.example.data.WordDifficulty
import com.example.games.drawguess.DrawGuessMode
import com.example.games.uno.UnoRulesConfig
import com.example.games.unonomercy.NoMercyConfig
import com.example.games.wordguess.WordChainCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveLobbyConfig(
    val gameId: GameId = GameId.CHESS,
    val vsBot: Boolean = true,
    val botCount: Int = 1,
    val playerNames: List<String> = listOf("Pemain 1", "Pemain 2"),
    // Word Guess
    val wordDifficulty: WordDifficulty = WordDifficulty.MEDIUM,
    val wordCategory: WordChainCategory = WordChainCategory.RANDOM,
    // UNO
    val unoRules: UnoRulesConfig = UnoRulesConfig(),
    // UNO No Mercy
    val noMercyConfig: NoMercyConfig = NoMercyConfig(),
    // Draw & Guess
    val drawMode: DrawGuessMode = DrawGuessMode.INDIVIDUAL
)

class FluxPartyViewModel(application: Application) : AndroidViewModel(application) {
    val prefs = PreferencesRepository(application)
    val audio = FluxAudioEngine()
    val mic = MicController(application.applicationContext)

    val settings: StateFlow<UserSettings> = prefs.settings
    val micState: StateFlow<MicState> = mic.state

    private val _lobbyConfig = MutableStateFlow(ActiveLobbyConfig())
    val lobbyConfig: StateFlow<ActiveLobbyConfig> = _lobbyConfig.asStateFlow()

    init {
        audio.updateSettings(prefs.settings.value)
    }

    fun toggleMute() {
        prefs.toggleMute()
        audio.updateSettings(prefs.settings.value)
    }

    fun setMusicVolume(v: Float) {
        prefs.setMusicVolume(v)
        audio.updateSettings(prefs.settings.value)
    }

    fun setSfxVolume(v: Float) {
        prefs.setSfxVolume(v)
        audio.updateSettings(prefs.settings.value)
    }

    fun setLightweightGlass(enabled: Boolean) {
        prefs.setLightweightGlass(enabled)
    }

    fun updateProfile(name: String, avatarIdx: Int) {
        prefs.updatePlayerName(name)
        prefs.updateAvatarIndex(avatarIdx)
    }

    fun setProfilePhoto(photoUri: Uri) {
        prefs.updateActiveProfilePhoto(photoUri)
    }

    fun clearProfilePhoto() {
        prefs.clearActiveProfilePhoto()
    }

    fun addProfile(name: String, avatarIdx: Int, photoUri: Uri? = null) {
        prefs.addProfile(name, avatarIdx, photoUri)
    }

    fun selectProfile(profileId: String) {
        prefs.selectProfile(profileId)
    }

    fun deleteProfile(profileId: String) {
        prefs.deleteProfile(profileId)
    }

    fun prepareLobby(gameId: GameId) {
        val mainName = settings.value.playerName
        val defaultPlayers = when (gameId) {
            GameId.CHESS -> listOf(mainName, "Pemain 2")
            GameId.WORD_GUESS, GameId.DRAW_GUESS, GameId.POKER -> listOf(mainName, "Pemain 2", "Pemain 3")
            GameId.UNO, GameId.UNO_FLIP, GameId.UNO_NO_MERCY -> listOf(mainName, "Pemain 2")
        }
        val defaultVsBot = when (gameId) {
            GameId.CHESS, GameId.UNO, GameId.UNO_FLIP, GameId.UNO_NO_MERCY, GameId.POKER -> true
            else -> false
        }
        val defaultBotCount = when (gameId) {
            GameId.CHESS -> 1
            GameId.POKER -> 3 // 4 players total (1 human + 3 bots)
            else -> 2
        }
        _lobbyConfig.value = _lobbyConfig.value.copy(
            gameId = gameId,
            vsBot = defaultVsBot,
            botCount = defaultBotCount,
            playerNames = defaultPlayers
        )
        audio.play(SoundEffect.MENU_TRANSITION)
    }

    fun updateLobby(transform: (ActiveLobbyConfig) -> ActiveLobbyConfig) {
        _lobbyConfig.value = transform(_lobbyConfig.value)
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
        mic.release()
    }
}
