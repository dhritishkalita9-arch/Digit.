package io.github.dhritishkalita.digit.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.random.Random

/** Preloads Digit.'s 100% original synthesized tactile mechanical foley sound pools off the main thread. */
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
        val pkg = appContext.packageName
        val res = appContext.resources

        fun loadPool(key: String, names: List<String>) {
            val ids = ArrayList<Int>(names.size)
            for (name in names) {
                if (released) return
                val id = res.getIdentifier(name, "raw", pkg)
                if (id != 0) {
                    val sid = soundPool.load(appContext, id, 1)
                    if (sid != 0) ids.add(sid)
                }
            }
            if (ids.isNotEmpty()) pools[key] = ids.toIntArray()
        }

        loadPool("num", (1..16).map { "key_num_$it" })
        loadPool("op", (1..4).map { "key_op_$it" })
        loadPool("clear", (1..4).map { "key_clear_$it" })
        loadPool("del", (1..4).map { "key_del_$it" })
        loadPool("eq", (1..6).map { "key_eq_$it" })
        loadPool("edit", (1..4).map { "key_edit_$it" })
        loadPool("spin_slow", (1..8).map { "spin_slow_$it" })
        loadPool("spin_fast", (1..6).map { "spin_fast_$it" })
        loadPool("copy", (1..4).map { "copy_snap_$it" })
        loadPool("unlock", listOf("unlock_chime"))
    }

    fun configure(enabled: Boolean, volume: Float) {
        this.enabled = enabled
        this.volume = volume.coerceIn(0f, 1f)
    }

    fun playNumber() = play("num", 0.90f, 0.025f)
    fun playOperator() = play("op", 0.92f, 0.02f)
    fun playClear() = play("clear", 0.95f)
    fun playDelete() = play("del", 0.86f, 0.03f)
    fun playEquals() = play("eq", 1.0f)
    fun playEdit() = play("edit", 0.78f, 0.02f)
    fun playCopy() = play("copy", 0.88f)
    fun playSpinSlow() = play("spin_slow", 0.56f, 0.04f)
    fun playSpinFast() = play("spin_fast", 0.72f, 0.04f)
    fun playUnlock() = play("unlock", 1.0f)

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
