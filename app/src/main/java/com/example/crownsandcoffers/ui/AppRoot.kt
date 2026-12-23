package com.example.crownsandcoffers.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.model.GameConfig
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.settings.LocalAppSettings
import com.example.crownsandcoffers.settings.SettingsStore
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.game.GameScreen
import com.example.crownsandcoffers.ui.howtoplay.HowToPlayScreen
import com.example.crownsandcoffers.ui.menu.MainMenuScreen
import com.example.crownsandcoffers.ui.newgame.NewGameScreen
import com.example.crownsandcoffers.ui.settings.SettingsScreen
import com.example.crownsandcoffers.ui.splash.SplashScreen
import com.example.crownsandcoffers.ui.theme.CcColors

/** Every top-level screen. */
enum class Screen { Splash, MainMenu, NewGame, HowToPlay, Settings, Game }

/**
 * Simple screen switcher (no navigation library, so no extra dependency versions).
 * Also loads the saved settings and makes them available everywhere through [LocalAppSettings].
 */
@Composable
fun AppRoot() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    var settings by remember { mutableStateOf(store.load()) }

    var screen by rememberSaveable { mutableStateOf(Screen.Splash) }
    var gameConfig by remember { mutableStateOf<GameConfig?>(null) }
    // Game kept by Save & Quit. Lives while the app is open.
    var savedGame by remember { mutableStateOf<GameState?>(null) }
    var resumeGame by remember { mutableStateOf(false) }

    BackHandler(enabled = screen != Screen.Splash && screen != Screen.MainMenu) {
        screen = Screen.MainMenu
    }

    CompositionLocalProvider(LocalAppSettings provides settings) {
        when (screen) {
            Screen.Splash -> SplashScreen(onFinished = { screen = Screen.MainMenu })

            Screen.MainMenu -> MainMenuScreen(
                onNewGame = { screen = Screen.NewGame },
                onContinue = {
                    resumeGame = true
                    screen = Screen.Game
                },
                onHowToPlay = { screen = Screen.HowToPlay },
                onSettings = { screen = Screen.Settings },
                onCredits = { },
                continueSummary = savedGame?.let { "Round ${it.round} of ${it.roundLimit} · ${it.activePlayers.size} players" },
            )

            Screen.NewGame -> NewGameScreen(
                onBack = { screen = Screen.MainMenu },
                onStart = { config ->
                    gameConfig = config
                    savedGame = null // a new game replaces the saved one
                    resumeGame = false
                    screen = Screen.Game
                },
            )

            Screen.HowToPlay -> HowToPlayScreen(onBack = { screen = Screen.MainMenu })

            Screen.Settings -> SettingsScreen(
                settings = settings,
                onChange = {
                    settings = it
                    store.save(it)
                },
                onBack = { screen = Screen.MainMenu },
            )

            Screen.Game -> {
                val config = gameConfig
                if (config != null) {
                    GameScreen(
                        config = config,
                        initialState = if (resumeGame) savedGame else null,
                        onExit = {
                            // Leaving from the Game Over screen: nothing left to continue
                            savedGame = null
                            screen = Screen.MainMenu
                        },
                        onSaveAndQuit = { state ->
                            savedGame = state
                            screen = Screen.MainMenu
                        },
                        onSettingsChange = {
                            settings = it
                            store.save(it)
                        },
                    )
                } else {
                    NothingToContinue { screen = Screen.MainMenu }
                }
            }
        }
    }
}

@Composable
private fun NothingToContinue(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(CcColors.Canvas).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("No game in progress", style = MaterialTheme.typography.headlineMedium, color = CcColors.Gold)
        CcSecondaryButton(text = "Back to menu", onClick = onBack)
    }
}
