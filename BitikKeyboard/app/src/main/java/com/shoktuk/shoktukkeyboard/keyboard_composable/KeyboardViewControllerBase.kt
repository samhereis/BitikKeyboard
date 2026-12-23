package com.shoktuk.shoktukkeyboard.keyboard

import JSTranscriber
import JSTranscriber_Alphabet
import KeyboardViewLifecycleOwner
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.TextStyle
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import com.shoktuk.shoktukkeyboard.project.data.AJ_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.ANG_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.AS_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.Arabic_Status
import com.shoktuk.shoktukkeyboard.project.data.BitikDialect
import com.shoktuk.shoktukkeyboard.project.data.BitikVariant
import com.shoktuk.shoktukkeyboard.project.data.EB_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.EK_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.EN_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.ESH_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.Kirilisa_Status
import com.shoktuk.shoktukkeyboard.project.data.Latin_Status
import com.shoktuk.shoktukkeyboard.project.data.Latin_Variant
import com.shoktuk.shoktukkeyboard.project.data.LetterTranscription
import com.shoktuk.shoktukkeyboard.project.data.NavBarPaddingSolution
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.ajVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.angVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.arabicStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.mongolStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.asVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bitikDialect
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bottomOffset
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.ebVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.ekVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.enVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.eshVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.kirilisaStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.letterTranscription
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.navBarPaddingSolution
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.suggestionsEnabled
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.textTranscription
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.wordSeparator
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.writingSystem
import com.shoktuk.shoktukkeyboard.project.data.TextTranscription
import com.shoktuk.shoktukkeyboard.project.data.WordSeparator
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import com.shoktuk.shoktukkeyboard.keyboard.core.AutoCaps
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyPressHandler
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyboardHost
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyboardRuntime
import com.shoktuk.shoktukkeyboard.keyboard.core.LayoutChoice
import com.shoktuk.shoktukkeyboard.keyboard.core.TypingRules
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager
import com.shoktuk.shoktukkeyboard.ui.theme.ShoktukKeyboardTheme

open class KeyboardViewControllerBase : InputMethodService(), KeyboardHost {
    companion object {
        private const val TEXT_CACHE_CHARS = 100
        private const val TEXT_CACHE_MS = 600L
        /** How long after one of its own key edits the keyboard treats the next "selection changed" report as that edit's echo. */
        private const val ECHO_MS = 500L
        private lateinit var _context: KeyboardViewControllerBase
        var context: KeyboardViewControllerBase
            get() = _context
            set(value) { _context = value; KeyboardRuntime.context = value }

        var keyboardRowModel = KeyboardRowsModel()

        var current_bitikVariant: BitikVariant = BitikVariant.Modern
        var current_bitikDialect: BitikDialect = BitikDialect.Altay
        var current_writingSystem: WritingSystem
            get() = KeyboardRuntime.writingSystem
            set(value) { KeyboardRuntime.writingSystem = value }
        var current_letterTranscription: LetterTranscription = LetterTranscription.On
        var current_textTranscription: TextTranscription = TextTranscription.On

        val isDarkTheme = mutableStateOf(false)

        /** Shift state, owned here (not by the view) so auto-capitalization and the key handler can drive it. */
        val isCapsState = mutableStateOf(false)
        /** The tablet's caps lock key: shift stays on while it is set. */
        val capsLockState = mutableStateOf(false)

        val writingSystemState = mutableStateOf(WritingSystem.Bitik)
        val keyboardModeState = mutableStateOf(KeyboardState.Main)
        val alphabetLabelState = mutableStateOf("𐰌")
        val isAutoWriteBitikMode = mutableStateOf(false)

        /** The Bitik keyboard's own switch: replace each finished Bitik word with its Latin / Cyrillic reading. */
        val isAutoReadBitikMode = mutableStateOf(false)

        /** The switch of the keyboard in use (the top-row button): Auto Bitik on the alphabets, auto reading on the Bitik keyboard. */
        val isAutoBitikActive: Boolean
            get() = if (current_writingSystem == WritingSystem.Bitik) isAutoReadBitikMode.value else isAutoWriteBitikMode.value
        val alphabetTranscriptionState = mutableStateOf("")
        val transcriptionState = mutableStateOf("" to "")

        // Current editor IME action (Search/Go/Next/…) so the Enter key can adapt its icon.
        val imeActionState = mutableStateOf(EditorInfo.IME_ACTION_UNSPECIFIED)

        // Bumped on every reloadKeyboard() so the keys subtree is fully rebuilt
        // (discarding any stale per-key state) when the alphabet/layout changes.
        val reloadGenerationState = mutableStateOf(0)

        var keyboardMode: KeyboardState
            get() = keyboardModeState.value
            set(value) {
                keyboardModeState.value = value
            }

        val showTextTranscription: Boolean get() = current_textTranscription == TextTranscription.On
        var fontScale: TextStyle = KeyboardStyle.buttonFont

        var bottomPadding: Int? = null

        /** The height of one key row in px, the same setting (and cap) the old keyboard uses; Compose reads it to size the keys. */
        val keyHeightPx = mutableStateOf(0)

        /** Bumped after every typed key; the suggestion strip refreshes on it. */
        val suggestionTick = mutableStateOf(0)
        fun refreshKeyHeight() { keyHeightPx.value = com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.getButtonHeight() }
        val bottomPaddingState = mutableStateOf(0)
        /** How the Compose top bar hears that the suggestion strips are empty or not (installed into the shared strips while this keyboard is the active one). */
        var alphabetHook: ((Boolean) -> Unit)? = null
        var stripHook: ((Boolean) -> Unit)? = null
        var maxRowElementsCount: Double = 10.5
        var autoDisableShift: Boolean = false
    }

