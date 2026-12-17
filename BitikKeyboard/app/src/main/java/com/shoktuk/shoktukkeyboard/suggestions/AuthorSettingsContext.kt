package com.shoktuk.shoktukkeyboard.suggestions

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.shoktuk.shoktukkeyboard.project.data.AJ_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.ANG_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.BitikDialect
import com.shoktuk.shoktukkeyboard.project.data.BitikVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager

/**
 * A context whose Bitik settings are someone else's (a Feed post's author), so their Bitik reads the way they wrote it.
 * Only this context sees them: nothing is saved, and the keyboard keeps using the real settings.
 * [profile] is the text form the server stores, e.g. "var=std;ang=1;ay=0" (var: orig, std or mod; ang: ң on/off; ay: the ай letter).
 */
class AuthorSettingsContext(base: Context, profile: String) : ContextWrapper(base) {
    private val overrides: Map<String, String>

    init {
        val parts = profile.split(";").mapNotNull { it.split("=", limit = 2).takeIf { kv -> kv.size == 2 }?.let { kv -> kv[0] to kv[1] } }.toMap()
        val variant = when (parts["var"]) { "orig" -> BitikVariant.CLASSIC; "mod" -> BitikVariant.SAMAGAN; "std" -> BitikVariant.Modern; else -> null }
        val map = mutableMapOf<String, String>()
        if (variant != null) map[BitikVariant.KEY] = variant.name
        parts["ang"]?.let { ang ->
            // ң merged with н is the Orhon dialect with ң off; the reading looks at nothing else about the dialect.
            map[BitikDialect.KEY] = (if (ang == "1") BitikDialect.Altay else BitikDialect.Orkon).name
            map[ANG_Letter_Variant.KEY] = (if (ang == "1") ANG_Letter_Variant.On else ANG_Letter_Variant.Off).name
        }
        if (parts["ay"] != null && variant != BitikVariant.CLASSIC) map[AJ_Letter_Variant.KEY] = (if (parts["ay"] == "1") AJ_Letter_Variant.Jaa else AJ_Letter_Variant.Ach).name
        overrides = map
    }

    override fun getApplicationContext(): Context = this

    override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
        val real = super.getSharedPreferences(name, mode)
        return if (name == SettingsManager.PREFS_NAME) Overlay(real, overrides) else real
    }

    private class Overlay(private val base: SharedPreferences, private val overrides: Map<String, String>) : SharedPreferences by base {
        override fun getString(key: String?, defValue: String?): String? = overrides[key] ?: base.getString(key, defValue)
    }
}
