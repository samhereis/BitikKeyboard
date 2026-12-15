package com.shoktuk.shoktukkeyboard.keyboard

import Haptics
import JSTranscriber
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.view.HapticFeedbackConstants
import KeyboardViewLifecycleOwner
import LocalizationManager
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import com.shoktuk.shoktukkeyboard.bench.TypingBench
import com.shoktuk.shoktukkeyboard.emoji.EmojisData
import com.shoktuk.shoktukkeyboard.keyboard.core.AutoCaps
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyPressHandler
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyboardRuntime
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyboardHost
import com.shoktuk.shoktukkeyboard.keyboard.core.LayoutChoice
import com.shoktuk.shoktukkeyboard.keyboard.core.TypingRules
import com.shoktuk.shoktukkeyboard.emoji.EmojisViewBuilder
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.InputText_Transcribed
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.inputText_LastWord
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.text_Original
import com.shoktuk.shoktukkeyboard.project.data.Arabic_Status
import com.shoktuk.shoktukkeyboard.project.data.Arabic_Variant
import com.shoktuk.shoktukkeyboard.project.data.BitikDialect
import com.shoktuk.shoktukkeyboard.project.data.BitikVariant
import com.shoktuk.shoktukkeyboard.project.data.Kirilisa_Status
import com.shoktuk.shoktukkeyboard.project.data.Mongol_Status
import com.shoktuk.shoktukkeyboard.project.data.Mongol_Variant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.mongolStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.mongolVariant
import com.shoktuk.shoktukkeyboard.project.data.Latin_Status
import com.shoktuk.shoktukkeyboard.project.data.Latin_Variant
import com.shoktuk.shoktukkeyboard.project.data.LetterTranscription
import com.shoktuk.shoktukkeyboard.project.data.NavBarPaddingSolution
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.arabicStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.arabicVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.autoCapitalize
import com.shoktuk.shoktukkeyboard.project.data.BitikTranscriptionAlphabets
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bitikDialect
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bitikTranscriptionAlphabets
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bottomOffset
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager
import com.shoktuk.shoktukkeyboard.project.data.ResizeSync
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardHeight
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.kirilisaStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.letterTranscription
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.navBarPaddingSolution
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.textTranscription
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.wordSeparator
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.writingSystem
import com.shoktuk.shoktukkeyboard.project.data.TextTranscription
import com.shoktuk.shoktukkeyboard.project.data.WordSeparator
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme
import com.whl.quickjs.android.QuickJSLoader

