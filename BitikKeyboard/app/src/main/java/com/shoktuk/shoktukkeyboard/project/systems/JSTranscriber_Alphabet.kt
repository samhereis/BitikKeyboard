import android.content.Context
import android.util.Log
import com.shoktuk.shoktukkeyboard.project.data.ANG_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.BitikDialect
import com.shoktuk.shoktukkeyboard.project.data.BitikVariant
import com.shoktuk.shoktukkeyboard.project.data.Latin_CH
import com.shoktuk.shoktukkeyboard.project.data.Latin_ZH
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.angVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bitikDialect
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinCH
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinZH
import com.whl.quickjs.android.QuickJSLoader
import com.whl.quickjs.wrapper.QuickJSContext
import java.text.Normalizer

class JSTranscriber_Alphabet(context: Context) {
    private val appContext = context.applicationContext

    private val jsCtx: QuickJSContext? = try {
        QuickJSLoader.init()

        val ctx = QuickJSContext.create()
        val jsFile = if (context.keyboardVariant == BitikVariant.SAMAGAN) "transcriber_alphabet_modern.js"
        else "transcriber_alphabet.js"

        var js = context.assets.open(jsFile).bufferedReader(Charsets.UTF_8).use { it.readText() }

        // The original Bitik has one Ş tamga (𐱀) and no Ж tamga: 𐰳 reads Ç there, and ж is written with the Y tamgas
        // (aY/aJ = 𐰖, eY/eJ = 𐰘). So Ş loses its soft 𐱁 and Ж is spelled like Й.
        if (context.keyboardVariant == BitikVariant.CLASSIC) {
            js = js.replace("\"𐱀\", \"𐱁\"", "\"𐱀\", \"𐱀\"").replace("\"𐰳\", \"𐰙\"", "\"𐰖\", \"𐰘\"")
        }

        if (context.bitikDialect == BitikDialect.Orkon) {
            if (context.angVariant == ANG_Letter_Variant.Off) {
                var normalizedSource = Normalizer.normalize(js, Normalizer.Form.NFC)

                var old = """new TranscriptionEntry("ң", "𐰬", "𐰭", CharacterType.Consonant),"""
                var new = """new TranscriptionEntry("ң", "𐰭", "𐰭", CharacterType.Consonant_Univ),"""
                js = normalizedSource.replace(old, new)

                old = """new TranscriptionEntry("𐰬", "aÑ", CharacterType.HardConsonant),"""
                new = ""
                js = js.replace(old, new)
            }
        }

        ctx.evaluate(js)
        ctx
    } catch (e: Throwable) {
        Log.e("JSTranscriber_Alphabet", "Failed to initialize QuickJS context. Transcriber will be disabled.", e)
        null
    }

    fun getTranscription(text: String): String {
        var input = text
        if (appContext.latinZH == Latin_ZH.j && appContext.latinCH == Latin_CH.c) {
            input = input.replace("c", "ç").replace("C", "Ç")
        }
        return call(input)
    }

    /** The old way, a new reading object for every call: kept only so a debug check can compare it with the reused one. */
    internal fun getTranscriptionFresh(text: String): String {
        var input = text
        if (appContext.latinZH == Latin_ZH.j && appContext.latinCH == Latin_CH.c) {
            input = input.replace("c", "ç").replace("C", "Ç")
        }
        return call(input, fresh = true)
    }

    private fun call(input: String, fresh: Boolean = false): String {
        return try {
            val safeInput = input
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("`", "\\`")
                .replace("\n", "\\n")
                .replace("\r", "\\r")

            val reader = if (fresh) "new Transcrptiber_Old()" else "(globalThis.__reader || (globalThis.__reader = new Transcrptiber_Old()))"
            val code = """
            (function(){
              try {
                // The reading object holds a big table that takes milliseconds to build: made once, kept for the next call.
                var t = $reader;
                return t.GetTranscription("$safeInput");
              } catch (e) {
                return "Error: " + e.message;
              }
            })();
        """.trimIndent()

            jsCtx?.evaluate(code)?.toString() ?: input
        } catch (e: Throwable) {

            "Error: ${e.message ?: "Unknown error"}"
        }
    }

    fun close() {
        jsCtx?.destroy()
    }

    private fun String.escapeJs(): String = replace("\\", "\\").replace("\"", "\"").replace("\n", "\n").replace("\r", "\r")
}
