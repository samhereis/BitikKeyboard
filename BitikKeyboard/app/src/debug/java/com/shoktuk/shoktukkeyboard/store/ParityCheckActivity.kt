package com.shoktuk.shoktukkeyboard.store

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import com.shoktuk.shoktukkeyboard.keyboard.KeyEntry
import com.shoktuk.shoktukkeyboard.keyboard.KeyModel
import com.shoktuk.shoktukkeyboard.keyboard.KeyboardLayoutLoader
import com.shoktuk.shoktukkeyboard.keyboard.KeyboardMode
import com.shoktuk.shoktukkeyboard.keyboard.KeyboardKey
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyboardRuntime
import com.shoktuk.shoktukkeyboard.keyboard.core.LayoutChoice
import com.shoktuk.shoktukkeyboard.project.data.*
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.ajVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.angVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.arabicVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bitikDialect
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.ebVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.ekVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.enVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.eshVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.asVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinCH
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinNG
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinO
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinZH
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.mongolVariant
import java.io.File

/**
 * Debug only. Batch parity check of what each keyboard shows and types for every key, over every layout setting combination,
 * without drawing anything: the old keyboard's rule (the loader's layout, as KeyView reads it) against the Compose keyboard's
 * (KeyModel). `am start -n <pkg>/.store.ParityCheckActivity`; the report is in `files/parity.txt` and the log tag ParityCheck.
 */
class ParityCheckActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = applicationContext
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Log.i(TAG, "started")
        Thread {
            StorePrefsGuard.begin(app)
            try { run(app) } catch (e: Throwable) { Log.e(TAG, "failed", e) } finally { StorePrefsGuard.restore(app) }
            finish()
        }.start()
    }

    private class Diff(val first: String) { var count = 0 }

    private fun run(ctx: Context) {
        KeyboardRuntime.context = ctx
        val diffs = LinkedHashMap<String, Diff>()
        var combos = 0
        var keysChecked = 0

        fun note(kind: String, ws: WritingSystem, key: String, caps: Boolean, field: String, old: String, new: String, combo: String) {
            val id = "$ws | $kind | key=$key caps=$caps | $field | old='$old' compose='$new'"
            diffs.getOrPut(id) { Diff(combo) }.count++
        }

        fun check(ws: WritingSystem, combo: String) {
            KeyboardRuntime.writingSystem = ws
            val language = LayoutChoice.resolve(ctx, ws).language
            val layout = try { KeyboardLayoutLoader.loadKeyboardLayout(ctx, KeyboardMode.Main, language) } catch (e: Throwable) { note("loader", ws, "-", false, "error", "", e.toString(), combo); return }
            combos++
            if (combos % 100 == 0) Log.i(TAG, "progress: $combos combos")
            val dialect = ctx.bitikDialect
            layout.rows.take(3).forEachIndexed { r, row ->
                // The old keyboard builds the middle keys of a row from these (the others are system keys it draws itself).
                val oldKeys = row.filter { it.name != "Shift" && it.name != "modifiers" && it.name != "Del" && it.name != "kgKey" && it.name != "kg" }
                // The Compose controller's own filter.
                val composeEntries = row.filter { it.name != "Shift" && it.name != "Del" && it.name != "kgKey" && it.name != "modifiers" }
                val composeKeys: List<KeyboardKey> = composeEntries.map { KeyModel.process(KeyModel.fromEntry(it), ctx, ws, dialect) }
                val oldNames = oldKeys.map { it.name }
                val newNames = composeEntries.map { it.name }
                if (oldNames != newNames) note("key set", ws, "row${r + 1}", false, "keys", oldNames.toString(), newNames.toString(), combo)
                for ((i, e) in composeEntries.withIndex()) {
                    val old: KeyEntry = oldKeys.find { it.name == e.name } ?: continue
                    val k = composeKeys[i]
                    keysChecked++
                    for (caps in listOf(false, true)) {
                        val oMain = (if (caps) old.uppercase else old.lowercase).orEmpty()
                        val cMain = if (caps) k.uppercase else k.lowercase
                        if (oMain != cMain) note("shown", ws, old.name, caps, "main text", oMain, cMain, combo)
                        val oClick = oMain.replace("\uD803\\", "")
                        if (oClick != cMain) note("typed", ws, old.name, caps, "tap types", oClick, cMain, combo)
                        val oS1 = (if (caps) old.upperCaseRomanization else old.lowerCaseRomanization).orEmpty()
                        val cS1 = (if (caps) k.upperCaseRomanization else k.lowerCaseRomanization).orEmpty()
                        if (oS1 != cS1) note("shown", ws, old.name, caps, "hint 1", oS1, cS1, combo)
                        val oS2 = (if (caps) old.upperCaseRomanization_Alt else old.lowerCaseRomanization_Alt).orEmpty()
                        val cS2 = (if (caps) k.upperCaseRomanization2 else k.lowerCaseRomanization2).orEmpty()
                        if (oS2 != cS2) note("shown", ws, old.name, caps, "hint 2", oS2, cS2, combo)
                        val oColor = (if (caps) old.buttonType_uppercase else old.buttonType_lowerCase) ?: 1
                        val cColor = (if (caps) k.backgroundColorIndexUppercase else k.backgroundColorIndexLowercase) ?: 1
                        if (oColor != cColor) note("shown", ws, old.name, caps, "colour", "$oColor", "$cColor", combo)
                        // Hold: both keyboards open a popup with every alternate except the key's own letter, plus its hints.
                        val oAlts = (if (caps) old.upperCaseAlternates else old.lowerCaseAlternates).orEmpty().filter { it != oMain }
                        val cAlts = (if (caps) k.upperCaseAlternates else k.lowerCaseAlternates).filter { it != cMain }
                        if (oAlts != cAlts) note("hold", ws, old.name, caps, "alternates", oAlts.toString(), cAlts.toString(), combo)
                        val oAll = (if (caps) old.upperCaseAlternates else old.lowerCaseAlternates).orEmpty()
                        val oHintsAll = (if (caps) old.upperCaseAlternateHints else old.lowerCaseAlternateHints).orEmpty()
                        val oHints = if (oHintsAll.isEmpty()) emptyList() else oAll.indices.filter { oAll[it] != oMain }.map { oHintsAll.getOrElse(it) { "" } }
                        val cAll = if (caps) k.upperCaseAlternates else k.lowerCaseAlternates
                        val cHintsAll = if (caps) k.upperCaseAlternateHints else k.lowerCaseAlternateHints
                        val cHints = if (cHintsAll.isEmpty()) emptyList() else cAll.indices.filter { cAll[it] != cMain }.map { cHintsAll.getOrElse(it) { "" } }
                        if (oHints != cHints) note("hold", ws, old.name, caps, "alternate hints", oHints.toString(), cHints.toString(), combo)
                    }
                }
            }
        }

        // Bitik: every swap combination.
        val bitik = WritingSystem.Bitik
        for (v in BitikVariant.values()) for (d in BitikDialect.values()) for (aj in AJ_Letter_Variant.values()) for (eb in EB_Letter_Variant.values())
            for (en in EN_Letter_Variant.values()) for (a in AS_Letter_Variant.values()) for (ek in EK_Letter_Variant.values())
                for (esh in ESH_Letter_Variant.values()) for (ang in ANG_Letter_Variant.values()) {
                    ctx.keyboardVariant = v; ctx.bitikDialect = d; ctx.ajVariant = aj; ctx.ebVariant = eb; ctx.enVariant = en
                    ctx.asVariant = a; ctx.ekVariant = ek; ctx.eshVariant = esh; ctx.angVariant = ang
                    check(bitik, "V:$v D:$d aj:$aj eb:$eb en:$en as:$a ek:$ek esh:$esh ang:$ang")
                }
        for (v in Latin_Variant.values()) for (zh in Latin_ZH.values()) for (ch in Latin_CH.values()) for (ng in Latin_NG.values()) for (o in Latin_O.values()) {
            ctx.latinVariant = v; ctx.latinZH = zh; ctx.latinCH = ch; ctx.latinNG = ng; ctx.latinO = o
            check(WritingSystem.Latin, "L:$v zh:$zh ch:$ch ng:$ng o:$o")
        }
        // The symbols page: the loader's layout (old keyboard) against the Compose keyboard's own symbol keys.
        for (ws in WritingSystem.values()) {
            KeyboardRuntime.writingSystem = ws
            val old = KeyboardLayoutLoader.loadKeyboardLayout(ctx, KeyboardMode.Symbols, LayoutChoice.resolve(ctx, ws).language)
            val rows = com.shoktuk.shoktukkeyboard.keyboard.KeyboardSymbols.rowsFor(ws)
            old.rows.take(3).forEachIndexed { r, row ->
                val o = row.filter { it.name != "Shift" && it.name != "modifiers" && it.name != "Del" && it.name != "kgKey" && it.name != "kg" }
                val n = rows[r]
                if (o.size != n.size) { note("symbols", ws, "row${r + 1}", false, "key count", "${o.size}", "${n.size}", "symbols"); return@forEachIndexed }
                for (i in o.indices) for (caps in listOf(false, true)) {
                    val a = o[i]; val k = n[i]
                    fun cmp(field: String, x: String?, y: String?) { if (x.orEmpty() != y.orEmpty()) note("symbols", ws, "row${r + 1}_$i(${k.name})", caps, field, x.orEmpty(), y.orEmpty(), "symbols") }
                    cmp("main", if (caps) a.uppercase else a.lowercase, if (caps) k.uppercase else k.lowercase)
                    cmp("hint 1", if (caps) a.upperCaseRomanization else a.lowerCaseRomanization, if (caps) k.upperCaseRomanization else k.lowerCaseRomanization)
                    cmp("hold", (if (caps) a.upperCaseAlternates else a.lowerCaseAlternates)?.firstOrNull(), if (caps) k.upperCaseHold else k.lowerCaseHold)
                    cmp("colour", "${(if (caps) a.buttonType_uppercase else a.buttonType_lowerCase) ?: 1}", "${(if (caps) k.backgroundColorIndexUppercase else k.backgroundColorIndexLowercase) ?: 1}")
                }
            }
        }
        check(WritingSystem.Kiril, "kiril")
        for (av in Arabic_Variant.values()) { ctx.arabicVariant = av; check(WritingSystem.Arab, "arab:$av") }
        for (mv in Mongol_Variant.values()) { ctx.mongolVariant = mv; check(WritingSystem.Mongol, "mongol:$mv") }

        val sb = StringBuilder("combos=$combos keys=$keysChecked distinct differences=${diffs.size}\n")
        diffs.forEach { (id, d) -> sb.append("x${d.count}  $id   e.g. ${d.first}\n") }
        File(ctx.filesDir, "parity.txt").writeText(sb.toString())
        Log.i(TAG, "done: combos=$combos keys=$keysChecked differences=${diffs.size} (files/parity.txt)")
    }

    private companion object { const val TAG = "ParityCheck" }
}