open class MyKeyboardService : InputMethodService(), KeyboardHost {
    companion object {
        private lateinit var _context: MyKeyboardService
        var context: MyKeyboardService
            get() = _context
            set(value) { _context = value; KeyboardRuntime.context = value }

        var current_bitikVariant: BitikVariant = BitikVariant.Modern
        var current_bitikDialect: BitikDialect = BitikDialect.Altay
        var current_writingSystem: WritingSystem
            get() = KeyboardRuntime.writingSystem
            set(value) { KeyboardRuntime.writingSystem = value }
        var current_letterTranscription: LetterTranscription = LetterTranscription.On
        var current_textTranscription: TextTranscription = TextTranscription.On

        var keyboardMode: KeyboardMode = KeyboardMode.Main

        var isCaps: Boolean = false
        var isAutoWriteBitikMode: Boolean = false
        /** The Bitik keyboard's own switch: replace each finished Bitik word with its Latin / Cyrillic reading. */
        var isAutoReadBitikMode: Boolean = false
        /** The switch of the keyboard in use (the top-row button): Auto Bitik on the alphabets, auto reading on the Bitik keyboard. */
        var isAutoBitik: Boolean
            get() = if (current_writingSystem == WritingSystem.Bitik) isAutoReadBitikMode else isAutoWriteBitikMode
            set(value) { if (current_writingSystem == WritingSystem.Bitik) isAutoReadBitikMode = value else isAutoWriteBitikMode = value }

        /** Whether suggestions may show / be learned in the current field (the rule itself lives in [TypingRules]). */
        val fieldAllowsSuggestions: Boolean get() = TypingRules.fieldAllowsSuggestions
        fun canSuggest(): Boolean = TypingRules.canSuggest()

        /** True while backspace is held down. */
        @JvmStatic var deleteHeldAt = 0L
        /** Backspace counts as held only while it keeps ticking, so a lost key-up can never leave auto-capital switched off. */
        @JvmStatic var deleteHeld: Boolean = false
            get() = field && android.os.SystemClock.uptimeMillis() - deleteHeldAt < 700
            set(v) { field = v; if (v) deleteHeldAt = android.os.SystemClock.uptimeMillis() }

        fun wantsCapital(before: String): Boolean = TypingRules.wantsCapital(before)
        fun markAutoSpace(ic: InputConnection?) = TypingRules.markAutoSpace(ic)
        fun safeWordLength(ic: InputConnection, wanted: Int): Int = TypingRules.safeWordLength(ic, wanted)
        fun replaceWord(ic: InputConnection?, typedLength: Int, text: String, autoSpace: Boolean = false) = TypingRules.replaceWord(ic, typedLength, text, autoSpace)
        fun ownsTrailingSpace(before: String): Boolean = TypingRules.ownsTrailingSpace(before)
        fun allowsSuggestions(info: EditorInfo?): Boolean = TypingRules.allowsSuggestions(info)

        val buttonMargin: Int = KeyboardTheme.KEY_MARGIN_DP

        val isTamga: Boolean get() = keyboardMode == KeyboardMode.Main
        val showLetterTranscription: Boolean get() = current_letterTranscription == LetterTranscription.On
        val showTextTranscription: Boolean get() = current_textTranscription == TextTranscription.On

        var bottomPadding: Int? = null
        var maxButtonInOneRow: Int = 10
    }

    private var currentLayout: KeyboardLayout? = null

    val lifecycleOwner = KeyboardViewLifecycleOwner()

    override fun onCreate() {
        super.onCreate()
        SettingsManager.migrateKeyboardHeight(this)
        LocalizationManager.init(applicationContext)
        lifecycleOwner.onCreate()
        lifecycleOwner.onResume()
        TypingBench.install(this) { ic, ch -> handleKeyPress(ic, ch, ch == " " || ch == "." || ch == ",") }
    }

    override fun onDestroy() {
        TypingBench.uninstall(this)
        lifecycleOwner.onDestroy()
        super.onDestroy()
    }

    var root: LinearLayout? = null
    var root_ShiftOn: LinearLayout? = null
    var root_ShiftOff: LinearLayout? = null
    var root_Symbols: LinearLayout? = null
    var root_Emojis: LinearLayout? = null
    var topBar: View? = null
    var topBar_modern: View? = null
    var topBar_old: View? = null
    var topBar_noTR: View? = null
    var container: LinearLayout? = null

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onEvaluateInputViewShown(): Boolean {
        super.onEvaluateInputViewShown()
        return true
    }

    override fun onShowInputRequested(flags: Int, configChange: Boolean): Boolean = true

    private var justCreated = false

    override fun onWindowShown() {
        super.onWindowShown()

        context = this
        isCaps = false
        keyboardMode = KeyboardMode.Main
        MyKeyboardService.bottomPadding = null

        // onCreateInputView has just built it in exactly this state, so only a later show needs a rebuild.
        if (currentLayout != null && !justCreated) {
            reloadKeyboard()
        }
        justCreated = false
        // The resets above wipe whatever onStartInputView decided, so decide again.
        autoCaps.reset()
        refreshAutoCaps()

        onSettingChanged.addListener {
            if (keyboardMode != KeyboardMode.Settings) reloadKeyboard()
        }
    }

