package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
import com.example.ui.UpdateBackupOverlay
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
                val ioScope = rememberCoroutineScope()

                val exportBackupLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri == null) return@rememberLauncherForActivityResult
                    ioScope.launch {
                        try {
                            val json = game.exportBackupJson()
                            withContext(Dispatchers.IO) {
                                contentResolver.openOutputStream(uri)?.use { out ->
                                    out.write(json.toByteArray(Charsets.UTF_8))
                                    out.flush()
                                } ?: error("output stream unavailable")
                            }
                            game.reportBackupMessage(
                                message = "فایل پشتیبان با موفقیت ذخیره شد. قبل از نصب نسخه‌ی جدید از آن استفاده کنید.",
                                isError = false
                            )
                        } catch (_: Exception) {
                            game.reportBackupMessage(
                                message = "ذخیره‌ی فایل پشتیبان انجام نشد. مسیر دیگری را امتحان کنید.",
                                isError = true
                            )
                        }
                    }
                }

                val importBackupLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri == null) return@rememberLauncherForActivityResult
                    ioScope.launch {
                        try {
                            val raw = withContext(Dispatchers.IO) {
                                contentResolver.openInputStream(uri)?.use { input ->
                                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                                        val buf = CharArray(8192)
                                        val sb = StringBuilder()
                                        var total = 0
                                        while (true) {
                                            val n = reader.read(buf)
                                            if (n <= 0) break
                                            total += n
                                            if (total > 512_000) error("backup too large")
                                            sb.append(buf, 0, n)
                                        }
                                        sb.toString()
                                    }
                                } ?: error("input stream unavailable")
                            }
                            game.importBackupJson(raw)
                        } catch (_: Exception) {
                            game.reportBackupMessage(
                                message = "خواندن فایل پشتیبان ممکن نشد.",
                                isError = true
                            )
                        }
                    }
                }

                // Apply user-selected orientation (default portrait, toggleable to landscape from menu/settings)
                LaunchedEffect(snap.settings.landscapeMode) {
                    requestedOrientation = if (snap.settings.landscapeMode) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                }

                BackHandler(
                    enabled = snap.updatePanelOpen || snap.settingsOpen || snap.endingsGalleryOpen ||
                        (snap.mode != GameMode.MENU && snap.mode != GameMode.LOADING)
                ) {
                    game.uiClick()
                    when {
                        snap.updatePanelOpen -> game.closeUpdatePanel()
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
                                onOpenUpdatePanel = { game.uiClick(); game.openUpdatePanel() },
                                onToggleOrientation = {
                                    game.uiClick()
                                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    game.updateSettings(snap.settings.copy(landscapeMode = false))
                                },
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

                    AnimatedVisibility(
                        visible = snap.updatePanelOpen,
                        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.95f, animationSpec = tween(220)),
                        exit = fadeOut(tween(160))
                    ) {
                        UpdateBackupOverlay(
                            snapshot = snap,
                            vm = game,
                            onExportBackup = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportBackupLauncher.launch("seventh_shift_backup_$stamp.json")
                            },
                            onImportBackup = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            }
                        )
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
