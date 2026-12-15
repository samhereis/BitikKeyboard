package com.shoktuk.shoktukkeyboard.keyboard.core

import android.content.Context
import com.shoktuk.shoktukkeyboard.project.data.Arabic_Status
import com.shoktuk.shoktukkeyboard.project.data.Arabic_Variant
import com.shoktuk.shoktukkeyboard.project.data.BitikVariant
import com.shoktuk.shoktukkeyboard.project.data.Kirilisa_Status
import com.shoktuk.shoktukkeyboard.project.data.Latin_Status
import com.shoktuk.shoktukkeyboard.project.data.Latin_Variant
import com.shoktuk.shoktukkeyboard.project.data.Mongol_Status
import com.shoktuk.shoktukkeyboard.project.data.Mongol_Variant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.arabicStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.arabicVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.kirilisaStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.mongolStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.mongolVariant
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem

/** Which layout file a writing system loads, and which alphabets the person turned on. Pure settings logic, no views. */
object LayoutChoice {
    /** [maxButtonsInRow] is the widest row of the layout when it differs from the default of its writing system (null = leave as is). */
    class Result(val language: String, val maxButtonsInRow: Int? = null)

    fun resolve(ctx: Context, current: WritingSystem): Result {
        if (current != WritingSystem.Bitik) {
            if (current == WritingSystem.Latin && ctx.latinVariant == Latin_Variant.full) return Result("latin_full", 12)
            if (current == WritingSystem.Arab && ctx.arabicVariant == Arabic_Variant.Qwerty) return Result("arabic_qwerty", 10)
            if (current == WritingSystem.Mongol) {
                return Result(
                    when (ctx.mongolVariant) {
                        Mongol_Variant.Mongolian -> "mongol"
                        Mongol_Variant.Todo -> "todo"
                        Mongol_Variant.OldUyghur -> "uyghur_old"
                    }
                )
            }
            return Result(current.id)
        }
        return Result(
            when (ctx.keyboardVariant) {
                BitikVariant.CLASSIC -> "enesay_old"
                BitikVariant.Modern -> "enesay_modern"
                else -> "enesay"
            }
        )
    }

    /** Order: Arabic, Bitik, Latin, Kiril, Mongol. Bitik is the default and is always available. */
    fun availableWritingSystems(ctx: Context): List<WritingSystem> {
        val available = mutableListOf<WritingSystem>()
        if (ctx.arabicStatus == Arabic_Status.On) available.add(WritingSystem.Arab)
        available.add(WritingSystem.Bitik)
        if (ctx.latinStatus == Latin_Status.On) available.add(WritingSystem.Latin)
        if (ctx.kirilisaStatus == Kirilisa_Status.On) available.add(WritingSystem.Kiril)
        if (ctx.mongolStatus == Mongol_Status.On) available.add(WritingSystem.Mongol)
        return available
    }
}
