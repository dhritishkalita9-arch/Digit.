package io.github.dhritishkalita.digit.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.dhritishkalita.digit.audio.SoundEngine
import io.github.dhritishkalita.digit.data.AppStateStore
import io.github.dhritishkalita.digit.data.DigitMaterial
import io.github.dhritishkalita.digit.data.DigitThemeCatalog
import io.github.dhritishkalita.digit.data.HistoryItem
import io.github.dhritishkalita.digit.data.PersistedSnapshot
import io.github.dhritishkalita.digit.engine.AngleUnit
import io.github.dhritishkalita.digit.engine.CalcMathEngine
import io.github.dhritishkalita.digit.engine.CalcNumberFormatter
import io.github.dhritishkalita.digit.engine.EvalOutcome
import io.github.dhritishkalita.digit.engine.MathErrorCode
import io.github.dhritishkalita.digit.haptics.HapticEngine
import io.github.dhritishkalita.digit.haptics.HapticStrength
import io.github.dhritishkalita.digit.haptics.HapticStyle
import io.github.dhritishkalita.digit.updater.GitHubUpdater
import io.github.dhritishkalita.digit.updater.ReleaseInfo
import io.github.dhritishkalita.digit.updater.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.util.Locale

@Immutable
data class DigitUiState(
    val materials: List<DigitMaterial> = DigitThemeCatalog.all,
    val currentMaterial: DigitMaterial = DigitThemeCatalog.default,
    val expression: String = "",
    val cursor: Int = 0,
    val sceneText: String = "0",
    val sceneHighlighted: Boolean = false,
    val livePreview: String = "",
    val isLivePreviewError: Boolean = false,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val memoryValue: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val justEvaluated: Boolean = false,
    val errorBanner: String? = null,
    val toastMessage: String? = null,
    val showSettings: Boolean = false,
    val showHistory: Boolean = false,
    val hasUnlockedToybox: Boolean = false,
    val floatingKeypad: Boolean = true,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val hapticStrength: HapticStrength = HapticStrength.CRISP,
    val motionParallaxEnabled: Boolean = true,
    val livePreviewEnabled: Boolean = false,
    val scientificExpanded: Boolean = false,
    val selectedAppIcon: String = "digit",
    val sessionCount: Int = 1,
    val history: List<HistoryItem> = emptyList(),
    val appVersion: String = "1.0.0",
    val githubRepo: String = GitHubUpdater.DEFAULT_GITHUB_REPO,
    val autoCheckUpdates: Boolean = true,
    val isCheckingUpdate: Boolean = false,
    val updateStatusMessage: String? = null,
    val availableUpdate: ReleaseInfo? = null,
    val isDownloadingUpdate: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApk: File? = null,
    val pulseTick: Int = 0,
    val equalsBurstTick: Int = 0,
    val shakeTick: Int = 0
)

class DigitViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val mathEngine = CalcMathEngine()
    private val store = AppStateStore(appContext)
    val soundEngine = SoundEngine(appContext)
    val hapticEngine = HapticEngine(appContext)

    private val initial = store.loadSnapshot()
    private val versionName = GitHubUpdater.getCurrentVersionName(appContext)

    private val undoStack = ArrayDeque<Pair<String, Int>>()
    private val redoStack = ArrayDeque<Pair<String, Int>>()
    private var overflowIdx = 0
    private var lastEvaluatedInput: String? = null
    private var lastUpdateCheckMs = initial.lastUpdateCheckMs
    private var nextHistoryId = (initial.history.maxOfOrNull { it.id } ?: 0L) + 1L
    private var toastJob: Job? = null
    private var errorJob: Job? = null

    private val overflowLines = listOf(
        "Astronomically large.",
        "Past the display horizon.",
        "Even the 3D engine blinked.",
        "That needs scientific notation.",
        "Approaching galactic scale.",
        "Big math. Try dividing by something.",
        "Too wide for sculpted silicon.",
        "Result exceeds 15 decimal digits."
    )

    private val _state: MutableStateFlow<DigitUiState>
    val state: StateFlow<DigitUiState>

    init {
        val expr = savedState.get<String>(KEY_EXPR) ?: initial.lastExpression
        val cur = (savedState.get<Int>(KEY_CURSOR) ?: initial.lastCursor).coerceIn(0, expr.length)
        soundEngine.configure(initial.soundEnabled, initial.soundVolume)
        hapticEngine.strength = initial.hapticStrength
        store.incrementSessionCount(initial.sessionCount)

        val preview = computeLivePreview(expr, initial.angleUnit)
        _state = MutableStateFlow(
            DigitUiState(
                currentMaterial = DigitThemeCatalog.byId(initial.themeId),
                expression = expr,
                cursor = cur,
                sceneText = if (expr.isEmpty()) "0" else extractActiveHeroText(expr, preview),
                livePreview = preview.first,
                isLivePreviewError = preview.second,
                angleUnit = initial.angleUnit,
                memoryValue = initial.memoryValue,
                hasUnlockedToybox = initial.hasUnlockedToybox,
                floatingKeypad = initial.floatingKeypad,
                soundEnabled = initial.soundEnabled,
                soundVolume = initial.soundVolume,
                hapticStrength = initial.hapticStrength,
                motionParallaxEnabled = initial.motionParallaxEnabled,
                livePreviewEnabled = initial.livePreviewEnabled,
                scientificExpanded = initial.scientificExpanded,
                selectedAppIcon = initial.selectedAppIcon,
                sessionCount = initial.sessionCount,
                history = initial.history,
                appVersion = versionName,
                githubRepo = initial.githubRepo,
                autoCheckUpdates = initial.autoCheckUpdates
            )
        )
        state = _state.asStateFlow()

        if (initial.autoCheckUpdates && initial.githubRepo.isNotBlank()) {
            checkForUpdates(manual = false)
        }
    }

    private fun pushUndo() {
        val s = _state.value
        val snap = s.expression to s.cursor
        if (undoStack.lastOrNull() != snap) {
            undoStack.addLast(snap)
            if (undoStack.size > 60) undoStack.removeFirst()
        }
        redoStack.clear()
    }

    private fun updateExpression(
        expr: String,
        cursor: Int,
        justEvaluated: Boolean = false,
        sceneOverride: String? = null,
        highlighted: Boolean = false
    ) {
        val safeCursor = cursor.coerceIn(0, expr.length)
        savedState[KEY_EXPR] = expr
        savedState[KEY_CURSOR] = safeCursor
        val preview = computeLivePreview(expr, _state.value.angleUnit)
        val scene = sceneOverride ?: if (expr.isEmpty()) "0" else extractActiveHeroText(expr, preview)
        _state.update {
            it.copy(
                expression = expr,
                cursor = safeCursor,
                sceneText = scene,
                sceneHighlighted = highlighted,
                livePreview = preview.first,
                isLivePreviewError = preview.second,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                justEvaluated = justEvaluated
            )
        }
        persist(includeHistory = false)
    }

    private fun computeLivePreview(expr: String, unit: AngleUnit): Pair<String, Boolean> {
        if (expr.isBlank()) return "" to false
        return when (val out = mathEngine.evaluate(expr, unit, Locale.getDefault())) {
            is EvalOutcome.Success -> if (out.exceedsShowcaseLimit) "TOO BIG!" to true else out.formatted to false
            is EvalOutcome.Failure -> when (out.code) {
                MathErrorCode.DIVIDE_BY_ZERO -> "÷ 0" to true
                MathErrorCode.DOMAIN_ERROR -> "Undefined" to true
                MathErrorCode.OVERFLOW -> "Overflow" to true
                MathErrorCode.SYNTAX_ERROR -> "" to false
            }
            EvalOutcome.Empty -> "" to false
        }
    }

    private fun extractActiveHeroText(expr: String, preview: Pair<String, Boolean>): String {
        val clean = expr.trim()
        if (clean.isEmpty()) return "0"
        val split = clean.indexOfLast { it in setOf('+', '−', '-', '×', '*', '÷', '/', '^', '(') }
        val tail = if (split >= 0 && split < clean.lastIndex) clean.substring(split + 1).trim() else clean
        if (tail.isNotEmpty() && tail.none { it.isLetter() || it == '√' || it == 'π' }) return tail
        if (preview.first.isNotEmpty() && !preview.second) return preview.first.replace(" ", "")
        return tail.ifEmpty { clean }.takeLast(10)
    }

    fun onDigit(d: String, view: View? = null) {
        soundEngine.playNumber()
        hapticEngine.perform(HapticStyle.KEY_CLICK, view)
        pushUndo()
        val s = _state.value
        val base = if (s.justEvaluated) "" else s.expression
        val pos = if (s.justEvaluated) 0 else s.cursor
        updateExpression(base.substring(0, pos) + d + base.substring(pos), pos + d.length)
        bumpPulse()
    }

    fun onDecimal(view: View? = null) {
        soundEngine.playNumber()
        hapticEngine.perform(HapticStyle.MICRO_TICK, view)
        val sep = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator.toString()
        pushUndo()
        val s = _state.value
        val base = if (s.justEvaluated) "0" else s.expression
        val pos = if (s.justEvaluated) 1 else s.cursor
        val before = base.substring(0, pos)
        val after = base.substring(pos)
        val segStart = before.indexOfLast { !it.isDigit() && it != '.' && it != ',' }.let { if (it < 0) 0 else it + 1 }
        val segEndRel = after.indexOfFirst { !it.isDigit() && it != '.' && it != ',' }.let { if (it < 0) after.length else it }
        if ((before.substring(segStart) + after.substring(0, segEndRel)).contains(sep)) return
        val ins = if (before.isEmpty() || !before.last().isDigit()) "0$sep" else sep
        updateExpression(before + ins + after, pos + ins.length)
        bumpPulse()
    }

    fun onOperator(op: String, view: View? = null) {
        soundEngine.playOperator()
        hapticEngine.perform(HapticStyle.OPERATOR, view)
        pushUndo()
        val s = _state.value
        val base = if (s.justEvaluated) lastEvaluatedInput ?: s.expression else s.expression
        lastEvaluatedInput = null
        val pos = if (s.justEvaluated) base.length else s.cursor
        val before = base.substring(0, pos)
        val after = base.substring(pos)
        val ops = setOf('+', '−', '-', '×', '*', '÷', '/', '^')
        val updated: String
        val nextPos: Int
        when {
            before.isNotEmpty() && before.last() in ops && op != "−" -> {
                updated = before.dropLast(1) + op + after; nextPos = pos
            }
            before.isEmpty() && op != "−" -> {
                updated = "0$op$after"; nextPos = pos + op.length + 1
            }
            else -> {
                updated = before + op + after; nextPos = pos + op.length
            }
        }
        updateExpression(updated, nextPos, justEvaluated = false)
        bumpPulse()
    }

    fun onPercent(view: View? = null) {
        soundEngine.playOperator()
        hapticEngine.perform(HapticStyle.OPERATOR, view)
        pushUndo()
        val s = _state.value
        updateExpression(s.expression.substring(0, s.cursor) + "%" + s.expression.substring(s.cursor), s.cursor + 1)
        bumpPulse()
    }

    fun onSmartParen(view: View? = null) {
        soundEngine.playOperator()
        hapticEngine.perform(HapticStyle.MICRO_TICK, view)
        pushUndo()
        val s = _state.value
        val ch = mathEngine.smartParen(s.expression, s.cursor).toString()
        updateExpression(s.expression.substring(0, s.cursor) + ch + s.expression.substring(s.cursor), s.cursor + 1)
        bumpPulse()
    }

    fun onNegate(view: View? = null) {
        soundEngine.playOperator()
        hapticEngine.perform(HapticStyle.OPERATOR, view)
        pushUndo()
        val expr = _state.value.expression
        val toggled = if (expr.isEmpty()) "−" else if (expr.startsWith("−")) expr.removePrefix("−") else "−$expr"
        updateExpression(toggled, toggled.length)
        bumpPulse()
    }

    fun onInsertToken(token: String, view: View? = null) {
        soundEngine.playEdit()
        hapticEngine.perform(HapticStyle.MICRO_TICK, view)
        pushUndo()
        val s = _state.value
        val base = if (s.justEvaluated) "" else s.expression
        val pos = if (s.justEvaluated) 0 else s.cursor
        updateExpression(base.substring(0, pos) + token + base.substring(pos), pos + token.length)
        bumpPulse()
    }

    fun onBackspace(view: View? = null) {
        val s = _state.value
        if (s.expression.isEmpty() || s.cursor == 0) return
        soundEngine.playDelete()
        hapticEngine.perform(HapticStyle.MICRO_TICK, view)
        pushUndo()
        updateExpression(s.expression.removeRange(s.cursor - 1, s.cursor), s.cursor - 1)
    }

    fun onClear(view: View? = null) {
        soundEngine.playClear()
        hapticEngine.perform(HapticStyle.CLEAR_DROP, view)
        if (_state.value.expression.isNotEmpty()) pushUndo()
        overflowIdx = 0
        lastEvaluatedInput = null
        updateExpression("", 0, sceneOverride = "0", highlighted = false)
        bumpPulse()
    }

    fun onEquals(view: View? = null) {
        val s = _state.value
        if (s.expression.isBlank()) return
        val outcome = mathEngine.evaluate(s.expression, s.angleUnit, Locale.getDefault())
        val unlocked = !s.hasUnlockedToybox && mathEngine.isToyboxUnlockTrigger(s.expression, outcome)
        if (unlocked) {
            soundEngine.playUnlock()
            hapticEngine.perform(HapticStyle.UNLOCK_FANFARE, view)
            _state.update { it.copy(hasUnlockedToybox = true, currentMaterial = DigitThemeCatalog.byId("toybox")) }
            showToast("Toybox Material Unlocked!")
        } else {
            soundEngine.playEquals()
            hapticEngine.perform(HapticStyle.EQUALS_LATCH, view)
        }

        when (outcome) {
            is EvalOutcome.Success -> {
                pushUndo()
                lastEvaluatedInput = CalcNumberFormatter.formatForHistoryInput(outcome.value, Locale.getDefault())
                recordHistory(s.expression, outcome.formatted, outcome.value.toPlainString())
                _state.update { it.copy(equalsBurstTick = it.equalsBurstTick + 1) }
                if (outcome.exceedsShowcaseLimit) {
                    showErrorBanner(overflowLines[overflowIdx++ % overflowLines.size])
                    updateExpression(s.expression, s.expression.length, justEvaluated = true, sceneOverride = "TOO BIG!", highlighted = true)
                } else {
                    overflowIdx = 0
                    updateExpression(s.expression, s.expression.length, justEvaluated = true, sceneOverride = outcome.compactFormatted, highlighted = true)
                }
                persist(includeHistory = true)
            }
            is EvalOutcome.Failure -> {
                val msg = when (outcome.code) {
                    MathErrorCode.DIVIDE_BY_ZERO -> "Cannot divide by zero."
                    MathErrorCode.DOMAIN_ERROR -> "Outside mathematical domain."
                    MathErrorCode.OVERFLOW -> overflowLines[overflowIdx++ % overflowLines.size]
                    MathErrorCode.SYNTAX_ERROR -> outcome.message
                }
                showErrorBanner(msg)
                _state.update { it.copy(sceneText = "ERROR", sceneHighlighted = true, shakeTick = it.shakeTick + 1) }
            }
            EvalOutcome.Empty -> {}
        }
    }

    fun onCursorChanged(index: Int) {
        val safe = index.coerceIn(0, _state.value.expression.length)
        if (safe == _state.value.cursor) return
        savedState[KEY_CURSOR] = safe
        _state.update { it.copy(cursor = safe, justEvaluated = false) }
    }

    fun onUndo(view: View? = null) {
        val prev = undoStack.removeLastOrNull() ?: return
        soundEngine.playEdit(); hapticEngine.perform(HapticStyle.MICRO_TICK, view)
        redoStack.addLast(_state.value.expression to _state.value.cursor)
        updateExpression(prev.first, prev.second, justEvaluated = false)
    }

    fun onRedo(view: View? = null) {
        val next = redoStack.removeLastOrNull() ?: return
        soundEngine.playEdit(); hapticEngine.perform(HapticStyle.MICRO_TICK, view)
        undoStack.addLast(_state.value.expression to _state.value.cursor)
        updateExpression(next.first, next.second, justEvaluated = false)
    }

    fun onCopy(view: View? = null) {
        val s = _state.value
        val text = when {
            s.justEvaluated && s.livePreview.isNotEmpty() -> s.livePreview
            s.expression.isNotEmpty() -> s.livePreview.takeIf { it.isNotEmpty() && !s.isLivePreviewError } ?: s.expression
            else -> s.sceneText
        }
        (appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("Digit.", text))
        soundEngine.playCopy()
        hapticEngine.perform(HapticStyle.COPY_SNAP, view)
        _state.update { it.copy(shakeTick = it.shakeTick + 1) }
        showToast("Copied")
    }

    fun onPaste(view: View? = null) {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(appContext)?.toString()?.trim() ?: return
        if (clip.isEmpty()) return
        soundEngine.playEdit(); hapticEngine.perform(HapticStyle.KEY_CLICK, view)
        pushUndo()
        val s = _state.value
        val base = if (s.justEvaluated) "" else s.expression
        val pos = if (s.justEvaluated) 0 else s.cursor
        updateExpression(base.substring(0, pos) + clip + base.substring(pos), pos + clip.length)
    }

    fun onMemoryAdd(view: View? = null) {
        val out = mathEngine.evaluate(_state.value.expression.ifBlank { "0" }, _state.value.angleUnit, Locale.getDefault())
        if (out !is EvalOutcome.Success) return
        val existing = _state.value.memoryValue?.let { runCatching { BigDecimal(it) }.getOrNull() } ?: BigDecimal.ZERO
        val total = existing.add(out.value)
        soundEngine.playEdit(); hapticEngine.perform(HapticStyle.MICRO_TICK, view)
        _state.update { it.copy(memoryValue = total.stripTrailingZeros().toPlainString()) }
        persist(includeHistory = false)
        showToast("M+ ${CalcNumberFormatter.format(total, Locale.getDefault())}")
    }

    fun onMemoryRecall(view: View? = null) {
        val mem = _state.value.memoryValue ?: return
        val f = runCatching { CalcNumberFormatter.formatForHistoryInput(BigDecimal(mem), Locale.getDefault()) }.getOrDefault(mem)
        onInsertToken(f, view)
    }

    fun onMemoryClear(view: View? = null) {
        soundEngine.playClear(); hapticEngine.perform(HapticStyle.MICRO_TICK, view)
        _state.update { it.copy(memoryValue = null) }
        persist(includeHistory = false)
        showToast("Memory cleared")
    }

    fun toggleAngleUnit(view: View? = null) {
        soundEngine.playEdit(); hapticEngine.perform(HapticStyle.MICRO_TICK, view)
        val next = _state.value.angleUnit.toggled()
        val preview = computeLivePreview(_state.value.expression, next)
        _state.update { it.copy(angleUnit = next, livePreview = preview.first, isLivePreviewError = preview.second) }
        persist(includeHistory = false)
    }

    fun selectMaterial(id: String, view: View? = null) {
        val mat = DigitThemeCatalog.byId(id)
        if (mat.requiresUnlock && !_state.value.hasUnlockedToybox) {
            soundEngine.playCopy()
            showToast("Evaluate 500 = to unlock Toybox!")
            return
        }
        soundEngine.playEdit(); hapticEngine.perform(HapticStyle.OPERATOR, view)
        _state.update { it.copy(currentMaterial = mat) }
        persist(includeHistory = false)
    }

    fun onSpinDetent(fast: Boolean, velocityNorm: Float, view: View? = null) {
        if (fast) soundEngine.playSpinFast() else soundEngine.playSpinSlow()
        hapticEngine.perform(HapticStyle.SPIN_DETENT, view, velocityNorm)
    }

    fun setShowSettings(show: Boolean) {
        soundEngine.playEdit()
        _state.update { it.copy(showSettings = show, showHistory = if (show) false else it.showHistory) }
    }

    fun setShowHistory(show: Boolean) {
        soundEngine.playEdit()
        _state.update { it.copy(showHistory = show, showSettings = if (show) false else it.showSettings) }
    }

    fun toggleScientificExpanded(view: View? = null) {
        soundEngine.playEdit(); hapticEngine.perform(HapticStyle.MICRO_TICK, view)
        _state.update { it.copy(scientificExpanded = !it.scientificExpanded) }
        persist(includeHistory = false)
    }

    fun toggleFloatingKeypad(enabled: Boolean) {
        soundEngine.playEdit()
        _state.update { it.copy(floatingKeypad = enabled) }
        persist(includeHistory = false)
    }

    fun toggleSound(enabled: Boolean) {
        _state.update { it.copy(soundEnabled = enabled) }
        soundEngine.configure(enabled, _state.value.soundVolume)
        if (enabled) soundEngine.playEdit()
        persist(includeHistory = false)
    }

    fun setSoundVolume(v: Float) {
        val clamped = v.coerceIn(0f, 1f)
        _state.update { it.copy(soundVolume = clamped) }
        soundEngine.configure(_state.value.soundEnabled, clamped)
        persist(includeHistory = false)
    }

    fun setHapticStrength(strength: HapticStrength, view: View? = null) {
        hapticEngine.strength = strength
        _state.update { it.copy(hapticStrength = strength) }
        if (strength != HapticStrength.OFF) hapticEngine.perform(HapticStyle.OPERATOR, view)
        persist(includeHistory = false)
    }

    fun toggleParallax(enabled: Boolean) {
        _state.update { it.copy(motionParallaxEnabled = enabled) }
        persist(includeHistory = false)
    }

    fun toggleLivePreview(enabled: Boolean) {
        _state.update { it.copy(livePreviewEnabled = enabled) }
        persist(includeHistory = false)
    }

    fun setGithubRepo(slug: String) {
        _state.update { it.copy(githubRepo = slug.trim(), updateStatusMessage = null) }
        persist(includeHistory = false)
    }

    fun toggleAutoCheckUpdates(enabled: Boolean) {
        _state.update { it.copy(autoCheckUpdates = enabled) }
        persist(includeHistory = false)
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_state.value.isCheckingUpdate) return
        val slug = _state.value.githubRepo.trim().ifEmpty { GitHubUpdater.DEFAULT_GITHUB_REPO }
        if (slug.isEmpty()) {
            if (manual) _state.update { it.copy(updateStatusMessage = "Set owner/repo first.") }
            return
        }
        val now = System.currentTimeMillis()
        val cd = if (manual) GitHubUpdater.MIN_MANUAL_CHECK_MS else GitHubUpdater.MIN_AUTO_CHECK_MS
        if (lastUpdateCheckMs > 0L && (now - lastUpdateCheckMs) < cd) {
            if (manual) {
                val waitSec = ((cd - (now - lastUpdateCheckMs)) / 1000L).coerceAtLeast(1L)
                _state.update { it.copy(updateStatusMessage = "Rate limited. Try again in ${waitSec}s.") }
            }
            return
        }
        lastUpdateCheckMs = now
        persist(includeHistory = false)
        _state.update { it.copy(isCheckingUpdate = true, updateStatusMessage = "Checking GitHub Releases…") }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { GitHubUpdater.checkLatestRelease(appContext, slug) }
            when (res) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _state.update { it.copy(isCheckingUpdate = false, availableUpdate = res.release, updateStatusMessage = "Update ${res.release.tagName} available!") }
                    soundEngine.playUnlock()
                }
                is UpdateCheckResult.UpToDate -> _state.update {
                    it.copy(isCheckingUpdate = false, updateStatusMessage = if (manual) "Up to date (v${res.currentVersion})." else null)
                }
                is UpdateCheckResult.Error -> _state.update {
                    it.copy(isCheckingUpdate = false, updateStatusMessage = if (manual) res.message else null)
                }
                UpdateCheckResult.RepoNotConfigured -> _state.update {
                    it.copy(isCheckingUpdate = false, updateStatusMessage = if (manual) "Set owner/repo in Updates." else null)
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _state.update { it.copy(availableUpdate = null, isDownloadingUpdate = false, downloadProgress = 0f) }
    }

    fun downloadAndInstallUpdate() {
        val rel = _state.value.availableUpdate ?: return
        val ready = _state.value.downloadedApk
        if (ready != null && ready.exists()) {
            if (!GitHubUpdater.launchInstall(appContext, ready)) showToast("Allow installs from Digit., then retry.")
            return
        }
        if (rel.apkDownloadUrl == null) { GitHubUpdater.openReleasePage(appContext, rel.htmlUrl); return }
        if (_state.value.isDownloadingUpdate) return
        _state.update { it.copy(isDownloadingUpdate = true, downloadProgress = 0f) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                GitHubUpdater.downloadApk(appContext, rel) { p -> _state.update { it.copy(downloadProgress = p) } }
            }
            res.onSuccess { file ->
                _state.update { it.copy(isDownloadingUpdate = false, downloadProgress = 1f, downloadedApk = file, updateStatusMessage = "Ready to install ${rel.tagName}.") }
                if (!GitHubUpdater.launchInstall(appContext, file)) showToast("Allow installs from Digit., then retry.")
            }.onFailure { err ->
                _state.update { it.copy(isDownloadingUpdate = false, updateStatusMessage = err.localizedMessage ?: "Download failed.") }
                showToast("Download failed")
            }
        }
    }

    fun openUpdateInBrowser() {
        _state.value.availableUpdate?.let { GitHubUpdater.openReleasePage(appContext, it.htmlUrl) }
    }

    fun selectAppIcon(iconKey: String) {
        val safe = if (iconKey == "digit_dark") "digit_dark" else "digit"
        val pm = appContext.packageManager
        val pkg = appContext.packageName
        mapOf("digit" to ".LauncherDigit", "digit_dark" to ".LauncherDigitDark").forEach { (k, cls) ->
            pm.setComponentEnabledSetting(
                ComponentName(pkg, "$pkg$cls"),
                if (k == safe) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        _state.update { it.copy(selectedAppIcon = safe) }
        persist(includeHistory = false)
        showToast("App icon updated")
    }

    fun copyDiagnostics() {
        val s = _state.value
        val text = "Digit. v$versionName\nMaterial: ${s.currentMaterial.name}\nHaptics: ${s.hapticStrength}\n" +
            "Sound: ${s.soundEnabled} (${(s.soundVolume * 100).toInt()}%)\nRepo: ${s.githubRepo}\n" +
            "Device: ${Build.MANUFACTURER} ${Build.MODEL} (API ${Build.VERSION.SDK_INT})"
        (appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("Digit. Diagnostics", text))
        showToast("Diagnostics copied")
    }

    private fun recordHistory(expr: String, formatted: String, raw: String) {
        val item = HistoryItem(nextHistoryId++, expr, formatted, raw, System.currentTimeMillis(), false)
        _state.update { it.copy(history = (listOf(item) + it.history).take(120)) }
    }

    fun togglePinHistory(id: Long) {
        soundEngine.playEdit()
        _state.update { st -> st.copy(history = st.history.map { if (it.id == id) it.copy(pinned = !it.pinned) else it }) }
        persist(includeHistory = true)
    }

    fun deleteHistory(id: Long) {
        soundEngine.playDelete()
        _state.update { st -> st.copy(history = st.history.filterNot { it.id == id }) }
        persist(includeHistory = true)
    }

    fun clearUnpinnedHistory(view: View? = null) {
        soundEngine.playClear(); hapticEngine.perform(HapticStyle.CLEAR_DROP, view)
        _state.update { st -> st.copy(history = st.history.filter { it.pinned }) }
        persist(includeHistory = true)
        showToast("Cleared unpinned history")
    }

    fun restoreHistoryExpression(item: HistoryItem) {
        soundEngine.playEdit(); pushUndo()
        updateExpression(item.expression, item.expression.length, justEvaluated = false)
        _state.update { it.copy(showHistory = false) }
    }

    fun insertHistoryResult(item: HistoryItem) {
        val f = runCatching { CalcNumberFormatter.formatForHistoryInput(BigDecimal(item.rawResult), Locale.getDefault()) }.getOrDefault(item.result)
        onInsertToken(f)
    }

    fun copyHistoryResult(item: HistoryItem) {
        (appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("Result", item.result))
        soundEngine.playCopy()
        showToast("Copied")
    }

    private fun bumpPulse() { _state.update { it.copy(pulseTick = it.pulseTick + 1) } }

    private fun showToast(msg: String) {
        toastJob?.cancel()
        _state.update { it.copy(toastMessage = msg) }
        toastJob = viewModelScope.launch {
            delay(1800)
            _state.update { if (it.toastMessage == msg) it.copy(toastMessage = null) else it }
        }
    }

    private fun showErrorBanner(msg: String) {
        errorJob?.cancel()
        _state.update { it.copy(errorBanner = msg) }
        errorJob = viewModelScope.launch {
            delay(2600)
            _state.update { if (it.errorBanner == msg) it.copy(errorBanner = null) else it }
        }
    }

    private fun persist(includeHistory: Boolean) {
        val s = _state.value
        store.saveSettings(
            PersistedSnapshot(
                themeId = s.currentMaterial.id,
                angleUnit = s.angleUnit,
                hasUnlockedToybox = s.hasUnlockedToybox,
                floatingKeypad = s.floatingKeypad,
                soundEnabled = s.soundEnabled,
                soundVolume = s.soundVolume,
                hapticStrength = s.hapticStrength,
                motionParallaxEnabled = s.motionParallaxEnabled,
                livePreviewEnabled = s.livePreviewEnabled,
                scientificExpanded = s.scientificExpanded,
                selectedAppIcon = s.selectedAppIcon,
                memoryValue = s.memoryValue,
                sessionCount = s.sessionCount,
                lastExpression = s.expression,
                lastCursor = s.cursor,
                githubRepo = s.githubRepo,
                autoCheckUpdates = s.autoCheckUpdates,
                lastUpdateCheckMs = lastUpdateCheckMs,
                history = s.history
            ),
            includeHistory = includeHistory
        )
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }

    private companion object {
        const val KEY_EXPR = "digit_expr"
        const val KEY_CURSOR = "digit_cursor"
    }
}
