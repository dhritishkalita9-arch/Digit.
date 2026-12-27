package io.github.dhritishkalita.digit.data

import android.content.Context
import androidx.compose.runtime.Immutable
import io.github.dhritishkalita.digit.engine.AngleUnit
import io.github.dhritishkalita.digit.haptics.HapticStrength
import io.github.dhritishkalita.digit.updater.GitHubUpdater
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class HistoryItem(
    val id: Long,
    val expression: String,
    val result: String,
    val rawResult: String,
    val timestampMs: Long,
    val pinned: Boolean = false
)

@Immutable
data class PersistedSnapshot(
    val themeId: String = "amber",
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val hasUnlockedToybox: Boolean = false,
    val floatingKeypad: Boolean = true,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val hapticStrength: HapticStrength = HapticStrength.CRISP,
    val motionParallaxEnabled: Boolean = true,
    val livePreviewEnabled: Boolean = false,
    val scientificExpanded: Boolean = false,
    val selectedAppIcon: String = "digit",
    val memoryValue: String? = null,
    val sessionCount: Int = 1,
    val lastExpression: String = "",
    val lastCursor: Int = 0,
    val githubRepo: String = GitHubUpdater.DEFAULT_GITHUB_REPO,
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheckMs: Long = 0L,
    val history: List<HistoryItem> = emptyList()
)

class AppStateStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSnapshot(): PersistedSnapshot {
        val history = decodeHistory(prefs.getString(KEY_HISTORY, "[]") ?: "[]")
        val angle = runCatching {
            AngleUnit.valueOf(prefs.getString(KEY_ANGLE, AngleUnit.DEG.name) ?: AngleUnit.DEG.name)
        }.getOrDefault(AngleUnit.DEG)
        val strength = runCatching {
            HapticStrength.valueOf(prefs.getString(KEY_HAPTIC_STRENGTH, HapticStrength.CRISP.name) ?: HapticStrength.CRISP.name)
        }.getOrDefault(HapticStrength.CRISP)
        return PersistedSnapshot(
            themeId = prefs.getString(KEY_THEME, "amber") ?: "amber",
            angleUnit = angle,
            hasUnlockedToybox = prefs.getBoolean(KEY_TOYBOX, false),
            floatingKeypad = prefs.getBoolean(KEY_FLOATING, true),
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            soundVolume = prefs.getFloat(KEY_VOLUME, 0.85f).coerceIn(0f, 1f),
            hapticStrength = strength,
            motionParallaxEnabled = prefs.getBoolean(KEY_PARALLAX, true),
            livePreviewEnabled = prefs.getBoolean(KEY_LIVE_PREVIEW, false),
            scientificExpanded = prefs.getBoolean(KEY_SCI_EXPANDED, false),
            selectedAppIcon = if (prefs.getString(KEY_ICON, "digit") == "digit_dark") "digit_dark" else "digit",
            memoryValue = prefs.getString(KEY_MEMORY, null),
            sessionCount = prefs.getInt(KEY_SESSIONS, 0) + 1,
            lastExpression = prefs.getString(KEY_LAST_EXPR, "") ?: "",
            lastCursor = prefs.getInt(KEY_LAST_CURSOR, 0),
            githubRepo = (prefs.getString(KEY_GITHUB_REPO, GitHubUpdater.DEFAULT_GITHUB_REPO) ?: GitHubUpdater.DEFAULT_GITHUB_REPO)
                .let { if (it.equals("dhritishkalita9-arch/digit", ignoreCase = true)) GitHubUpdater.DEFAULT_GITHUB_REPO else it },
            autoCheckUpdates = prefs.getBoolean(KEY_AUTO_UPDATE, true),
            lastUpdateCheckMs = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L),
            history = history
        )
    }

    fun incrementSessionCount(count: Int) {
        prefs.edit().putInt(KEY_SESSIONS, count).apply()
    }

    fun saveSettings(snapshot: PersistedSnapshot, includeHistory: Boolean = false) {
        val editor = prefs.edit()
            .putString(KEY_THEME, snapshot.themeId)
            .putString(KEY_ANGLE, snapshot.angleUnit.name)
            .putBoolean(KEY_TOYBOX, snapshot.hasUnlockedToybox)
            .putBoolean(KEY_FLOATING, snapshot.floatingKeypad)
            .putBoolean(KEY_SOUND, snapshot.soundEnabled)
            .putFloat(KEY_VOLUME, snapshot.soundVolume.coerceIn(0f, 1f))
            .putString(KEY_HAPTIC_STRENGTH, snapshot.hapticStrength.name)
            .putBoolean(KEY_PARALLAX, snapshot.motionParallaxEnabled)
            .putBoolean(KEY_LIVE_PREVIEW, snapshot.livePreviewEnabled)
            .putBoolean(KEY_SCI_EXPANDED, snapshot.scientificExpanded)
            .putString(KEY_ICON, snapshot.selectedAppIcon)
            .putString(KEY_MEMORY, snapshot.memoryValue)
            .putInt(KEY_SESSIONS, snapshot.sessionCount)
            .putString(KEY_LAST_EXPR, snapshot.lastExpression)
            .putInt(KEY_LAST_CURSOR, snapshot.lastCursor)
            .putString(KEY_GITHUB_REPO, snapshot.githubRepo.trim())
            .putBoolean(KEY_AUTO_UPDATE, snapshot.autoCheckUpdates)
            .putLong(KEY_LAST_UPDATE_CHECK, snapshot.lastUpdateCheckMs)
        if (includeHistory) editor.putString(KEY_HISTORY, encodeHistory(snapshot.history))
        editor.apply()
    }

    private fun encodeHistory(items: List<HistoryItem>): String {
        val arr = JSONArray()
        for (item in items.take(MAX_HISTORY)) {
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("e", item.expression)
                    .put("r", item.result)
                    .put("rr", item.rawResult)
                    .put("t", item.timestampMs)
                    .put("p", item.pinned)
            )
        }
        return arr.toString()
    }

    private fun decodeHistory(raw: String): List<HistoryItem> {
        return try {
            val arr = JSONArray(raw)
            ArrayList<HistoryItem>(arr.length()).apply {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        HistoryItem(
                            id = obj.optLong("id", i.toLong()),
                            expression = obj.optString("e", ""),
                            result = obj.optString("r", ""),
                            rawResult = obj.optString("rr", obj.optString("r", "")),
                            timestampMs = obj.optLong("t", 0L),
                            pinned = obj.optBoolean("p", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val PREFS_NAME = "digit_app_state"
        const val MAX_HISTORY = 120

        const val KEY_THEME = "theme_id"
        const val KEY_ANGLE = "angle_unit"
        const val KEY_TOYBOX = "toybox_unlocked"
        const val KEY_FLOATING = "floating_keypad"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_VOLUME = "sound_volume"
        const val KEY_HAPTIC_STRENGTH = "haptic_strength"
        const val KEY_PARALLAX = "motion_parallax"
        const val KEY_LIVE_PREVIEW = "live_preview"
        const val KEY_SCI_EXPANDED = "sci_expanded"
        const val KEY_ICON = "app_icon"
        const val KEY_MEMORY = "memory_value"
        const val KEY_SESSIONS = "session_count"
        const val KEY_LAST_EXPR = "last_expression"
        const val KEY_LAST_CURSOR = "last_cursor"
        const val KEY_GITHUB_REPO = "github_repo"
        const val KEY_AUTO_UPDATE = "auto_check_updates"
        const val KEY_LAST_UPDATE_CHECK = "last_update_check_ms"
        const val KEY_HISTORY = "history_json"
    }
}
