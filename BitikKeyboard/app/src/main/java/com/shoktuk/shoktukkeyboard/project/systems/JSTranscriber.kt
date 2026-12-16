import android.content.Context
import android.util.Log
import com.shoktuk.shoktukkeyboard.project.data.ANG_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.BitikDialect
import com.shoktuk.shoktukkeyboard.project.data.BitikVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.angVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bitikDialect
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardVariant
import com.whl.quickjs.android.QuickJSLoader
import com.whl.quickjs.wrapper.QuickJSContext
import org.json.JSONObject
import java.text.Normalizer

class JSTranscriber(context: Context) {
    companion object {
        private const val TAG = "JSTranscriber"
        private const val JS_ERROR_PREFIX = "__js_error__:"
    }

    private val jsCtx: QuickJSContext? = try {
        QuickJSLoader.init()
        val ctx = QuickJSContext.create()
        val jsFile = if (context.keyboardVariant == BitikVariant.CLASSIC) "transcriber_old.js" else "transcriber_modern.js"
        var js = com.shoktuk.shoktukkeyboard.keyboard.BitikReadings.forVariant(context.assets.open(jsFile).bufferedReader(Charsets.UTF_8).use { it.readText() }, context)

        if (context.bitikDialect == BitikDialect.Orkon) {
            if (context.angVariant == ANG_Letter_Variant.Off) {
                var normalizedSource = Normalizer.normalize(js, Normalizer.Form.NFC)

                var old = """new TranscriptionEntry("𐰭", "eÑ", CharacterType.SoftConsonant),"""
                var new = """new TranscriptionEntry("𐰭", "Ñ", CharacterType.HardConsonant_Single),"""
                js = normalizedSource.replace(old, new)

                old = """new TranscriptionEntry("𐰬", "aÑ", CharacterType.HardConsonant),"""
                new = ""
                js = js.replace(old, new)
            }
        }

        ctx.evaluate(js)
        ctx
    } catch (e: Throwable) {
        Log.e(TAG, "Failed to initialize QuickJS context", e)
        null
    }

    fun getTranscription(text: String): String {
        return safeCall("GetTranscription", text)
    }

    fun getTranscription_Alternative(text: String): String {
        return safeCall("GetTranscription_Alternative", text)
    }

    /** The old way, a new reading object (and its table of about a hundred entries) for every call: kept only so a debug check can compare it with the reused one. */
    internal fun getTranscriptionFresh(text: String): String = safeCall("GetTranscription", text, fresh = true)
    internal fun getTranscription_AlternativeFresh(text: String): String = safeCall("GetTranscription_Alternative", text, fresh = true)

    fun close() {
        try {
            jsCtx?.destroy()
        } catch (e: Throwable) {
            Log.w(TAG, "Error while destroying JS context", e)
        }
    }

    private fun safeCall(functionName: String, input: String, fresh: Boolean = false): String {
        val quoted = try {
            JSONObject.quote(input)
        } catch (e: Throwable) {
            Log.w(TAG, "JSONObject.quote failed, falling back to manual escaping", e)
            "\"" + input.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\""
        }

        val reader = if (fresh) "new CorrentText_Old()" else "(globalThis.__reader || (globalThis.__reader = new CorrentText_Old()))"
        val code = """
            (function(){
              try {
                // The reading object holds a big table that takes milliseconds to build: made once, kept for the next call.
                var t = $reader;
                var result = t.$functionName($quoted);
                if (result === undefined || result === null) return "";
                return result;
              } catch (e) {
                return "$JS_ERROR_PREFIX" + (e && e.message ? e.message : String(e));
              }
            })();
        """.trimIndent()

        return try {
            val res = jsCtx?.evaluate(code)?.toString()
            if (res == null) {
                Log.w(TAG, "JS evaluation returned null; returning original input")
                input
            } else if (res.startsWith(JS_ERROR_PREFIX)) {
                val msg = res.removePrefix(JS_ERROR_PREFIX)
                Log.e(TAG, "JS runtime error calling $functionName: $msg")
                input
            } else {
                res
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Exception while evaluating JS for $functionName", e)
            input
        }
    }
}