package com.shoktuk.shoktukkeyboard.store

import Haptics
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import com.shoktuk.shoktukkeyboard.keyboard.ClickSounds
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.sounds
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.vibrations
import java.util.concurrent.CountDownLatch

/**
 * Debug only. Times what one key tap costs on the main thread, piece by piece, so a slow part shows up on a real phone:
 * `am start -n <pkg>/.store.DebugBenchActivity`, wait ~30 s, then `run-as <pkg> cat files/bench.txt`.
 * Each piece runs back to back (a stress burst) and 70 ms apart (fast typing); figures are milliseconds per call.
 */
class DebugBenchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val view = window.decorView
        val ctx = applicationContext
        val out = StringBuilder()
        Thread {
            fun run(name: String, gapMs: Long, n: Int, body: () -> Unit) {
                val times = DoubleArray(n)
                for (i in 0 until n) {
                    val latch = CountDownLatch(1)
                    runOnUiThread { val t0 = System.nanoTime(); body(); times[i] = (System.nanoTime() - t0) / 1e6; latch.countDown() }
                    latch.await()
                    if (gapMs > 0) Thread.sleep(gapMs)
                }
                times.sort()
                fun p(q: Double) = times[((n - 1) * q).toInt()]
                out.append("%-28s gap=%3dms n=%d  mean=%.3f p50=%.3f p95=%.3f p99=%.3f max=%.3f\n".format(name, gapMs, n, times.average(), p(.5), p(.95), p(.99), times.last()))
            }
            out.append("sounds=${ctx.sounds} vibrations=${ctx.vibrations}\n")
            for (gap in longArrayOf(0, 70)) {
                run("settings read", gap, 400) { ctx.sounds; ctx.vibrations }
                run("vibrate", gap, 400) { Haptics.vibrate(ctx, HapticFeedbackConstants.KEYBOARD_TAP) }
                run("click sound", gap, 400) { ClickSounds.click(view) }
                run("perform (buzz + click)", gap, 400) { Haptics.perform(view, HapticFeedbackConstants.KEYBOARD_TAP) }
            }
            openFileOutput("bench.txt", MODE_PRIVATE).use { it.write(out.toString().toByteArray()) }
            runOnUiThread { finish() }
        }.start()
    }
}
