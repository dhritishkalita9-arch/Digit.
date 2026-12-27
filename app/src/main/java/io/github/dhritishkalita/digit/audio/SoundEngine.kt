package io.github.dhritishkalita.digit.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import io.github.dhritishkalita.digit.R
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.random.Random

/** Preloads Digit.'s 19 curated CC0 1.0 SoundKit UI Playful sound effects off the main thread using direct R.raw IDs. */
class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "digit-audio-loader").apply { isDaemon = true }
    }

    @Volatile private var enabled: Boolean = true
    @Volatile private var volume: Float = 0.85f
    @Volatile private var released: Boolean = false

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val pools = ConcurrentHashMap<String, IntArray>()
    private val lastPlayed = ConcurrentHashMap<String, Int>()

    init {
        executor.execute { preloadAll() }
    }

    private fun preloadAll() {
        fun loadPool(key: String, resIds: IntArray) {
            val loaded = ArrayList<Int>(resIds.size)
            for (resId in resIds) {
                if (released) return
                val sid = soundPool.load(appContext, resId, 1)
                if (sid != 0) loaded.add(sid)
            }
            if (loaded.isNotEmpty()) pools[key] = loaded.toIntArray()
        }

        loadPool("num", intArrayOf(R.raw.pf_num_balloon, R.raw.pf_num_clicky, R.raw.pf_num_bubble))
        loadPool("op", intArrayOf(R.raw.pf_op_plop, R.raw.pf_op_mouth, R.raw.pf_op_lowbub))
        loadPool("del", intArrayOf(R.raw.pf_del_cancel, R.raw.pf_del_crumple))
        loadPool("clear", intArrayOf(R.raw.pf_clear_zip, R.raw.pf_clear_drop))
        loadPool("eq", intArrayOf(R.raw.pf_eq_sparkle))
        loadPool("err", intArrayOf(R.raw.pf_err_buzzer, R.raw.pf_err_soft))
        loadPool("edit", intArrayOf(R.raw.pf_edit_rollover, R.raw.pf_edit_pop))
        loadPool("spin_slow", intArrayOf(R.raw.pf_spin_rollover))
        loadPool("spin_fast", intArrayOf(R.raw.pf_spin_mouth, R.raw.pf_spin_rollover))
        loadPool("copy", intArrayOf(R.raw.pf_copy_ding))
        loadPool("unlock", intArrayOf(R.raw.pf_unlock_wink))
    }

    fun configure(enabled: Boolean, volume: Float) {
        this.enabled = enabled
        this.volume = volume.coerceIn(0f, 1f)
    }

    fun playNumber() = play("num", 0.90f, 0.04f)
    fun playOperator() = play("op", 0.92f, 0.035f)
    fun playClear() = play("clear", 0.94f, 0.02f)
    fun playDelete() = play("del", 0.86f, 0.035f)
    fun playEquals() = play("eq", 0.96f)
    fun playError() = play("err", 0.92f)
    fun playEdit() = play("edit", 0.80f, 0.03f)
    fun playCopy() = play("copy", 0.90f)
    fun playSpinSlow() = play("spin_slow", 0.58f, 0.055f)
    fun playSpinFast() = play("spin_fast", 0.76f, 0.055f)
    fun playUnlock() = play("unlock", 0.96f)

    private fun play(key: String, gain: Float, jitter: Float = 0f) {
        if (!enabled || released || volume <= 0.001f) return
        val arr = pools[key] ?: return
        if (arr.isEmpty()) return
        val idx = if (arr.size == 1) 0 else {
            val prev = lastPlayed[key] ?: -1
            var pick = Random.nextInt(arr.size)
            if (pick == prev) pick = (pick + 1) % arr.size
            lastPlayed[key] = pick
            pick
        }
        val vol = (volume * gain).coerceIn(0f, 1f)
        val rate = if (jitter > 0f) 1f + (Random.nextFloat() * 2f - 1f) * jitter else 1f
        soundPool.play(arr[idx], vol, vol, 1, 0, rate)
    }

    fun release() {
        released = true
        executor.shutdownNow()
        soundPool.release()
    }
}