    override fun onCreateInputView(): View? {
        context = this
        isCaps = false
        keyboardMode = KeyboardMode.Main
        MyKeyboardService.bottomPadding = null

        reloadKeyboard()
        justCreated = true

        if (root != null) {
            applyInsetsNowAndOnChange(root!!)
        }

        runCatching { QuickJSLoader.init() }
        // The system installs what is returned here with setInputView, which throws if it still sits in an older input frame
        // (the system rebuilds its frame on a configuration change and leaves the old view parked in the previous one).
        val view = inputHost ?: root
        ensureDetached(view)
        return view
    }

    private val autoCaps = AutoCaps(this)

    fun refreshAutoCaps() = autoCaps.refresh()

    // --- KeyboardHost: what the shared typing logic (keyboard/core) needs from this service ---
    override val ctx: android.content.Context get() = this
    override val inputConnection: InputConnection? get() = currentInputConnection
    override val currentWritingSystem: WritingSystem get() = current_writingSystem
    override var isCaps: Boolean
        get() = Companion.isCaps
        set(value) { Companion.isCaps = value }
    override val isLettersPage: Boolean get() = keyboardMode == KeyboardMode.Main
    override val autoWriteBitik: Boolean get() = isAutoWriteBitikMode
    override val autoReadBitik: Boolean get() = isAutoReadBitikMode
    override val bitikTranscriber: JSTranscriber? get() = BitikTopRow.transcriber
    override val isDeleteHeld: Boolean get() = Companion.deleteHeld
    override fun feedbackView(): View? = root

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // The Compose keyboard (same process) may have replaced these hooks: the View top row hides its own buttons itself.
        AlphabetTopRow.onButtonsVisible = { TopRowParts.showSideButtons(it) }
        BitikSuggestionStrip.onEmptyChanged = { TopRowParts.showSideButtons(it) }
        TypingRules.fieldAllowsSuggestions = TypingRules.allowsSuggestions(info)
        autoCaps.reset()
        refreshAutoCaps()
        run {
            val configure = com.shoktuk.shoktukkeyboard.suggestions.WordSuggestionEngine.configurator(this)
            com.shoktuk.shoktukkeyboard.suggestions.SuggestionWorker.idleWork { configure(); com.shoktuk.shoktukkeyboard.suggestions.WordSuggestionEngine.warmNext() }
        }
        TypedEvents.onTypedListener?.invoke()
        onKeyPressed.addListener { ic, key, isSystemKey ->
            TypingBench.noteKey(key)
            TypingBench.measure("key total") { handleKeyPress(ic, key, isSystemKey) }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        KeyboardTheme.invalidateColorCache()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd
        )
        TypingBench.measure("onUpdateSelection") {
            TypedEvents.onTypedListener?.invoke()
            refreshAutoCaps()
        }
    }

    override fun onWindowHidden() {
        MyKeyboardService.bottomPadding = null
        com.shoktuk.shoktukkeyboard.suggestions.LearnedWords.flush()
        super.onWindowHidden()
    }

    override fun applyKeyboard() {
        try { applyKeyboardImpl() } catch (e: Throwable) { android.util.Log.e("MyKeyboardService", "applyKeyboard failed", e) }
    }

    private fun applyKeyboardImpl() {
        context = this

        if (keyboardMode == KeyboardMode.Symbols) {
            root = symbolsRoot()
        } else if (keyboardMode == KeyboardMode.Emojis) {
            root = makeEmojiView()
        } else if (keyboardMode == KeyboardMode.SavedStrings) {
            root = makeSavablesView()
        } else if (keyboardMode == KeyboardMode.Settings) {
            root = makeSettingsView()
        } else if (keyboardMode == KeyboardMode.Resize) {
            root = makeResizeView()
        } else {
            if (isCaps) {
                root = shiftOnRoot()
            } else {
                root = shiftOffRoot()
            }

            if (keyboardMode == KeyboardMode.Main) {
            }
        }

        // Emojis fill the top bar's height with a taller grid, so the keyboard keeps one height.
        if (keyboardMode != KeyboardMode.Settings && keyboardMode != KeyboardMode.SavedStrings && keyboardMode != KeyboardMode.Emojis && keyboardMode != KeyboardMode.Resize) {
            ensureDetached(topBar)
            root?.addView(topBar, 0)
        }

        root?.let {
            if (keyboardMode != KeyboardMode.Resize) applyInsetsNowAndOnChange(it)
            showInputView(it)
        }
    }

    /** Puts the keyboard on screen. The debug store tooling (src/debug/.../store) overrides it to draw the keyboard into a picture. */
    /**
     * The one view the system holds as the keyboard. A shift or layout change used to call setInputView with a new root each
     * time, which makes the IME window re-measure and can make the keyboard vanish or jump for a moment (worst on the first
     * letter, when shift goes off). Now only this host's child changes, so the window keeps its view.
     */
    private var inputHost: FrameLayout? = null
    private var inputHostSet = false

    protected open fun showInputView(view: View) {
        val host = inputHost ?: FrameLayout(this).also { inputHost = it }
        if (host.getChildAt(0) !== view) {
            // The old root keeps nothing of the host: it is detached first so it can go into a later swap.
            host.removeAllViews()
            (view.parent as? ViewGroup)?.removeView(view)
            host.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        if (!inputHostSet) { inputHostSet = true; setInputView(host) }
    }

    private fun ensureDetached(view: View?) {
        val parent = view?.parent as? ViewGroup
        parent?.removeView(view)
    }

    /**
     * Building the keyboard is the one thing whose failure would take the whole keyboard process down (and with it typing in
     * every app), so a failure is logged and the keyboard that is already on screen stays.
     */
    fun reloadKeyboard() = TypingBench.measure("reloadKeyboard") {
        try { reloadKeyboardImpl() } catch (e: Throwable) { android.util.Log.e("MyKeyboardService", "reloadKeyboard failed", e) }
    }

    private fun reloadKeyboardImpl() {
        current_bitikVariant = context.keyboardVariant
        current_bitikDialect = context.bitikDialect
        current_writingSystem = context.writingSystem
        current_letterTranscription = context.letterTranscription
        current_textTranscription = context.textTranscription

        maxButtonInOneRow = 10
        if (current_writingSystem == WritingSystem.Kiril) {
            maxButtonInOneRow = 11
        } else if (current_writingSystem == WritingSystem.Arab) {
            maxButtonInOneRow = 11
        }

        fillRoots()
        applyKeyboard()
    }

    private fun onModeChange(mode: KeyboardMode) {
        keyboardMode = mode
        applyKeyboard()
        // Back from the symbols page (or emojis, settings): the text may now call for a capital again.
        if (mode == KeyboardMode.Main) { autoCaps.reset(); refreshAutoCaps() }
    }

    fun availableWritingSystems(): List<WritingSystem> = LayoutChoice.availableWritingSystems(context)

    fun switchAlphabetTo(system: WritingSystem) {
        if (system == context.writingSystem || system !in availableWritingSystems()) return
        context.writingSystem = system
        keyboardMode = KeyboardMode.Main
        reloadKeyboard()
    }

    fun switchAlphabet(step: Int) {
        val available = availableWritingSystems()
        if (available.size < 2) return
        val current = available.indexOf(context.writingSystem).coerceAtLeast(0)
        context.writingSystem = available[(current + step + available.size) % available.size]
        keyboardMode = KeyboardMode.Main
        reloadKeyboard()
    }

    private fun onAlphabetChange() {
        if (context.latinStatus == Latin_Status.Off && context.kirilisaStatus == Kirilisa_Status.Off && context.arabicStatus == Arabic_Status.Off) {
            context.writingSystem = WritingSystem.Bitik
            keyboardMode = KeyboardMode.Emojis
        } else {
            val availableLanguages = availableWritingSystems()

            var currentLanguageIndex = availableLanguages.indexOf(context.writingSystem)

            currentLanguageIndex++
            if (currentLanguageIndex >= availableLanguages.size) {
                currentLanguageIndex = 0
            }
            context.writingSystem = availableLanguages[currentLanguageIndex]

            keyboardMode = KeyboardMode.Main
        }
        reloadKeyboard()
    }

    private var rootBuildMode = KeyboardMode.Main

    private fun buildLetterRoot(shifted: Boolean): LinearLayout = KeyboardViewBuilder.buildKeyboardView(
        service = this,
        layout = currentLayout!!,
        shifted,
        rootBuildMode,
        maxButtonInOneRow,
        onCapsChange = { isCaps = it; applyKeyboard() },
        onModeChange = { onModeChange(it) })

    fun shiftOnRoot(): LinearLayout = root_ShiftOn ?: buildLetterRoot(true).also { root_ShiftOn = it }

    fun shiftOffRoot(): LinearLayout = root_ShiftOff ?: buildLetterRoot(false).also { root_ShiftOff = it }

    fun symbolsRoot(): LinearLayout = root_Symbols ?: run {
        val savedTranscription = current_letterTranscription
        val savedMode = keyboardMode
        keyboardMode = KeyboardMode.Symbols
        current_letterTranscription = LetterTranscription.On
        try {
            KeyboardViewBuilder.buildKeyboardView(
                service = this,
                layout = KeyboardLayoutLoader.loadKeyboardLayout(this, keyboardMode, getLanguage()),
                false,
                keyboardMode,
                maxKeyCount = 10,
                onCapsChange = { isCaps = it; applyKeyboard() },
                onModeChange = { onModeChange(it) })
        } finally {
            current_letterTranscription = savedTranscription
            keyboardMode = savedMode
        }
    }.also { root_Symbols = it }

    private fun fillRoots() {
        root_Emojis = null  // rebuilt on the next open, so theme and size changes apply
        EmojisViewBuilder.warmUp(EmojisData.defaultCategories())
        currentLayout = KeyboardLayoutLoader.loadKeyboardLayout(this, keyboardMode, getLanguage())
        var systemKeybHeight = (KeyboardTheme.getButtonHeight() / 1.5f).toInt()

        if (MyKeyboardService.current_writingSystem == WritingSystem.Bitik) {
            topBar_old = BitikTopRow.createTopRow(this, systemKeybHeight, current_textTranscription, onModeChange = { onModeChange(it) }, onAlphabetChange = { onAlphabetChange() })
            topBar = topBar_old
        } else {
            // With "transcription to Bitik" off, the alphabets show the saved strings row instead.
            // Latin and Kiril always get the suggestion bar (its Bitik chip hides itself when transcription is off).
            com.shoktuk.shoktukkeyboard.suggestions.SuggestionNeighbours.update(currentLayout!!)
            val suggestions = current_writingSystem == WritingSystem.Latin || current_writingSystem == WritingSystem.Kiril || current_writingSystem == WritingSystem.Arab
            topBar_noTR = if (suggestions || current_writingSystem == WritingSystem.Mongol || context.bitikTranscriptionAlphabets == BitikTranscriptionAlphabets.On) {
                AlphabetTopRow.createTopRow(this, systemKeybHeight, TextTranscription.Off, onModeChange = { onModeChange(it) }, onAlphabetChange = { onAlphabetChange() })
            } else {
                BitikTopRow.createTopRow(this, systemKeybHeight, TextTranscription.Off, onModeChange = { onModeChange(it) }, onAlphabetChange = { onAlphabetChange() })
            }
            topBar = topBar_noTR
        }

        // Each keyboard page is a full view tree that costs ~60 ms to build, so only the one on screen is built now; the
        // others are built the first time they are asked for (see the getters below) and kept until the next reload.
        rootBuildMode = keyboardMode
        root_Symbols = null
        root_ShiftOn = null
        root_ShiftOff = null
        if (isCaps) shiftOnRoot() else shiftOffRoot()

        TypedEvents.onTypedListener?.invoke()
    }

    private fun makeEmojiView(): LinearLayout {
        root_Emojis?.let { return it }
        val topBarHeight = (KeyboardTheme.getButtonHeight() / 1.5f).toInt()
        root_Emojis = EmojisViewBuilder.create(service = this, EmojisData.defaultCategories(), totalHeight = KeyboardTheme.getButtonHeight() * 4 + topBarHeight, onKeyPress = {
            onKeyPressed?.invoke(this.currentInputConnection, it, false)
        }, onABC = {
            keyboardMode = KeyboardMode.Main
            reloadKeyboard()
        }, onBackspace = {
            SystemKeyBuilder.performDelete(context)
        })

        return root_Emojis!!
    }

    private fun makeSettingsView(): LinearLayout {
        val systemKeybHeight = (KeyboardTheme.getButtonHeight() / 1.5f).toInt()
        val height = KeyboardTheme.getButtonHeight() * 4 + systemKeybHeight
        val panel = SettingsPanelBuilder.create(this, height) {
            keyboardMode = KeyboardMode.Main
            reloadKeyboard()
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(panel)
        }
    }

    /** The resize mode: the keyboard without labels and the buttons that change its height and position, see [ResizeOverlayView]. */
    private fun makeResizeView(): LinearLayout {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        // The space under the keyboard without the offset (the navigation bar); the overlay draws that space itself, so this root gets no padding.
        val base = (bottomPadding ?: (autoNavBarInsetPx(box) + this.bottomOffset)) - this.bottomOffset
        lateinit var overlay: ResizeOverlayView
        overlay = ResizeOverlayView(
            this,
            startHeight = this.keyboardHeight,
            startOffset = this.bottomOffset,
            defaultHeight = SettingsManager.DEFAULT_KEYBOARD_HEIGHT,
            defaultOffset = SettingsManager.DEFAULT_BOTTOM_OFFSET,
            basePadding = base,
            onChange = { keyHeight, offset ->
                this.keyboardHeight = keyHeight
                this.bottomOffset = offset
                ResizeSync.tick++  // the sliders in the app follow along
                overlay.layoutParams = overlay.layoutParams.apply { height = overlay.windowHeight() }
            },
            onReleased = { overlay.setLook(captureKeyboardLook()) },
            onDone = {
                bottomPadding = null  // worked out again for the new offset
                keyboardMode = KeyboardMode.Main
                reloadKeyboard()
            })
        overlay.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, overlay.windowHeight())
        overlay.setLook(captureKeyboardLook())
        box.addView(overlay)
        return box
    }

    /**
     * A picture of the real keyboard (top row included) at the current size with every label hidden, the same look the keys take while
     * the cursor is dragged. It is built off screen; null if anything goes wrong, and the resize view then draws plain keys.
     */
    private fun captureKeyboardLook(): android.graphics.Bitmap? {
        val savedMode = keyboardMode
        return try {
            keyboardMode = KeyboardMode.Main  // the Main layout, not the plain one
            fillRoots()
            val keyboard = shiftOffRoot()
            ensureDetached(keyboard)
            ensureDetached(topBar)
            topBar?.let { keyboard.addView(it, 0) }
            val width = resources.displayMetrics.widthPixels
            keyboard.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            keyboard.layout(0, 0, width, keyboard.measuredHeight)
            BottomRowBuilder.setLabelsHidden(keyboard, true)
            val bitmap = android.graphics.Bitmap.createBitmap(width, keyboard.measuredHeight, android.graphics.Bitmap.Config.ARGB_8888)
            keyboard.draw(android.graphics.Canvas(bitmap))
            BottomRowBuilder.setLabelsHidden(keyboard, false)
            topBar?.let { keyboard.removeView(it) }
            bitmap
        } catch (e: Throwable) {
            null
        } finally {
            keyboardMode = savedMode
        }
    }

    private fun makeSavablesView(): LinearLayout {
        val view = SavedStringsViewBuilder.create(service = this, false, keyboardMode, onKeyPress = {
            onKeyPressed?.invoke(this.currentInputConnection, it, false)
        }, onModeChange = {
            keyboardMode = KeyboardMode.Main
            reloadKeyboard()
        })

        return view!!
    }

    // Stable navigation-bar size that ignores current visibility/animation, with a
    // system-resource fallback if insets aren't reported. Used by the Auto solution.
    private fun autoNavBarInsetPx(view: View): Int {
        val decor = window?.window?.decorView ?: view
        val ignoring = ViewCompat.getRootWindowInsets(decor)
            ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
        if (ignoring > 0) return ignoring
        val resId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else 0
    }

    private fun applyInsetsNowAndOnChange(view: View) {
        if (context.navBarPaddingSolution == NavBarPaddingSolution.Solution_Auto) {
            view.doOnAttach {
                if (bottomPadding == null) bottomPadding = autoNavBarInsetPx(it) + context.bottomOffset
                it.setPadding(it.paddingLeft, it.paddingTop, it.paddingRight, bottomPadding!!)
            }
            ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
                if (bottomPadding == null) bottomPadding = autoNavBarInsetPx(v) + context.bottomOffset
                v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, bottomPadding!!)
                insets
            }
            ViewCompat.requestApplyInsets(view)
            return
        }

        if (context.navBarPaddingSolution == NavBarPaddingSolution.Solution_Enable_Off) {
            view.doOnAttach {
                val rootInsets = ViewCompat.getRootWindowInsets(it) ?: return@doOnAttach
                val nav = rootInsets.getInsets(WindowInsetsCompat.Type.navigationBars())

                if (bottomPadding == null) {
                    bottomPadding = context.bottomOffset
                }

                it.setPadding(it.paddingLeft, it.paddingTop, it.paddingRight, bottomPadding!!)
            }

            ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
                if (bottomPadding == null) {
                    bottomPadding = context.bottomOffset
                }

                v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, bottomPadding!!)
                insets
            }
        } else {
            if (context.navBarPaddingSolution == NavBarPaddingSolution.Solution_Enable_1) {
                view.doOnAttach {
                    val rootInsets = ViewCompat.getRootWindowInsets(it) ?: return@doOnAttach
                    val nav = rootInsets.getInsets(WindowInsetsCompat.Type.navigationBars())

                    if (bottomPadding == null) {
                        bottomPadding = nav.bottom + context.bottomOffset
                    }

                    it.setPadding(it.paddingLeft, it.paddingTop, it.paddingRight, bottomPadding!!)
                }
            }

            if (context.navBarPaddingSolution == NavBarPaddingSolution.Solution_Enable_2) {
                ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
                    val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars())

                    if (bottomPadding == null) {
                        bottomPadding = nav.bottom + context.bottomOffset
                    }

                    v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, bottomPadding!!)
                    insets
                }
            }
        }

        ViewCompat.requestApplyInsets(view)
    }

    fun getLanguage(): String {
        val choice = LayoutChoice.resolve(context, current_writingSystem)
        choice.maxButtonsInRow?.let { maxButtonInOneRow = it }
        return choice.language
    }

    val listOfAlwaysSyss: Set<String> = KeyPressHandler.alwaysSystemKeys
    fun handleKeyPress(ic: InputConnection, key: String, isSystemKey: Boolean) {
        KeyPressHandler.handle(this, ic, key, isSystemKey)
        TypingBench.measure("autoCaps") { refreshAutoCaps() }
        // Haptics.perform gates sound (Sounds setting) and vibration (Vibrations setting) independently, so it runs on every key.
        KeyPressHandler.feedback(this)
    }

    /** Replaces the word being typed with [toPasteAfter]. */
    fun replaceText(ic: InputConnection, toPasteAfter: String) = replaceWord(ic, inputText_LastWord.length, toPasteAfter)

    private fun ensureRTLContext(service: InputMethodService): Boolean {
        val inputConnection = service.currentInputConnection ?: return false
        val textBefore = inputConnection.getTextBeforeCursor(1, 0)
        return textBefore.isNullOrEmpty() || textBefore.last() == '\n'
    }
}