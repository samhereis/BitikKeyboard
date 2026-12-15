package com.shoktuk.shoktukkeyboard.keyboard.core

import android.graphics.PointF
import com.shoktuk.shoktukkeyboard.keyboard.BitikReadings
import com.shoktuk.shoktukkeyboard.keyboard.BitikSuggestionStrip
import com.shoktuk.shoktukkeyboard.keyboard.TypedEvents
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinCH
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinNG
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinO
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinZH
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import com.shoktuk.shoktukkeyboard.suggestions.SuggestionWorker
import com.shoktuk.shoktukkeyboard.suggestions.WordSuggestionEngine
import java.util.Locale
import kotlin.math.hypot

/**
 * Glide typing without any View: the path maths and the word commit, shared by the old keyboard's GlideContainer and the
 * Compose keyboard. The caller records the finger trace and the centre of every letter key (screen coordinates).
 */
object GlideCore {
    /** Distance between the two nearest keys on the same row is one key width. */
    fun keyWidthOf(points: Collection<PointF>, fallbackWidth: Float): Float {
        // Distance between the two nearest keys on the same row is one key width.
        var best = Float.MAX_VALUE
        val list = points.toList()
        for (a in list) for (b in list) if (a !== b && kotlin.math.abs(a.y - b.y) < 8f) best = minOf(best, kotlin.math.abs(a.x - b.x))
        return if (best == Float.MAX_VALUE) fallbackWidth / 10f else best
    }


    fun aimedGlyphs(points: List<PointF>, centres: Map<String, PointF>, kw: Float, passAll: Boolean = false): List<String> {
        if (centres.isEmpty() || points.size < 2) return emptyList()
        class Run(val letter: String, var closest: Float, var sample: Int)
        val samples = ArrayList<PointF>()
        val runs = ArrayList<Run>()
        fun add(p: PointF) {
            var best: String? = null; var bestD = Float.MAX_VALUE
            for ((l, c) in centres) { val d = hypot(c.x - p.x, c.y - p.y); if (d < bestD) { bestD = d; best = l } }
            samples.add(p)
            val letter = best ?: return
            val closeness = bestD / kw
            if (runs.isEmpty() || runs.last().letter != letter) runs.add(Run(letter, closeness, samples.size - 1))
            else if (closeness < runs.last().closest) { runs.last().closest = closeness; runs.last().sample = samples.size - 1 }
        }
        add(points[0])
        for (i in 1 until points.size) {
            val a = points[i - 1]; val b = points[i]
            val steps = maxOf((hypot(b.x - a.x, b.y - a.y) / 4f).toInt(), 1)
            for (s in 1..steps) { val t = s / steps.toFloat(); add(PointF(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)) }
        }
        val out = ArrayList<String>()
        val k = 3
        for ((i, run) in runs.withIndex()) {
            val isEnd = i == 0 || i == runs.size - 1
            var turned = false
            val s = run.sample
            if (!isEnd && run.closest < 0.55f && s - k >= 0 && s + k < samples.size) {
                val ax = samples[s].x - samples[s - k].x; val ay = samples[s].y - samples[s - k].y
                val bx = samples[s + k].x - samples[s].x; val by = samples[s + k].y - samples[s].y
                val la = hypot(ax, ay); val lb = hypot(bx, by)
                if (la > 0.5f && lb > 0.5f) turned = (ax * bx + ay * by) / (la * lb) < 0.8f
            }
            if (isEnd || turned || (passAll && run.closest < 0.5f)) out.add(run.letter)
        }
        return out
    }


    /** True for the scripts that glide. */
    fun supports(ws: WritingSystem) = ws == WritingSystem.Latin || ws == WritingSystem.Kiril || ws == WritingSystem.Arab || ws == WritingSystem.Bitik

    /** Types the word a finished glide means (on the suggestion thread, then committed). */
    fun finish(host: KeyboardHost, trace: List<PointF>, centresByText: Map<String, PointF>, fallbackWidth: Float, refreshAutoCaps: () -> Unit) {
        val script = host.currentWritingSystem
        val ic = host.inputConnection ?: return
        if (centresByText.isEmpty() || trace.size < 3) return
        val service = host.ctx
        if (script == WritingSystem.Bitik) {
            val kw = keyWidthOf(centresByText.values, fallbackWidth)
            val glyphs = aimedGlyphs(trace, centresByText, kw)
            val passed = aimedGlyphs(trace, centresByText, kw, passAll = true)
            if (glyphs.size < 2) return
            val (zh, ch, ng, o) = listOf(service.latinZH.id, service.latinCH.id, service.latinNG.id, service.latinO.id)
            SuggestionWorker.submit({
                WordSuggestionEngine.configure(service, cyrillic = true, zh = zh, ch = ch, ng = ng, o = o)
                // A word fits when its glyphs appear, in order, among the keys the finger crossed; the turns alone are the fallback.
                val passedReadings = passed.map { BitikReadings.of(service, it) }
                var best = if (passedReadings.any { it.isEmpty() }) null else WordSuggestionEngine.bitikGlideMatches(passedReadings, 8).firstOrNull()
                if (best == null) {
                    val readings = glyphs.map { BitikReadings.of(service, it) }
                    if (readings.any { it.isEmpty() }) return@submit null
                    best = WordSuggestionEngine.bitikCompletions(readings, 8).firstOrNull()
                }
                if (best == null) return@submit null
                BitikSuggestionStrip.bitikSpelling(service, best.cyr)
            }) { word ->
                if (word == null) return@submit
                ic.commitText(word + BitikSuggestionStrip.separator(), 1)
                TypingRules.markAutoSpace(ic)
                TypedEvents.onTypedListener.invoke()
            }
            return
        }

        val centres = HashMap<Char, PointF>()
        for ((text, p) in centresByText) if (text.length == 1) centres[text[0]] = p
        if (centres.isEmpty()) return
        val configure = WordSuggestionEngine.configurator(service)
        val begin = trace.first()
        val startLetter = centres.minByOrNull { hypot(it.value.x - begin.x, it.value.y - begin.y) }?.key ?: return
        val centresForEngine = centres.mapValues { WordSuggestionEngine.GlidePoint(it.value.x, it.value.y) }
        val points = trace.map { WordSuggestionEngine.GlidePoint(it.x, it.y) }
        val width = keyWidthOf(centres.values, fallbackWidth)
        // Matching runs on the suggestion thread; the word is typed when it is found.
        SuggestionWorker.submit({
            configure()
            WordSuggestionEngine.glideMatches(points, centresForEngine, width, startLetter).firstOrNull()
        }) { best ->
            if (best == null || host.inputConnection !== ic || host.currentWritingSystem != script || !host.isLettersPage) return@submit
            refreshAutoCaps()
            val word = if (host.isCaps) {
                best.replaceFirstChar { first ->
                    if (script == WritingSystem.Latin) first.toString().uppercase(Locale.forLanguageTag("tr")) else first.uppercase()
                }
            } else best
            // Consume the shift before committing, just like a key tap. The commit can trigger a selection update.
            if (host.isCaps) {
                host.isCaps = false
                host.applyKeyboard()
            }
            ic.commitText("$word ", 1)
            TypingRules.markAutoSpace(ic)
            refreshAutoCaps()
            TypedEvents.onTypedListener.invoke()
        }
    }
}
