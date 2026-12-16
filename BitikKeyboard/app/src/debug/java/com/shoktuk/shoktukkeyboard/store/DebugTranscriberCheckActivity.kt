package com.shoktuk.shoktukkeyboard.store

import android.os.Bundle
import androidx.activity.ComponentActivity
import JSTranscriber
import JSTranscriber_Alphabet
import java.util.Random

/**
 * Debug only. The two transcribers keep one reading object between calls now (it used to be built again for every key). This feeds both
 * the same thousands of random words through the new way and the old way, in a random order, and reports any word that reads differently,
 * plus the time per call of each. `am start -n <pkg>/.store.DebugTranscriberCheckActivity`, then `run-as <pkg> cat files/transcriber_check.txt`.
 */
class DebugTranscriberCheckActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = applicationContext
        Thread {
            val out = StringBuilder()
            val rnd = Random(11)
            fun words(chars: String, n: Int) = List(n) { val len = 1 + rnd.nextInt(12); buildString { repeat(len) { append(chars[rnd.nextInt(chars.length)]) } } }
            val latin = "abcçdefgğhıijklmnñoöpqrsştuüvwxyzABCÇDEFGĞHIİJKLMNÑOÖPQRSŞTUÜVWXYZ ɵŋə"
            val cyr = "абвгдежзийклмнопрстуфхцчшщъыьэюяөүңқғһәіАБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯӨҮҢ "
            val bitik = (0x10C00..0x10C48).map { String(Character.toChars(it)) }.joinToString("") + "aeıiuüoö "
            fun bitikWords(n: Int) = List(n) { val len = 1 + rnd.nextInt(10); buildString { repeat(len) { val cp = bitik.codePointAt(bitik.offsetByCodePoints(0, rnd.nextInt(bitik.codePointCount(0, bitik.length)))); appendCodePoint(cp) } } }

            fun compare(name: String, inputs: List<String>, fresh: (String) -> String, reused: (String) -> String) {
                val order = inputs.indices.shuffled(rnd)
                var diff = 0; var shown = 0
                var tFresh = 0L; var tReused = 0L
                for (i in order) {
                    val w = inputs[i]
                    var t0 = System.nanoTime(); val r = reused(w); tReused += System.nanoTime() - t0
                    t0 = System.nanoTime(); val f = fresh(w); tFresh += System.nanoTime() - t0
                    if (r != f) { diff++; if (shown++ < 5) out.append("  DIFF '$w': fresh='$f' reused='$r'\n") }
                }
                out.append("%-34s n=%d  differences=%d  fresh=%.2f ms/call  reused=%.2f ms/call\n".format(name, inputs.size, diff, tFresh / 1e6 / inputs.size, tReused / 1e6 / inputs.size))
            }

            val bit = JSTranscriber(ctx)
            val alpha = JSTranscriber_Alphabet(ctx)
            val ruLat = words(latin, 1500) + words(cyr, 1500)
            compare("Bitik reading (primary)", ruLat, { bit.getTranscriptionFresh(it) }, { bit.getTranscription(it) })
            compare("Bitik reading (alternative)", ruLat, { bit.getTranscription_AlternativeFresh(it) }, { bit.getTranscription_Alternative(it) })
            compare("Alphabet reading of Bitik glyphs", bitikWords(3000), { alpha.getTranscriptionFresh(it) }, { alpha.getTranscription(it) })
            compare("Alphabet reading of plain letters", ruLat, { alpha.getTranscriptionFresh(it) }, { alpha.getTranscription(it) })
            openFileOutput("transcriber_check.txt", MODE_PRIVATE).use { it.write(out.toString().toByteArray()) }
            runOnUiThread { finish() }
        }.start()
    }
}
