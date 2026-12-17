import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import com.shoktuk.shoktukkeyboard.keyboard.ClickSounds
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.vibrations
import com.shoktuk.shoktukkeyboard.project.data.Vibrations

object Haptics {
    /** Sound and vibration are separate settings: the click sound follows Sounds, the buzz follows Vibrations. */
    fun perform(view: View, type: Int, force: Boolean = false) {
        // The buzz first: a plain motor needs tens of milliseconds to spin up, the click sound starts at once.
        com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("buzz") { vibrate(view.context, type) }
        com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("click") { afterBuzzStarts(view.context, view) { ClickSounds.click(view) } }
    }

    /**
     * Runs [sound] together with the buzz felt: a plain (non-haptic-engine) motor takes about this long to spin up, and a click heard
     * before the buzz is felt reads as a delay between them. Phones with a real haptic engine buzz at once, so nothing waits there.
     */
    fun afterBuzzStarts(context: Context, view: View, sound: () -> Unit) {
        val wait = motorSpinUpMs(context)
        if (wait <= 0L) sound() else view.postDelayed({ sound() }, wait)
    }

    private var spinUpMs = -1L
    private fun motorSpinUpMs(context: Context): Long {
        if (context.vibrations == Vibrations.Off) return 0L
        if (spinUpMs < 0) {
            val v = vibratorOf(context)
            spinUpMs = if (v != null && v.hasVibrator() && v.hasAmplitudeControl() && !hasPrimitives(v)) MOTOR_SPIN_UP_MS else 0L
        }
        return spinUpMs
    }

    private const val MOTOR_SPIN_UP_MS = 25L

    fun keyTap(view: View, force: Boolean = false) = perform(view, HapticFeedbackConstants.KEYBOARD_TAP, force)

    fun longPress(view: View, force: Boolean = false) = perform(view, HapticFeedbackConstants.LONG_PRESS, force)

    fun contextClick(view: View, force: Boolean = false) = perform(view, HapticFeedbackConstants.CONTEXT_CLICK, force)

    /** Buzzes for [type] at the strength chosen in the settings (nothing when Vibrations is Off). */
    fun vibrate(context: Context, type: Int) = play(context, context.vibrations, type)

    /** Buzzes at a given strength; the settings screen uses it to let the user feel each one. */
    fun play(context: Context, level: Vibrations, type: Int = HapticFeedbackConstants.KEYBOARD_TAP) {
        if (level == Vibrations.Off) return
        // The system "touch vibration" switch is honoured like the built-in key haptic does.
        if (Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 0) return
        val vibrator = vibratorOf(context) ?: return
        if (!vibrator.hasVibrator()) return
        // A long press and a popup change are a step firmer / lighter than a plain tap.
        val step = when (type) {
            HapticFeedbackConstants.LONG_PRESS -> 1
            HapticFeedbackConstants.CONTEXT_CLICK -> -1
            else -> 0
        }
        val strength = (level.ordinal - 1 + step).coerceIn(0, 2)
        val effect = effectFor(vibrator, strength) ?: return
        if (Build.VERSION.SDK_INT >= 33) vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        else vibrator.vibrate(effect)
    }

    // The phone's own tick / click / heavy click where there are such effects, a short pulse of growing strength otherwise.
    private fun effectFor(vibrator: Vibrator, strength: Int): VibrationEffect? {
        // The system tick is a good effect on a proper haptic motor (one that reports primitives) but only a faint fallback on a plain one
        // (a POCO X3 gave nothing you could feel), so there the lightest level is a short pulse of set strength.
        if (strength == 0 && vibrator.hasAmplitudeControl() && !hasPrimitives(vibrator)) return VibrationEffect.createOneShot(22L, 120)
        if (Build.VERSION.SDK_INT >= 29) {
            return VibrationEffect.createPredefined(
                when (strength) { 0 -> VibrationEffect.EFFECT_TICK; 1 -> VibrationEffect.EFFECT_CLICK; else -> VibrationEffect.EFFECT_HEAVY_CLICK }
            )
        }
        val (ms, amplitude) = when (strength) { 0 -> 8L to 60; 1 -> 12L to 130; else -> 16L to 220 }
        return if (vibrator.hasAmplitudeControl()) VibrationEffect.createOneShot(ms, amplitude)
        else VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)
    }

    private fun hasPrimitives(vibrator: Vibrator): Boolean =
        Build.VERSION.SDK_INT >= 30 && vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)

    @Suppress("DEPRECATION")
    private fun vibratorOf(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
}
