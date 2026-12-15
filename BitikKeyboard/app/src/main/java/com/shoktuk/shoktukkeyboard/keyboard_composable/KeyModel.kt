package com.shoktuk.shoktukkeyboard.keyboard
import JSTranscriber
import JSTranscriber_Alphabet
import KeyboardViewLifecycleOwner
import android.content.Context
import android.inputmethodservice.InputMethodService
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

/** What the Compose keyboard shows on a key: the layout's entry (swaps already applied by LayoutSwaps) turned into a [KeyboardKey]. */
object KeyModel {
    fun fromEntry(entry: KeyEntry): KeyboardKey {
        return KeyboardKey(
            name = entry.name,
            lowercase = entry.lowercase,
            lowerCaseRomanization = entry.lowerCaseRomanization?.ifEmpty { null },
            lowerCaseRomanization2 = entry.lowerCaseRomanization_Alt?.ifEmpty { null },
            lowerCaseHold = entry.lowerCaseAlternates?.firstOrNull()?.ifEmpty { null },
            backgroundColorIndexLowercase = entry.buttonType_lowerCase ?: 1,
            backgroundColorIndexLowercaseHold = entry.buttonType_lowerCase ?: 1,
            uppercase = entry.uppercase?.ifEmpty { entry.lowercase } ?: entry.lowercase,
            upperCaseRomanization = entry.upperCaseRomanization?.ifEmpty { null },
            upperCaseRomanization2 = entry.upperCaseRomanization_Alt?.ifEmpty { null },
            upperCaseHold = entry.upperCaseAlternates?.firstOrNull()?.ifEmpty { null },
            backgroundColorIndexUppercase = entry.buttonType_uppercase ?: 1,
            backgroundColorIndexUppercaseHold = entry.buttonType_uppercase ?: 1,
            lowerCaseAlternates = entry.lowerCaseAlternates.orEmpty(),
            upperCaseAlternates = entry.upperCaseAlternates.orEmpty(),
            lowerCaseAlternateHints = entry.lowerCaseAlternateHints.orEmpty(),
            upperCaseAlternateHints = entry.upperCaseAlternateHints.orEmpty()
        )
    }

    fun process(key: KeyboardKey, ctx: Context, current_writingSystem: WritingSystem, current_bitikDialect: BitikDialect): KeyboardKey {

        if (current_writingSystem == WritingSystem.Kiril || current_writingSystem == WritingSystem.Latin) {
            if (key.name == "⸮" || key.name == "?") {
                return key.copy(
                    lowercase = "?", lowerCaseHold = "⸮", lowerCaseRomanization = "⸮", uppercase = "?", upperCaseHold = "⸮", upperCaseRomanization = "⸮"
                )
            }
        }

        if (current_writingSystem != WritingSystem.Bitik) return key

        var result = key

        if (ctx.keyboardVariant != BitikVariant.CLASSIC) {
            if (key.name == "y" && ctx.ajVariant != AJ_Letter_Variant.Ach) {
                return result.copy(lowercase = "𐰗", lowerCaseHold = null)
            }
            if (key.name == "j" && ctx.ajVariant != AJ_Letter_Variant.Ach) {
                return result.copy(lowercase = "𐰖", lowerCaseHold = "𐰳")
            }
        }

        if (key.name == "b" && ctx.ebVariant != EB_Letter_Variant.Default) {
            return result.copy(uppercase = "𐰋", upperCaseHold = "𐰌")
        }
        if (key.name == "n" && ctx.enVariant != EN_Letter_Variant.Default) {
            return result.copy(uppercase = "𐰥", upperCaseHold = "𐰤")
        }

        if (current_bitikDialect == BitikDialect.Altay) {
            if (key.name == "s" && ctx.asVariant == AS_Letter_Variant.Default) {
                return result.copy(lowercase = "𐰽", lowerCaseHold = "𐱂")
            }
            if (key.name == "k" && ctx.ekVariant == EK_Letter_Variant.Second) {
                return result.copy(uppercase = "𐰛", upperCaseHold = "𐰚")
            }
            if (ctx.keyboardVariant != BitikVariant.CLASSIC) {
                if (key.name == "ş" && ctx.eshVariant != ESH_Letter_Variant.Default) {
                    result = result.copy(uppercase = "𐰿", upperCaseHold = "𐱁")
                }
                return result
            }
        }

        if (current_bitikDialect == BitikDialect.Orkon) {
            if (key.name == "ñ" && ctx.angVariant == ANG_Letter_Variant.Off) {
                return result.copy(
                    lowercase = "𐰭", lowerCaseRomanization = "Ñ", lowerCaseRomanization2 = "ң", upperCaseRomanization = "Ñ", upperCaseRomanization2 = "ң"
                )
            }
            if (key.name == "s") return result.copy(lowercase = "𐰽", lowerCaseHold = "𐱂")
            if (key.name == "ş") {
                return result.copy(
                    lowercase = "𐱁",
                    lowerCaseHold = "𐱀",
                    lowerCaseRomanization = "Ş",
                    lowerCaseRomanization2 = "ш",
                    uppercase = "𐱁",
                    upperCaseHold = "𐰿",
                    upperCaseRomanization = "Ş",
                    upperCaseRomanization2 = "ш"
                )
            }
            if (key.name == "t") return result.copy(lowercase = "𐱃", lowerCaseHold = "𐱄")
            if (ctx.keyboardVariant == BitikVariant.CLASSIC && key.name == "row2_0") {
                return result.copy(uppercase = "𐰰", upperCaseHold = "𐰝")
            }
        }

        return result
    }
}
