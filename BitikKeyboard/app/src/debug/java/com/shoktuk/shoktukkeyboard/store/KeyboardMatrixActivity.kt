package com.shoktuk.shoktukkeyboard.store

import LocalizationManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardHeightSetting
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** A context that looks like another device: its own font scale, density and screen width (the keyboard reads all three from it). */
private class DeviceContext(base: Context, fontScale: Float, dpi: Int, widthPx: Int) : ContextWrapper(base) {
    private val res: Resources = base.createConfigurationContext(
        Configuration(base.resources.configuration).apply {
            this.fontScale = fontScale
            densityDpi = dpi
            screenWidthDp = widthPx * 160 / dpi
        }
    ).resources.also { it.displayMetrics.widthPixels = widthPx }
    override fun getResources(): Resources = res
}

/**
 * TEMPORARY debug screen: the REAL keyboard for all four layouts (Bitik, Latin, Cyrillic, Arabic) with a word typed, under
 * sliders for the things that make devices differ: font scale, screen density, screen width and the keyboard's own height setting.
 * Let go of a slider to draw them again. Debug builds only. `am start -n <pkg>/.store.KeyboardMatrixActivity`.
 */
class KeyboardMatrixActivity : ComponentActivity() {
    private var fontScale = 1.0f
    private var dpi = 420
    private var widthDp = 411
    private var heightSetting = 100
    private var closeUp = true
    private var rev = 0
    private var job: Job? = null
    private lateinit var column: LinearLayout
    private lateinit var status: TextView
    private val syncs = ArrayList<() -> Unit>()

    private val words = listOf(
        WritingSystem.Bitik to "𐰴𐰍𐰢",
        WritingSystem.Latin to "uşunda",
        WritingSystem.Kiril to "Жазуу",
        WritingSystem.Arab to "شوقتۇق",
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StorePrefsGuard.begin(applicationContext)
        LocalizationManager.init(applicationContext)
        com.whl.quickjs.android.QuickJSLoader.init()
        heightSetting = applicationContext.keyboardHeightSetting

        val dp = resources.displayMetrics.density
        fun label(t: String) = TextView(this).apply { text = t; setTextColor(Color.LTGRAY); textSize = 11f }
        fun slider(name: String, min: Int, max: Int, get: () -> Int, set: (Int) -> Unit, show: (Int) -> String): LinearLayout {
            val value = TextView(this).apply { setTextColor(Color.WHITE); textSize = 12f; minWidth = (92 * dp).toInt(); gravity = android.view.Gravity.END }
            val bar = SeekBar(this).apply {
                this.max = max - min
                progress = get() - min
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) { value.text = show(p + min); if (fromUser) set(p + min) }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) { render() }
                })
            }
            value.text = show(get())
            syncs += { bar.progress = get() - min; value.text = show(get()) }
            return LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL
                addView(label(name).apply { minWidth = (74 * dp).toInt() })
                addView(bar, LinearLayout.LayoutParams(0, -2, 1f))
                addView(value)
            }
        }
        fun preset(name: String, fs: Float, d: Int, w: Int, h: Int) = Button(this).apply {
            text = name; textSize = 10f; isAllCaps = false; minWidth = 0; minimumWidth = 0
            setPadding((8 * dp).toInt(), 0, (8 * dp).toInt(), 0)
            setOnClickListener { fontScale = fs; dpi = d; widthDp = w; heightSetting = h; syncs.forEach { it() }; render() }
        }

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1c1c1c"))
            setPadding((10 * dp).toInt(), (24 * dp).toInt(), (10 * dp).toInt(), (6 * dp).toInt())
            addView(slider("Font scale", 70, 220, { (fontScale * 100).toInt() }, { fontScale = it / 100f }, { "%.2f×".format(it / 100f) }))
            addView(slider("Density", 200, 640, { dpi }, { dpi = it }, { "$it dpi" }))
            addView(slider("Width", 240, 900, { widthDp }, { widthDp = it }, { "$it dp" }))
            addView(slider("Key height", 40, 200, { heightSetting }, { heightSetting = it }, { "$it" }))
            addView(LinearLayout(this@KeyboardMatrixActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(preset("Phone", 1f, 420, 411, 100)); addView(preset("Small", 1f, 320, 360, 100)); addView(preset("Big font", 2f, 420, 411, 100))
                addView(preset("Dense", 1f, 560, 411, 100)); addView(preset("Tablet", 1f, 320, 800, 100)); addView(preset("Short", 1f, 420, 411, 50))
            })
            addView(Switch(this@KeyboardMatrixActivity).apply {
                text = "Top bar close-up"; setTextColor(Color.LTGRAY); isChecked = closeUp
                setOnCheckedChangeListener { _, on -> closeUp = on; render() }
            })
            status = label("")
            addView(status)
        }
        column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#101010")) }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(controls)
            addView(ScrollView(this@KeyboardMatrixActivity).apply { addView(column) }, LinearLayout.LayoutParams(-1, 0, 1f))
        })
        render()
    }

    private fun render() {
        job?.cancel()
        val shownRev = ++rev
        job = MainScope().launch {
            status.text = "drawing…"
            column.removeAllViews()
            applicationContext.keyboardHeightSetting = heightSetting
            val widthPx = widthDp * dpi / 160
            val device = DeviceContext(this@KeyboardMatrixActivity, fontScale, dpi, widthPx)
            for ((alphabet, word) in words) {
                val image = StoreKeyboardSnapshotter.snapshot(device, StoreKeyboardConfig(alphabet, typed = word, rev = shownRev))
                if (shownRev != rev) return@launch
                column.addView(TextView(this@KeyboardMatrixActivity).apply { text = "${alphabet.id}   ${widthDp}dp @ $dpi dpi, font ${"%.2f".format(fontScale)}"; setTextColor(Color.LTGRAY); textSize = 10f })
                if (image == null) {
                    column.addView(TextView(this@KeyboardMatrixActivity).apply { text = "FAILED: ${StoreKeyboardSnapshotter.lastError}"; setTextColor(Color.RED) })
                    continue
                }
                var bitmap = image.bitmap.asAndroidBitmap()
                if (closeUp) bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, (bitmap.height * 0.3f).toInt())
                column.addView(ImageView(this@KeyboardMatrixActivity).apply { setImageBitmap(bitmap); adjustViewBounds = true })
            }
            status.text = "${widthDp}dp wide = ${widthPx}px at $dpi dpi, font ${"%.2f".format(fontScale)}, key height $heightSetting"
        }
    }

    override fun onStop() {
        super.onStop()
        StorePrefsGuard.restore(applicationContext)
    }
}
