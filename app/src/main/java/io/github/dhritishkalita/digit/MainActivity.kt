package io.github.dhritishkalita.digit

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dhritishkalita.digit.gl.Digit3DView
import io.github.dhritishkalita.digit.ui.CalcIcons
import io.github.dhritishkalita.digit.ui.DigitFonts
import io.github.dhritishkalita.digit.ui.DigitUiState
import io.github.dhritishkalita.digit.ui.DigitViewModel
import io.github.dhritishkalita.digit.ui.HistoryLedger
import io.github.dhritishkalita.digit.ui.KeypadView
import io.github.dhritishkalita.digit.ui.ReadoutView
import io.github.dhritishkalita.digit.ui.SettingsSheet

class MainActivity : ComponentActivity() {
    private val viewModel: DigitViewModel by viewModels()
    private var sensorManager: SensorManager? = null
    private var tiltSensor: Sensor? = null
    private var glView: Digit3DView? = null

    private val tiltListener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            if (!viewModel.state.value.motionParallaxEnabled) return
            glView?.renderer?.setTilt(-(e.values[0] / 9.81f).coerceIn(-1f, 1f), ((e.values[1] - 4.5f) / 9.81f).coerceIn(-1f, 1f), true)
        }
        override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        tiltSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val isLight = state.currentMaterial.isLightBackdrop && !state.showSettings
            LaunchedEffect(isLight) {
                enableEdgeToEdge(
                    statusBarStyle = if (isLight) SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (isLight) SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                )
            }
            DigitApp(state, viewModel) { glView = it }
        }
    }

    override fun onResume() {
        super.onResume()
        tiltSensor?.let { sensorManager?.registerListener(tiltListener, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(tiltListener)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val ev = event ?: return super.onKeyDown(keyCode, null)
        if (ev.isCtrlPressed) {
            when (keyCode) {
                KeyEvent.KEYCODE_Z -> { viewModel.onUndo(); return true }
                KeyEvent.KEYCODE_Y -> { viewModel.onRedo(); return true }
                KeyEvent.KEYCODE_C -> { viewModel.onCopy(); return true }
                KeyEvent.KEYCODE_V -> { viewModel.onPaste(); return true }
            }
        }
        val v = window.decorView
        val decSep = java.text.DecimalFormatSymbols.getInstance().decimalSeparator
        val ch = ev.unicodeChar.toChar()
        return when {
            ch in '0'..'9' -> { viewModel.onDigit(ch.toString(), v); true }
            ch == '.' || (ch == ',' && decSep == ',') -> { viewModel.onDecimal(v); true }
            ch == '+' -> { viewModel.onOperator("+", v); true }
            ch == '-' -> { viewModel.onOperator("−", v); true }
            ch == '*' || ch == 'x' || ch == 'X' -> { viewModel.onOperator("×", v); true }
            ch == '/' -> { viewModel.onOperator("÷", v); true }
            ch == '^' -> { viewModel.onOperator("^", v); true }
            ch == '%' -> { viewModel.onPercent(v); true }
            ch == '!' -> { viewModel.onInsertToken("!", v); true }
            ch == '(' || ch == ')' -> { viewModel.onInsertToken(ch.toString(), v); true }
            keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER || ch == '=' -> { viewModel.onEquals(v); true }
            keyCode == KeyEvent.KEYCODE_DEL -> { viewModel.onBackspace(v); true }
            keyCode == KeyEvent.KEYCODE_ESCAPE -> { viewModel.onClear(v); true }
            else -> super.onKeyDown(keyCode, ev)
        }
    }
}

@Composable
private fun DigitApp(ui: DigitUiState, vm: DigitViewModel, onBind: (Digit3DView) -> Unit) {
    val mat = ui.currentMaterial
    val lifecycle = LocalLifecycleOwner.current
    val view = LocalView.current

    BackHandler(enabled = ui.showSettings || ui.showHistory) {
        if (ui.showSettings) vm.setShowSettings(false) else vm.setShowHistory(false)
    }

    var glRef by remember { mutableStateOf<Digit3DView?>(null) }
    LaunchedEffect(mat.id) { glRef?.renderer?.setMaterial(mat) }
    LaunchedEffect(ui.sceneText, ui.sceneHighlighted) { glRef?.renderer?.setDisplayText(ui.sceneText, ui.sceneHighlighted) }
    LaunchedEffect(ui.motionParallaxEnabled) { if (!ui.motionParallaxEnabled) glRef?.renderer?.setTilt(0f, 0f, false) }
    LaunchedEffect(ui.pulseTick) { if (ui.pulseTick > 0) glRef?.renderer?.triggerBounce(0.18f) }
    LaunchedEffect(ui.equalsBurstTick) { if (ui.equalsBurstTick > 0) glRef?.renderer?.triggerEqualsBurst() }
    LaunchedEffect(ui.shakeTick) { if (ui.shakeTick > 0) glRef?.renderer?.triggerShake() }

    DisposableEffect(glRef, lifecycle) {
        val v = glRef
        if (v != null) lifecycle.lifecycle.addObserver(v)
        onDispose { if (v != null) lifecycle.lifecycle.removeObserver(v) }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(mat.backgroundColor)) {
        val isTwoPane = maxWidth >= 600.dp
        val isCompactH = maxHeight < 520.dp
        val overlayCovered = ui.showSettings || (ui.showHistory && !isTwoPane)
        LaunchedEffect(overlayCovered, glRef) { glRef?.setOverlayCovered(overlayCovered) }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                Digit3DView(
                    ctx, mat,
                    onTapCopy = { vm.onCopy(view) },
                    onSpinDetent = { fast, vel -> vm.onSpinDetent(fast, vel, view) }
                ).also {
                    it.renderer.setDisplayText(ui.sceneText, ui.sceneHighlighted)
                    glRef = it; onBind(it)
                }
            }
        )

        Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (isCompactH) 2.dp else 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val fg = mat.primaryText.copy(alpha = 0.56f)
                    if (!isTwoPane) {
                        Box(Modifier.size(34.dp).clip(CircleShape).clickable { vm.setShowHistory(true) }, contentAlignment = Alignment.Center) {
                            Icon(CalcIcons.History, contentDescription = "History", tint = fg, modifier = Modifier.size(18.dp))
                        }
                    } else Spacer(Modifier.size(34.dp))
                    Box(Modifier.size(34.dp).clip(CircleShape).clickable { vm.setShowSettings(true) }, contentAlignment = Alignment.Center) {
                        Icon(CalcIcons.Sliders, contentDescription = "Settings", tint = fg, modifier = Modifier.size(18.dp))
                    }
                }

                ReadoutView(
                    mat, ui.expression, ui.cursor, ui.justEvaluated, ui.livePreview,
                    ui.isLivePreviewError, ui.livePreviewEnabled, ui.memoryValue, ui.errorBanner,
                    vm::onCursorChanged, { vm.onCopy(view) }, { vm.onMemoryClear(view) }
                )

                Box(
                    Modifier.fillMaxWidth().weight(1f).onGloballyPositioned { coords ->
                        val p = coords.positionInRoot()
                        glRef?.renderer?.setHeroBounds(p.x.toInt(), p.y.toInt(), coords.size.width, coords.size.height)
                    }
                )

                KeypadView(
                    mat, ui.angleUnit, ui.floatingKeypad, ui.scientificExpanded, ui.canUndo, ui.canRedo, isCompactH,
                    vm::onDigit, vm::onDecimal, vm::onOperator, vm::onPercent, vm::onSmartParen, vm::onNegate,
                    vm::onInsertToken, vm::onBackspace, vm::onClear, vm::clearUnpinnedHistory, vm::onEquals,
                    vm::onUndo, vm::onRedo, vm::onCopy, vm::onPaste, vm::onMemoryAdd, vm::onMemoryRecall,
                    vm::toggleAngleUnit, vm::toggleScientificExpanded
                )
            }

            if (isTwoPane) {
                Box(Modifier.width(1.dp).fillMaxHeight().background(mat.primaryText.copy(alpha = 0.12f)))
                HistoryLedger(
                    mat, ui.history, false, {}, vm::togglePinHistory, vm::deleteHistory,
                    { vm.clearUnpinnedHistory(view) }, vm::restoreHistoryExpression,
                    vm::insertHistoryResult, vm::copyHistoryResult, Modifier.width(290.dp).fillMaxHeight()
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(ui.showHistory && !isTwoPane, enter = fadeIn() + slideInHorizontally { -it / 2 }, exit = fadeOut() + slideOutHorizontally { -it / 2 }) {
            HistoryLedger(
                mat, ui.history, true, { vm.setShowHistory(false) }, vm::togglePinHistory, vm::deleteHistory,
                { vm.clearUnpinnedHistory(view) }, vm::restoreHistoryExpression,
                vm::insertHistoryResult, vm::copyHistoryResult, Modifier.fillMaxSize()
            )
        }

        androidx.compose.animation.AnimatedVisibility(ui.showSettings, enter = fadeIn() + slideInVertically { it / 6 }, exit = fadeOut() + slideOutVertically { it / 6 }) {
            SettingsSheet(
                ui, { vm.setShowSettings(false) }, { vm.selectMaterial(it, view) }, vm::toggleFloatingKeypad,
                vm::toggleParallax, vm::toggleLivePreview, { if (it != ui.scientificExpanded) vm.toggleScientificExpanded(view) },
                vm::toggleSound, vm::setSoundVolume, vm::setHapticStrength, vm::selectAppIcon,
                vm::setGithubRepo, vm::toggleAutoCheckUpdates, { vm.checkForUpdates(true) }, vm::copyDiagnostics
            )
        }

        ui.availableUpdate?.let { rel ->
            AlertDialog(
                onDismissRequest = { if (!ui.isDownloadingUpdate) vm.dismissUpdateDialog() },
                containerColor = Color(0xFF14161D), titleContentColor = Color.White, textContentColor = Color(0xFFD0D5E2),
                title = { Text("Update ${rel.tagName}", fontFamily = DigitFonts.Display, fontWeight = FontWeight.Bold, fontSize = 26.sp) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(rel.notes, fontFamily = DigitFonts.Body, fontSize = 14.sp, maxLines = 8)
                        if (ui.isDownloadingUpdate) {
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator({ ui.downloadProgress }, Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)), color = Color(0xFFFFB200), trackColor = Color.White.copy(alpha = 0.14f))
                            Text("${(ui.downloadProgress * 100).toInt()}%", fontFamily = DigitFonts.Mono, fontSize = 11.sp)
                        }
                    }
                },
                confirmButton = {
                    TextButton(enabled = !ui.isDownloadingUpdate, onClick = vm::downloadAndInstallUpdate) {
                        Text(when { ui.downloadedApk != null -> "Install Now"; rel.apkDownloadUrl != null -> "Download & Install"; else -> "Open Release" }, fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFFB200))
                    }
                },
                dismissButton = {
                    Row {
                        if (rel.apkDownloadUrl != null && !ui.isDownloadingUpdate) TextButton(onClick = vm::openUpdateInBrowser) { Text("Browser", color = Color(0xFF9EA6B8)) }
                        if (!ui.isDownloadingUpdate) TextButton(onClick = vm::dismissUpdateDialog) { Text("Later", color = Color(0xFF9EA6B8)) }
                    }
                }
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = ui.toastMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(top = 44.dp)
        ) {
            ui.toastMessage?.let { msg ->
                Row(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xE816181F)).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(msg, fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = Color.White)
                    if (ui.undoDeleteAvailable) {
                        Text(
                            "UNDO",
                            fontFamily = DigitFonts.Mono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = Color(0xFFFFB200),
                            modifier = Modifier.clickable { vm.undoDeleteHistory() }
                        )
                    }
                }
            }
        }
    }
}
