package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import com.example.ui.FilmGrainAndVignetteOverlay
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
                    game.uiClick()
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

                    // Atmospheric vignette + subtle film grain (adapts to quality & sanity)
                    FilmGrainAndVignetteOverlay(
                        quality = snap.settings.graphicsQuality,
                        sanity = snap.sanity,
                        reduceFlashing = snap.settings.reduceFlashing
                    )

                    // Smooth AnimatedContent transitions between screens
                    AnimatedContent(
                        targetState = snap.mode,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(260)) +
                                scaleIn(initialScale = 0.97f, animationSpec = tween(260))) togetherWith
                                fadeOut(animationSpec = tween(190))
                        },
                        label = "game_mode_transition"
                    ) { mode ->
                        when (mode) {
                            GameMode.LOADING -> LoadingScreen(
                                snapshot = snap,
                                onSkip = { game.uiClick(); game.skipLoading() }
                            )
                            GameMode.MENU -> MainMenuScreen(
                                snapshot = snap,
                                onContinue = { game.uiClick(heavy = true); game.continueGame() },
                                onNewGame = { game.uiClick(heavy = true); game.startNewGame() },
                                onOpenEndings = { game.uiClick(); game.openEndingsGallery() },
                                onOpenSettings = { game.uiClick(); game.openSettings() },
                                onOpenModelViewer = { game.uiClick(); game.openModelViewer() },
                                onAcceptWarning = { game.uiClick(heavy = true); game.acceptHorrorWarning() },
                                onResetCorrupted = { game.uiClick(heavy = true); game.dismissCorruptedSaveAndStartFresh() }
                            )
                            GameMode.NIGHT_INTRO -> NightIntroOverlay(
                                snapshot = snap,
                                onStartNight = { game.uiClick(heavy = true); game.startPlayingFromIntro() }
                            )
                            GameMode.PLAYING -> Box(modifier = Modifier.fillMaxSize()) {
                                GameHud(snap, game)
                                AnimatedVisibility(
                                    visible = snap.computerOpen,
                                    enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 10 },
                                    exit = fadeOut(tween(180))
                                ) {
                                    ComputerTerminalOverlay(snap, game)
                                }
                                AnimatedVisibility(
                                    visible = snap.diaryOpen,
                                    enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 10 },
                                    exit = fadeOut(tween(180))
                                ) {
                                    DiaryOverlay(snap, game)
                                }
                            }
                            GameMode.PAUSE -> PauseOverlay(game)
                            GameMode.SCARE -> ScareOverlay(snap)
                            GameMode.RESULTS -> NightResultsOverlay(snap, game)
                            GameMode.GAME_OVER -> GameOverOverlay(snap, game)
                            GameMode.ENDING -> EndingCutsceneOverlay(snap, game)
                            GameMode.MODEL_VIEWER -> ModelViewerOverlay(snap, game)
                        }
                    }

                    AnimatedVisibility(
                        visible = snap.settingsOpen,
                        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.95f, animationSpec = tween(220)),
                        exit = fadeOut(tween(160))
                    ) {
                        SettingsOverlay(snap, game)
                    }

                    AnimatedVisibility(
                        visible = snap.endingsGalleryOpen,
                        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.95f, animationSpec = tween(220)),
                        exit = fadeOut(tween(160))
                    ) {
                        EndingsGalleryOverlay(snap, game)
                    }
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