    private val keyboardViewLifecycleOwner = KeyboardViewLifecycleOwner()
    private var jsTranscriber: JSTranscriber? = null
    private val autoCaps = AutoCaps(this)
    fun refreshAutoCaps() = autoCaps.refresh()
    private var composeView: View? = null

    // --- KeyboardHost: what the shared typing logic (keyboard/core) needs from this service ---
    override val ctx: Context get() = this
    override val inputConnection: InputConnection? get() = currentInputConnection

    // Every read of the text before the cursor waits for the app that owns the field (a few ms, much more while that app is busy), and one key
    // used to make five of them. One read, up to 100 characters, is kept and shared until the text changes (or [TEXT_CACHE_MS] pass).
    private var beforeCache: String? = null
    private var beforeCacheAt = 0L
    private var ownEditAt = 0L

    override fun textBefore(n: Int): String? {
        val now = SystemClock.uptimeMillis()
        val cached = beforeCache
        if (cached != null && n <= TEXT_CACHE_CHARS && now - beforeCacheAt < TEXT_CACHE_MS) return cached.takeLast(n)
        if (n > TEXT_CACHE_CHARS) return currentInputConnection?.getTextBeforeCursor(n, 0)?.toString()
        val read = currentInputConnection?.getTextBeforeCursor(TEXT_CACHE_CHARS, 0)?.toString()
        beforeCache = read
        beforeCacheAt = now
        return read?.takeLast(n)
    }

    private fun forgetTextBefore() { beforeCache = null }
    override val currentWritingSystem: WritingSystem get() = current_writingSystem
    override var isCaps: Boolean
        get() = isCapsState.value
        // Auto-capitalization must not end a caps lock.
        set(value) { if (value || !capsLockState.value) isCapsState.value = value }
    override val isLettersPage: Boolean get() = keyboardMode == KeyboardState.Main
    override val autoWriteBitik: Boolean get() = isAutoWriteBitikMode.value
    override val autoReadBitik: Boolean get() = isAutoReadBitikMode.value
    override val bitikTranscriber: JSTranscriber? get() = jsTranscriber
    override val isDeleteHeld: Boolean get() = MyKeyboardService.deleteHeld
    // Compose keys play their own sound and tap (rememberKeyFeedback), so the handler must not do it twice.
    override fun feedbackView(): View? = null
    // State driven: the keys read isCapsState, nothing to redraw by hand.
    override fun applyKeyboard() {}
    private var jsTranscriber_Alphabet: JSTranscriber_Alphabet? = null

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onEvaluateInputViewShown(): Boolean {
        super.onEvaluateInputViewShown()
        return true
    }

    override fun onShowInputRequested(flags: Int, configChange: Boolean): Boolean = true

