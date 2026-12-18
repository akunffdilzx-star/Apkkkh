package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.LocalMicController
import com.example.audio.LocalMicState
import com.example.audio.LocalOnRequestMicToggle
import com.example.audio.SoundEffect
import com.example.data.GameId
import com.example.games.chess.ChessGameScreen
import com.example.games.drawguess.DrawGuessGameScreen
import com.example.games.poker.PokerGameScreen
import com.example.games.uno.UnoGameScreen
import com.example.games.unoflip.UnoFlipGameScreen
import com.example.games.unonomercy.UnoNoMercyGameScreen
import com.example.games.wordguess.WordGuessGameScreen
import com.example.online.OnlineMabarScreen
import com.example.online.OnlineMabarViewModel
import com.example.ui.screens.FluxPartyViewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FluxPartyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: FluxPartyViewModel = viewModel()
            val onlineVm: OnlineMabarViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val lobbyConfig by vm.lobbyConfig.collectAsStateWithLifecycle()
            val micState by vm.micState.collectAsStateWithLifecycle()

            val micPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                vm.mic.onPermissionResult(granted)
            }

            val toggleMicAction: () -> Unit = {
                vm.audio.play(SoundEffect.UI_CLICK)
                if (micState.isMicOn) {
                    vm.mic.disableMic()
                } else {
                    vm.mic.refreshPermission()
                    if (vm.mic.state.value.hasPermission) {
                        vm.mic.enableMic()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            vm.audio.onForeground()
                            vm.mic.refreshPermission()
                        }
                        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                            vm.audio.onBackground()
                            vm.mic.onBackground()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            CompositionLocalProvider(
                LocalMicState provides micState,
                LocalOnRequestMicToggle provides toggleMicAction,
                LocalMicController provides vm.mic
            ) {
                FluxPartyTheme(lightweightGlass = settings.lightweightGlass) {
                    val navController = rememberNavController()

                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                settings = settings,
                                onSelectGame = { gameId ->
                                    vm.prepareLobby(gameId)
                                    navController.navigate("lobby/${gameId.routeKey}")
                                },
                                onOpenRules = { gameId ->
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    navController.navigate("rules/${gameId.routeKey}")
                                },
                                onOpenOnlineMabar = {
                                    vm.audio.play(SoundEffect.MENU_TRANSITION)
                                    navController.navigate("online/${GameId.CHESS.routeKey}")
                                },
                                onSelectProfile = { profileId ->
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    vm.selectProfile(profileId)
                                },
                                onAddProfile = { name, avatar, photoUri ->
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    vm.addProfile(name, avatar, photoUri)
                                },
                                onPickActivePhoto = { uri ->
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    vm.setProfilePhoto(uri)
                                },
                                onClearActivePhoto = {
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    vm.clearProfilePhoto()
                                },
                                onOpenSettings = {
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    navController.navigate("settings")
                                },
                                onToggleMute = { vm.toggleMute() }
                            )
                        }

                        composable(
                            route = "lobby/{gameKey}",
                            arguments = listOf(navArgument("gameKey") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val key = backStackEntry.arguments?.getString("gameKey")
                            val gameId = GameId.entries.firstOrNull { it.routeKey == key } ?: GameId.CHESS
                            LobbyScreen(
                                config = lobbyConfig.copy(gameId = gameId),
                                savedProfiles = settings.profiles,
                                isMuted = settings.isMuted,
                                onUpdateConfig = { transform -> vm.updateLobby(transform) },
                                onOpenOnlineMabar = {
                                    vm.audio.play(SoundEffect.MENU_TRANSITION)
                                    navController.navigate("online/${gameId.routeKey}")
                                },
                                onBack = { navController.popBackStack() },
                                onToggleMute = { vm.toggleMute() },
                                onOpenRules = {
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    navController.navigate("rules/${gameId.routeKey}")
                                },
                                onStartGame = {
                                    vm.audio.play(SoundEffect.GAME_START)
                                    navController.navigate("play/${gameId.routeKey}")
                                }
                            )
                        }

                        composable(
                            route = "online/{gameKey}",
                            arguments = listOf(navArgument("gameKey") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val key = backStackEntry.arguments?.getString("gameKey")
                            val initialGame = GameId.entries.firstOrNull { it.routeKey == key } ?: GameId.CHESS
                            OnlineMabarScreen(
                                onlineVm = onlineVm,
                                settings = settings,
                                initialGameId = initialGame,
                                audioEngine = vm.audio,
                                onToggleMute = { vm.toggleMute() },
                                onOpenRules = { gid ->
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    navController.navigate("rules/${gid.routeKey}")
                                },
                                onBack = {
                                    onlineVm.detachRoomViewOnly()
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(
                            route = "rules/{gameKey}",
                            arguments = listOf(navArgument("gameKey") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val key = backStackEntry.arguments?.getString("gameKey")
                            val gameId = GameId.entries.firstOrNull { it.routeKey == key } ?: GameId.CHESS
                            RulesScreen(
                                gameId = gameId,
                                isMuted = settings.isMuted,
                                onBack = { navController.popBackStack() },
                                onToggleMute = { vm.toggleMute() }
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                settings = settings,
                                onUpdateProfile = { name, avatar ->
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    vm.updateProfile(name, avatar)
                                },
                                onPickProfilePhoto = { uri ->
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    vm.setProfilePhoto(uri)
                                },
                                onClearProfilePhoto = {
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    vm.clearProfilePhoto()
                                },
                                onAddProfile = { name, avatar, photoUri ->
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    vm.addProfile(name, avatar, photoUri)
                                },
                                onSelectProfile = { profileId ->
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    vm.selectProfile(profileId)
                                },
                                onDeleteProfile = { profileId ->
                                    vm.audio.play(SoundEffect.UI_CLICK)
                                    vm.deleteProfile(profileId)
                                },
                                onToggleMute = { vm.toggleMute() },
                                onMusicVolumeChange = { vm.setMusicVolume(it) },
                                onSfxVolumeChange = { vm.setSfxVolume(it) },
                                onLightweightGlassChange = { vm.setLightweightGlass(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "play/{gameKey}",
                            arguments = listOf(navArgument("gameKey") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val key = backStackEntry.arguments?.getString("gameKey")
                            val gameId = GameId.entries.firstOrNull { it.routeKey == key } ?: GameId.CHESS
                            val mainPlayer = lobbyConfig.playerNames.firstOrNull()?.ifBlank { settings.playerName } ?: settings.playerName

                            val botConfigs = buildList {
                                add(mainPlayer to false)
                                val count = when (gameId) {
                                    GameId.CHESS -> 1
                                    GameId.POKER -> lobbyConfig.botCount.coerceIn(2, 3)
                                    else -> lobbyConfig.botCount.coerceIn(1, 7)
                                }
                                for (i in 1..count) {
                                    add("Bot $i" to true)
                                }
                            }
                            val humanConfigs = lobbyConfig.playerNames.map { it to false }
                            val activeConfigs = if (lobbyConfig.vsBot) botConfigs else humanConfigs

                            when (gameId) {
                                GameId.CHESS -> ChessGameScreen(
                                    whiteName = mainPlayer,
                                    blackName = if (lobbyConfig.vsBot) "Bot Taktis" else (lobbyConfig.playerNames.getOrNull(1) ?: "Pemain 2"),
                                    vsBot = lobbyConfig.vsBot,
                                    isMuted = settings.isMuted,
                                    audioEngine = vm.audio,
                                    onToggleMute = { vm.toggleMute() },
                                    onOpenHelp = { navController.navigate("rules/${gameId.routeKey}") },
                                    onExitGame = { navController.popBackStack() }
                                )

                                GameId.WORD_GUESS -> WordGuessGameScreen(
                                    playerNames = lobbyConfig.playerNames,
                                    difficulty = lobbyConfig.wordDifficulty,
                                    category = lobbyConfig.wordCategory,
                                    isMuted = settings.isMuted,
                                    audioEngine = vm.audio,
                                    onToggleMute = { vm.toggleMute() },
                                    onOpenHelp = { navController.navigate("rules/${gameId.routeKey}") },
                                    onExitGame = { navController.popBackStack() }
                                )

                                GameId.UNO -> UnoGameScreen(
                                    playerConfigs = activeConfigs,
                                    rules = lobbyConfig.unoRules,
                                    isMuted = settings.isMuted,
                                    audioEngine = vm.audio,
                                    onToggleMute = { vm.toggleMute() },
                                    onOpenHelp = { navController.navigate("rules/${gameId.routeKey}") },
                                    onExitGame = { navController.popBackStack() }
                                )

                                GameId.UNO_FLIP -> UnoFlipGameScreen(
                                    playerConfigs = activeConfigs,
                                    isMuted = settings.isMuted,
                                    audioEngine = vm.audio,
                                    onToggleMute = { vm.toggleMute() },
                                    onOpenHelp = { navController.navigate("rules/${gameId.routeKey}") },
                                    onExitGame = { navController.popBackStack() }
                                )

                                GameId.UNO_NO_MERCY -> UnoNoMercyGameScreen(
                                    playerConfigs = activeConfigs,
                                    config = lobbyConfig.noMercyConfig,
                                    isMuted = settings.isMuted,
                                    audioEngine = vm.audio,
                                    onToggleMute = { vm.toggleMute() },
                                    onOpenHelp = { navController.navigate("rules/${gameId.routeKey}") },
                                    onExitGame = { navController.popBackStack() }
                                )

                                GameId.DRAW_GUESS -> DrawGuessGameScreen(
                                    playerNames = lobbyConfig.playerNames,
                                    mode = lobbyConfig.drawMode,
                                    isMuted = settings.isMuted,
                                    audioEngine = vm.audio,
                                    onToggleMute = { vm.toggleMute() },
                                    onOpenHelp = { navController.navigate("rules/${gameId.routeKey}") },
                                    onExitGame = { navController.popBackStack() }
                                )

                                GameId.POKER -> PokerGameScreen(
                                    playerConfigs = activeConfigs,
                                    isMuted = settings.isMuted,
                                    audioEngine = vm.audio,
                                    onToggleMute = { vm.toggleMute() },
                                    onOpenHelp = { navController.navigate("rules/${gameId.routeKey}") },
                                    onExitGame = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
