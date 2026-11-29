package com.shoktuk.shoktukkeyboard.emoji

import android.content.Context
import org.json.JSONObject

/**
 * Skin tones for emoji, the same catalog and rules as iOS's `EmojiSkinTones`: the catalog is the list of fully-qualified RGI
 * sequences from Unicode (assets/emoji_skin_tones.txt, one emoji per line: its base, then every variant, tab separated), and a
 * tone is never added to an emoji at runtime, only picked from that list.
 */
object EmojiSkinTones {
    private const val PREFS = "emoji_prefs"
    private const val KEY_TONES = "emojiSkinTones.v1"

    /** Groups that stand for one base emoji whatever people they are made of. */
    private val aliases = mapOf(
        "\ud83e\udef1\u200d\ud83e\udef2" to "\ud83e\udd1d",
        "\ud83d\udc69\u200d\ud83e\udd1d\u200d\ud83d\udc68" to "\ud83d\udc6b",
        "\ud83d\udc68\u200d\ud83e\udd1d\u200d\ud83d\udc68" to "\ud83d\udc6c",
        "\ud83d\udc69\u200d\ud83e\udd1d\u200d\ud83d\udc69" to "\ud83d\udc6d",
        "\ud83e\uddd1\u200d\u2764\u200d\ud83d\udc8b\u200d\ud83e\uddd1" to "\ud83d\udc8f",
        "\ud83e\uddd1\u200d\u2764\u200d\ud83e\uddd1" to "\ud83d\udc91",
        "\ud83e\uddd1\u200d\ud83d\udc30\u200d\ud83e\uddd1" to "\ud83d\udc6f",
        "\ud83d\udc68\u200d\ud83d\udc30\u200d\ud83d\udc68" to "\ud83d\udc6f\u200d\u2642",
        "\ud83d\udc69\u200d\ud83d\udc30\u200d\ud83d\udc69" to "\ud83d\udc6f\u200d\u2640",
        "\ud83e\uddd1\u200d\ud83e\udeef\u200d\ud83e\uddd1" to "\ud83e\udd3c",
        "\ud83d\udc68\u200d\ud83e\udeef\u200d\ud83d\udc68" to "\ud83e\udd3c\u200d\u2642",
        "\ud83d\udc69\u200d\ud83e\udeef\u200d\ud83d\udc69" to "\ud83e\udd3c\u200d\u2640",
    )

    @Volatile private var catalog: Map<String, List<String>>? = null

    private fun catalog(context: Context): Map<String, List<String>> =
        catalog ?: synchronized(this) {
            catalog ?: runCatching {
                context.applicationContext.assets.open("emoji_skin_tones.txt").bufferedReader(Charsets.UTF_8).useLines { lines ->
                    lines.filter { it.isNotEmpty() }.associate { line ->
                        val parts = line.split('\t')
                        parts.first() to parts.drop(1)
                    }
                }
            }.getOrDefault(emptyMap()).also { catalog = it }
        }

    /** The emoji without any skin tone or variation selector: the key its tones are kept under. */
    fun base(emoji: String): String = baseCache.getOrPut(emoji) {
        val stripped = buildString {
            emoji.codePoints().forEach { cp -> if (cp !in 0x1F3FB..0x1F3FF && cp != 0xFE0F) appendCodePoint(cp) }
        }
        aliases[stripped] ?: stripped
    }

    /** The emoji grid asks for the base of every cell (several times each) while it is built, so each is worked out once. */
    private val baseCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** Every tone of [emoji] (the plain one first), or nothing when it has none. */
    fun variants(context: Context, emoji: String): List<String> = catalog(context)[base(emoji)] ?: emptyList()

    /** What the grid shows for [emoji]: the tone the person last picked for it, or the emoji itself. */
    fun preferred(context: Context, emoji: String, preferences: Map<String, String>): String {
        val choice = preferences[base(emoji)] ?: return emoji
        return if (variants(context, emoji).contains(choice)) choice else emoji
    }

    fun load(context: Context): MutableMap<String, String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TONES, null) ?: return mutableMapOf()
        return runCatching {
            val json = JSONObject(raw)
            val catalog = catalog(context)
            json.keys().asSequence().mapNotNull { key ->
                val value = json.optString(key)
                if (catalog[key]?.contains(value) == true) key to value else null
            }.toMap(mutableMapOf())
        }.getOrDefault(mutableMapOf())
    }

    fun save(context: Context, preferences: Map<String, String>) {
        val json = JSONObject()
        preferences.forEach { (key, value) -> json.put(key, value) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_TONES, json.toString()).apply()
    }
}