    override fun onWindowShown() {
        super.onWindowShown()
        context = this
        keyboardViewLifecycleOwner.onResume()
        isAutoWriteBitikMode.value = false
        isAutoReadBitikMode.value = false
        bottomPadding = null
        updateDarkTheme()
        reloadKeyboard()
        autoCaps.reset()
        capsLockState.value = false
        isCapsState.value = false
        autoCaps.refresh()
        onSettingChanged.addListener { refreshKeyHeight(); reloadKeyboard() }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        updateDarkTheme()
    }

    private fun updateDarkTheme() {
        isDarkTheme.value = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        // The system draws its hide and switch-keyboard buttons under the keyboard: dark ones on the light theme.
        window?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightNavigationBars = !isDarkTheme.value }
    }

    override fun onCreate() {
        super.onCreate()
        context = this
        SettingsManager.migrateKeyboardHeight(this)
        LocalizationManager.init(applicationContext)
        runCatching { com.whl.quickjs.android.QuickJSLoader.init() }
        keyboardViewLifecycleOwner.onCreate()
        com.shoktuk.shoktukkeyboard.bench.TypingBench.install(this) { ic, ch -> handleKeyPress(ch, ic, this) }
    }

    /** For the debug store tool, which builds the service by hand with no window: starts its lifecycle and ties [root] to it. */
    fun attachLifecycleTo(root: View) {
        keyboardViewLifecycleOwner.onCreate()
        keyboardViewLifecycleOwner.onResume()
        keyboardViewLifecycleOwner.attachToDecorView(root)
    }

    /** The end of [attachLifecycleTo]. */
    fun detachLifecycle() {
        keyboardViewLifecycleOwner.onPause()
        keyboardViewLifecycleOwner.onDestroy()
    }

    override fun onCreateInputView(): View {
        context = this
        refreshKeyHeight()
        val composeView = ComposeView(this).apply {
            setContent {
                ShoktukKeyboardTheme(darkTheme = isDarkTheme.value) {
                    StandardKeyboardView(rowsModel = keyboardRowModel, onKeyPress = { key ->
                        currentInputConnection?.let { ic ->
                            handleKeyPress(key, ic, this@KeyboardViewControllerBase)
                        }
                        com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("updateTranscription") { updateTranscription() }
                    }, onAlphabetChange = { onAlphabetChange() }, onModeChange = { mode -> keyboardMode = mode })
                }
            }
        }
        this.composeView = composeView
        applyInsetsNowAndOnChange(composeView)
        window?.window?.decorView?.let { keyboardViewLifecycleOwner.attachToDecorView(it) }
        return composeView
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // The suggestion strips are shared singletons: take their hooks back from the old keyboard (same process).
        alphabetHook?.let { AlphabetTopRow.onButtonsVisible = it }
        stripHook?.let { BitikSuggestionStrip.onEmptyChanged = it }
        refreshKeyHeight()
        imeActionState.value = com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.enterAction(info?.imeOptions ?: 0)
        TypingRules.fieldAllowsSuggestions = TypingRules.allowsSuggestions(info)
        forgetTextBefore()
        ownEditAt = 0L
        autoCaps.reset()
        autoCaps.refresh()
        updateTranscription()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        // The report that follows one of our own key edits changes nothing the key handler has not already worked out (it ran the auto-capital
        // and the transcription right after the edit): skipped, it saves four more waits on the field's app per key. Any other change refreshes.
        val echo = ownEditAt != 0L && SystemClock.uptimeMillis() - ownEditAt < ECHO_MS
        if (echo) { ownEditAt = 0L; return }
        forgetTextBefore()
        com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("onUpdateSelection") { updateTranscription(); autoCaps.refresh() }
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        keyboardViewLifecycleOwner.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        jsTranscriber?.close()
        jsTranscriber = null
        try {
            jsTranscriber_Alphabet?.close()
        } catch (_: Exception) {
        }
        jsTranscriber_Alphabet = null
        com.shoktuk.shoktukkeyboard.bench.TypingBench.uninstall(this)
        keyboardViewLifecycleOwner.onDestroy()
    }

    fun reloadKeyboard() {
        val ctx = context
        current_bitikVariant = ctx.keyboardVariant
        current_bitikDialect = ctx.bitikDialect
        current_writingSystem = ctx.writingSystem
        current_letterTranscription = ctx.letterTranscription
        current_textTranscription = ctx.textTranscription

        writingSystemState.value = current_writingSystem
        autoDisableShift = current_writingSystem != WritingSystem.Bitik

        // The old keyboard's rule: a key is the screen width over the most keys a row holds (the layout may say otherwise); Compose keys carry 1.25 keys' worth of spacing on top.
        maxRowElementsCount = (LayoutChoice.resolve(ctx, current_writingSystem).maxButtonsInRow
            ?: if (current_writingSystem == WritingSystem.Kiril || current_writingSystem == WritingSystem.Arab) 11 else 10) + 1.25

        updateAlphabetLabel()

        val language = getLanguage()
        val layout = try {
            KeyboardLayoutLoader.loadKeyboardLayout(ctx, KeyboardMode.Main, language)
        } catch (_: Exception) {
            return
        }

        keyboardRowModel.row1.clear()
        keyboardRowModel.row2.clear()
        keyboardRowModel.row3.clear()

        layout.rows.getOrNull(0)?.filter { it.name != "Shift" && it.name != "Del" && it.name != "kgKey" }?.map { processKey(keyEntryToKeyboardKey(it)) }?.let { keyboardRowModel.row1.addAll(it) }

        layout.rows.getOrNull(1)?.filter { it.name != "Shift" && it.name != "Del" && it.name != "kgKey" }?.map { processKey(keyEntryToKeyboardKey(it)) }?.let { keyboardRowModel.row2.addAll(it) }

        layout.rows.getOrNull(2)?.filter { it.name != "Shift" && it.name != "Del" && it.name != "kgKey" }?.map { processKey(keyEntryToKeyboardKey(it)) }?.let { keyboardRowModel.row3.addAll(it) }

        reloadGenerationState.value = reloadGenerationState.value + 1
    }

    private fun updateAlphabetLabel() {
        val ctx = context
        alphabetLabelState.value = when {
            ctx.latinStatus == Latin_Status.Off && ctx.kirilisaStatus == Kirilisa_Status.Off && ctx.arabicStatus == Arabic_Status.Off && ctx.mongolStatus == com.shoktuk.shoktukkeyboard.project.data.Mongol_Status.Off -> "😎"
            ctx.writingSystem == WritingSystem.Latin -> "А"
            ctx.writingSystem == WritingSystem.Kiril -> "ж"
            ctx.writingSystem == WritingSystem.Arab -> "س"
            ctx.writingSystem == WritingSystem.Mongol -> "ᠮ"
            else -> "𐰌"
        }
    }

    fun switchAlphabetTo(system: WritingSystem) {
        if (system !in LayoutChoice.availableWritingSystems(context)) return
        context.writingSystem = system
        keyboardMode = KeyboardState.Main
        resetShiftForNewAlphabet()
        reloadKeyboard()
    }

    /** A shift left on in one alphabet must not carry into the next (Bitik, for one, has no auto-capital: shift there picks the front-vowel keys). */
    private fun resetShiftForNewAlphabet() {
        autoCaps.reset()
        capsLockState.value = false
        isCapsState.value = false
    }

    fun onAlphabetChange() {
        val ctx = context
        if (ctx.latinStatus == Latin_Status.Off && ctx.kirilisaStatus == Kirilisa_Status.Off && ctx.arabicStatus == Arabic_Status.Off) {
            ctx.writingSystem = WritingSystem.Bitik
            keyboardMode = KeyboardState.Main
        } else {
            val available = LayoutChoice.availableWritingSystems(ctx)

            var idx = available.indexOf(ctx.writingSystem)
            idx = (idx + 1) % available.size
            ctx.writingSystem = available[idx]
            keyboardMode = KeyboardState.Main
        }
        resetShiftForNewAlphabet()
        reloadKeyboard()
    }

    fun getLanguage(): String = LayoutChoice.resolve(context, current_writingSystem).language

    private fun keyEntryToKeyboardKey(entry: KeyEntry): KeyboardKey = KeyModel.fromEntry(entry)

    private fun processKey(key: KeyboardKey): KeyboardKey = KeyModel.process(key, context, current_writingSystem, current_bitikDialect)

    fun refreshTranscription() = updateTranscription()

    fun toggleAutoBitik() {
        if (current_writingSystem == WritingSystem.Bitik) isAutoReadBitikMode.value = !isAutoReadBitikMode.value
        else isAutoWriteBitikMode.value = !isAutoWriteBitikMode.value
        updateTranscription()
    }

    fun switcherLabel(system: WritingSystem): String = when (system) {
        WritingSystem.Bitik -> "𐰌𐰄𐱆𐰚"
        WritingSystem.Latin -> "Latin"
        WritingSystem.Kiril -> "Кирил"
        WritingSystem.Arab -> "العربية"
        WritingSystem.Mongol -> "\u182A\u1822\u1834\u1822\u182D"
    }

    fun replaceWithBitikTranscription() {
        val ic = currentInputConnection ?: return
        val rawText = ic.getTextBeforeCursor(100, 0)?.toString().orEmpty()
        val extraSeparators = "·.,⸮⹁:;!?()[]{}\"'"
        val regex = "[^\\p{L}${Regex.escape(extraSeparators)}]+".toRegex()
        val lastWord = rawText.split(regex).lastOrNull().orEmpty()
        val transcribed = alphabetTranscriptionState.value
        if (lastWord.isNotEmpty() && transcribed.isNotEmpty()) {
            ic.deleteSurroundingText(lastWord.length, 0)
            ic.commitText(transcribed, 1)
            alphabetTranscriptionState.value = ""
        }
    }

    fun moveCursor(delta: Int) {
        val ic = currentInputConnection ?: return
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0) ?: return
        val cur = extracted.selectionEnd
        val newPos = (cur + delta).coerceIn(0, extracted.text?.length ?: 0)
        ic.setSelection(newPos, newPos)
    }

    /** The alphabet transcriber the suggestion strip of the Latin / Cyrillic / Arabic keyboards uses. */
    val alphabetTranscriber: JSTranscriber_Alphabet
        get() = jsTranscriber_Alphabet ?: JSTranscriber_Alphabet(this).also { jsTranscriber_Alphabet = it }

    private fun updateTranscription() {
        com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("tick") { suggestionTick.value++ }
        updateTranscriptionInner()
    }

    private fun updateTranscriptionInner() {
        if (current_writingSystem != WritingSystem.Bitik) {
            com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("alpha.total") { updateAlphabetTranscription() }
            com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("alpha.bitikState") { transcriptionState.value = "" to "" }
            return
        }

        // The suggestion strip reads the same typed word, so it is worked out also while the text read-out is off.
        if (!showTextTranscription && !context.suggestionsEnabled(WritingSystem.Bitik)) {
            transcriptionState.value = "" to ""
            return
        }

        val ic = currentInputConnection ?: run {
            transcriptionState.value = "" to ""
            return
        }

        try {
            val extraSeparators = "·.,⸮⹁:;!?()[]{}\"'"
            val rawText = textBefore(100).orEmpty()
            val regex = "[^\\p{L}${Regex.escape(extraSeparators)}]+".toRegex()
            var lastWord = rawText.split(regex).lastOrNull().orEmpty()
            lastWord = TranscriptionProccessor().processTranscription_bitik(lastWord, this)

            onKeyPressed.text_Original = rawText
            onKeyPressed.inputText_LastWord = lastWord

            if (lastWord.isEmpty()) {
                onKeyPressed.InputText_Transcribed = ""
                onKeyPressed.InputText_Transcribed_Alt = ""
                transcriptionState.value = "" to ""
                return
            }

            val transcriber = jsTranscriber ?: JSTranscriber(this).also { jsTranscriber = it }
            val primary = transcriber.getTranscription(lastWord)
            val alt = transcriber.getTranscription_Alternative(lastWord)

            if (primary.isEmpty() || primary.any { it.isSurrogate() }) {
                transcriptionState.value = "" to ""
                return
            }

            onKeyPressed.InputText_Transcribed = primary
            onKeyPressed.InputText_Transcribed_Alt = alt

            transcriptionState.value = primary to alt
        } catch (_: Throwable) {
            transcriptionState.value = "" to ""
        }
    }

    private fun updateAlphabetTranscription() {
        val ic = currentInputConnection ?: run {
            alphabetTranscriptionState.value = ""
            return
        }
        try {
            val extraSeparators = "·.,⸮⹁:;!?()[]{}\"'"
            val rawText = com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("alpha.read") { textBefore(100).orEmpty() }
            val lastWord = com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("alpha.regex") {
                val regex = "[^\\p{L}${Regex.escape(extraSeparators)}]+".toRegex()
                rawText.split(regex).lastOrNull().orEmpty()
            }
            if (lastWord.isEmpty()) {
                alphabetTranscriptionState.value = ""
                return
            }
            val transcriber = jsTranscriber_Alphabet ?: JSTranscriber_Alphabet(this).also { jsTranscriber_Alphabet = it }
            val transcribed = com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("alpha.js") { transcriber.getTranscription(lastWord).ifEmpty { lastWord } }
            val processed = com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("alpha.process") { TranscriptionProccessor().processTranscription_alphabet(transcribed, this) }
            com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("alpha.state") { alphabetTranscriptionState.value = processed }
            // The shared key handler (auto writing of Bitik) reads these.
            onKeyPressed.text_Original = rawText
            onKeyPressed.inputText_LastWord = lastWord
            onKeyPressed.InputText_Transcribed = processed
        } catch (_: Throwable) {
            alphabetTranscriptionState.value = ""
        }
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

    /** The space under the keyboard is worked out again (after the resize mode changed the bottom offset). */
    fun recomputeBottomPadding() {
        bottomPadding = null
        (composeView as? ComposeView)?.let { applyInsetsNowAndOnChange(it) }
    }

    private fun applyInsetsNowAndOnChange(view: ComposeView) {
        val solution = context.navBarPaddingSolution

        if (solution == NavBarPaddingSolution.Solution_Auto) {
            view.doOnAttach {
                ViewCompat.requestApplyInsets(it)
                if (bottomPadding == null) bottomPadding = autoNavBarInsetPx(it) + context.bottomOffset
                bottomPaddingState.value = bottomPadding!!
            }
            ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
                if (bottomPadding == null) bottomPadding = autoNavBarInsetPx(view) + context.bottomOffset
                bottomPaddingState.value = bottomPadding!!
                insets
            }
            return
        }

        if (solution == NavBarPaddingSolution.Solution_Enable_Off) {
            bottomPaddingState.value = context.bottomOffset
        } else {
            view.doOnAttach {
                ViewCompat.requestApplyInsets(it)
                if (solution == NavBarPaddingSolution.Solution_Enable_2) {
                    val rootInsets = ViewCompat.getRootWindowInsets(it) ?: return@doOnAttach
                    val nav = rootInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
                    if (bottomPadding == null) bottomPadding = nav.bottom + context.bottomOffset
                    bottomPaddingState.value = bottomPadding!!
                }
            }

            if (solution == NavBarPaddingSolution.Solution_Enable_1) {
                ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
                    val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
                    if (bottomPadding == null) bottomPadding = nav.bottom + context.bottomOffset
                    bottomPaddingState.value = bottomPadding!!
                    insets
                }
            }
        }
    }

    fun handleKeyPress(key: String, ic: InputConnection, service: InputMethodService) {
        ownEditAt = SystemClock.uptimeMillis()
        run {
            when (key) {
                "language" -> {
                    try {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                            service.switchToNextInputMethod(false)
                        } else {
                            val imm = service.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                            imm.showInputMethodPicker()
                        }
                    } catch (ex: Throwable) {
                        print(ex)
                    }
                }

                "delete" -> { KeyPressHandler.performDelete(ic); forgetTextBefore() }

                "\n", "Return" -> {
                    val action = com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.enterAction(currentInputEditorInfo?.imeOptions ?: 0)
                    if (com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.isEditorAction(action)) ic.performEditorAction(action)
                    else ic.commitText("\n", 1)
                    forgetTextBefore()
                }

                else -> {
                    // Everything that is text goes through the same handler as the old keyboard (smart punctuation, auto writing, learning).
                    // Compose keys mark a system key with a "sys" prefix; the shared handler takes the plain text plus a flag (what the old keyboard sends).
                    com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("handle") { KeyPressHandler.handle(this, ic, key.removePrefix("sys"), isSystemKey = key.startsWith("sys")) }
                    forgetTextBefore()  // the text just changed: the next read (auto-capital, then the transcription) is fresh and then shared
                    com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("autoCaps") { autoCaps.refresh() }
                }
            }
        }

    }
}
