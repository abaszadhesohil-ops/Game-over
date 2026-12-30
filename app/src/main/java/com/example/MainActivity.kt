package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.GameGLSurfaceView
import com.example.game.GameMode
import com.example.game.GameStateMachine
import com.example.ui.ComputerTerminalOverlay
import com.example.ui.DiaryOverlay
import com.example.ui.EndingCutsceneOverlay
import com.example.ui.EndingsGalleryOverlay
import com.example.ui.GameHud
import com.example.ui.GameOverOverlay
import com.example.ui.LoadingScreen
import com.example.ui.MainMenuScreen
import com.example.ui.ModelViewerOverlay
import com.example.ui.NightIntroOverlay
import com.example.ui.NightResultsOverlay
import com.example.ui.PauseOverlay
import com.example.ui.ScareOverlay
import com.example.ui.SettingsOverlay
import com.example.ui.theme.SeventhShiftTheme

class MainActivity : ComponentActivity() {
    private lateinit var game: GameStateMachine
    private var glView: GameGLSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        game = GameStateMachine(applicationContext)

        setContent {
            SeventhShiftTheme {
                val snap by game.snapshot.collectAsStateWithLifecycle()

                BackHandler(enabled = snap.mode != GameMode.MENU && snap.mode != GameMode.LOADING) {
                    when {
                        snap.settingsOpen -> game.closeSettings()
                        snap.endingsGalleryOpen -> game.closeEndingsGallery()
                        snap.computerOpen -> game.closeComputer()
                        snap.diaryOpen -> game.toggleDiary()
                        snap.mode == GameMode.MODEL_VIEWER -> game.closeModelViewer()
                        snap.mode == GameMode.PLAYING -> game.pauseGame()
                        snap.mode == GameMode.PAUSE -> game.resumeGame()
                        snap.mode == GameMode.ENDING -> game.skipEndingCutscene()
                        else -> game.returnToMainMenu()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Always-live procedural 3D OpenGL ES 3.0 scene
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            GameGLSurfaceView(ctx, game).also { glView = it }
                        }
                    )

                    // Compose RTL Persian UI Layer
                    when (snap.mode) {
                        GameMode.LOADING -> LoadingScreen(snap, onSkip = { game.skipLoading() })
                        GameMode.MENU -> MainMenuScreen(
                            snapshot = snap,
                            onContinue = { game.continueGame() },
                            onNewGame = { game.startNewGame() },
                            onOpenEndings = { game.openEndingsGallery() },
                            onOpenSettings = { game.openSettings() },
                            onOpenModelViewer = { game.openModelViewer() },
                            onAcceptWarning = { game.acceptHorrorWarning() },
                            onResetCorrupted = { game.dismissCorruptedSaveAndStartFresh() }
                        )
                        GameMode.NIGHT_INTRO -> NightIntroOverlay(snap, onStartNight = { game.startPlayingFromIntro() })
                        GameMode.PLAYING -> {
                            GameHud(snap, game)
                            if (snap.computerOpen) ComputerTerminalOverlay(snap, game)
                            if (snap.diaryOpen) DiaryOverlay(snap, game)
                        }
                        GameMode.PAUSE -> PauseOverlay(game)
                        GameMode.SCARE -> ScareOverlay(snap)
                        GameMode.RESULTS -> NightResultsOverlay(snap, game)
                        GameMode.GAME_OVER -> GameOverOverlay(snap, game)
                        GameMode.ENDING -> EndingCutsceneOverlay(snap, game)
                        GameMode.MODEL_VIEWER -> ModelViewerOverlay(snap, game)
                    }

                    if (snap.settingsOpen) SettingsOverlay(snap, game)
                    if (snap.endingsGalleryOpen) EndingsGalleryOverlay(snap, game)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        game.onAppBackgrounded()
        glView?.onPause()
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
        game.onAppForegrounded()
    }

    override fun onDestroy() {
        glView?.releaseGpu()
        game.release()
        super.onDestroy()
    }
}
