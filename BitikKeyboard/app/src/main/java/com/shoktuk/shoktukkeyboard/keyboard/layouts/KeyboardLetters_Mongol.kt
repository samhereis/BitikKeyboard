package com.shoktuk.shoktukkeyboard.keyboard.layouts

import com.shoktuk.shoktukkeyboard.keyboard.KeyEntry
import com.shoktuk.shoktukkeyboard.keyboard.KeyboardLayout

/**
 * The Mongolian family of scripts (traditional Mongolian, Todo, Old Uyghur), written out key by key like the other layouts
 * and mirrored by the iOS KeyboardLetters_Mongol / _Todo / _Uygur files. Mongolian and Todo share one key plan:
 *   q w e r t y u i o p / a s d ü g ö j k l sh / z ng ch ts b n m
 * Only letters that differ from the standard US QWERTY key at the same position are coloured: vowels 4, consonants 5; the loanword letters and variant forms are the hold-down alternates, on the key
 * where that Latin letter sits on US QWERTY. There are no capitals, so the key where Shift would be is the modifiers key: it opens
 * a chooser with the joining controls and punctuation (variation selectors, vowel separator, NNBSP, ZWJ, ...) for Mongolian and Todo,
 * and the marks for Old Uyghur (see the *Modifiers lists below). Every key types the real Unicode letter; the font joins it by position.
 */
object KeyboardLetters_Mongol {
    private fun modifiersKey(items: List<Pair<String, String>>) = KeyEntry(
        name = "modifiers", lowercase = "◌", uppercase = "◌", buttonType_lowerCase = 6, buttonType_uppercase = 6,
        lowerCaseAlternates = items.map { it.first }, lowerCaseAlternateHints = items.map { it.second },
        upperCaseAlternates = items.map { it.first }, upperCaseAlternateHints = items.map { it.second }
    )

    private fun layout(name: String, modifiers: List<Pair<String, String>>, r1: List<KeyEntry>, r2: List<KeyEntry>, r3: List<KeyEntry>) = KeyboardLayout(
        name, "𐱄", "#800d1a", 0, ":",
        listOf(r1, r2, listOf(modifiersKey(modifiers)) + r3 + listOf(KeyEntry(name = "Del", lowercase = "")))
    )

    fun mongolian() = layout("mongol", mongolianModifiers, mongolianRow1, mongolianRow2, mongolianRow3)
    fun todo() = layout("todo", todoModifiers, todoRow1, todoRow2, todoRow3)
    fun oldUyghur() = layout("uyghur_old", uyghurModifiers, uyghurRow1, uyghurRow2, uyghurRow3)

    // ---- Traditional Mongolian ----
    val mongolianRow1: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row1_0",
            lowercase = "ᠬ",
            lowerCaseRomanization = "q",
            uppercase = "ᠬ",
            upperCaseRomanization = "q"
        ),

        KeyEntry(
            name = "row1_1",
            lowercase = "ᠸ",
            lowerCaseRomanization = "w",
            uppercase = "ᠸ",
            upperCaseRomanization = "w"
        ),

        KeyEntry(
            name = "row1_2",
            lowercase = "ᠡ",
            lowerCaseRomanization = "e",
            uppercase = "ᠡ",
            upperCaseRomanization = "e",
            lowerCaseAlternates = listOf("ᠧ"),
            lowerCaseAlternateHints = listOf("ē"),
            upperCaseAlternates = listOf("ᠧ"),
            upperCaseAlternateHints = listOf("ē")
        ),

        KeyEntry(
            name = "row1_3",
            lowercase = "ᠷ",
            lowerCaseRomanization = "r",
            uppercase = "ᠷ",
            upperCaseRomanization = "r"
        ),

        KeyEntry(
            name = "row1_4",
            lowercase = "ᠲ",
            lowerCaseRomanization = "t",
            uppercase = "ᠲ",
            upperCaseRomanization = "t"
        ),

        KeyEntry(
            name = "row1_5",
            lowercase = "ᠶ",
            lowerCaseRomanization = "y",
            uppercase = "ᠶ",
            upperCaseRomanization = "y"
        ),

        KeyEntry(
            name = "row1_6",
            lowercase = "ᠤ",
            lowerCaseRomanization = "u",
            uppercase = "ᠤ",
            upperCaseRomanization = "u"
        ),

        KeyEntry(
            name = "row1_7",
            lowercase = "ᠢ",
            lowerCaseRomanization = "i",
            uppercase = "ᠢ",
            upperCaseRomanization = "i"
        ),

        KeyEntry(
            name = "row1_8",
            lowercase = "ᠣ",
            lowerCaseRomanization = "o",
            uppercase = "ᠣ",
            upperCaseRomanization = "o"
        ),

        KeyEntry(
            name = "row1_9",
            lowercase = "ᠫ",
            lowerCaseRomanization = "p",
            uppercase = "ᠫ",
            upperCaseRomanization = "p"
        )
    )

    val mongolianRow2: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row2_0",
            lowercase = "ᠠ",
            lowerCaseRomanization = "a",
            uppercase = "ᠠ",
            upperCaseRomanization = "a"
        ),

        KeyEntry(
            name = "row2_1",
            lowercase = "ᠰ",
            lowerCaseRomanization = "s",
            uppercase = "ᠰ",
            upperCaseRomanization = "s"
        ),

        KeyEntry(
            name = "row2_2",
            lowercase = "ᠳ",
            lowerCaseRomanization = "d",
            uppercase = "ᠳ",
            upperCaseRomanization = "d"
        ),

        KeyEntry(
            name = "row2_3",
            lowercase = "ᠦ",
            lowerCaseRomanization = "ü",
            buttonType_lowerCase = 4,
            uppercase = "ᠦ",
            upperCaseRomanization = "ü",
            buttonType_uppercase = 4,
            lowerCaseAlternates = listOf("ᠹ"),
            lowerCaseAlternateHints = listOf("f"),
            upperCaseAlternates = listOf("ᠹ"),
            upperCaseAlternateHints = listOf("f")
        ),

        KeyEntry(
            name = "row2_4",
            lowercase = "ᠭ",
            lowerCaseRomanization = "g",
            uppercase = "ᠭ",
            upperCaseRomanization = "g"
        ),

        KeyEntry(
            name = "row2_5",
            lowercase = "ᠥ",
            lowerCaseRomanization = "ö",
            buttonType_lowerCase = 4,
            uppercase = "ᠥ",
            upperCaseRomanization = "ö",
            buttonType_uppercase = 4,
            lowerCaseAlternates = listOf("ᠾ"),
            lowerCaseAlternateHints = listOf("h"),
            upperCaseAlternates = listOf("ᠾ"),
            upperCaseAlternateHints = listOf("h")
        ),

        KeyEntry(
            name = "row2_6",
            lowercase = "ᠵ",
            lowerCaseRomanization = "j",
            uppercase = "ᠵ",
            upperCaseRomanization = "j",
            lowerCaseAlternates = listOf("ᡁ"),
            lowerCaseAlternateHints = listOf("zh"),
            upperCaseAlternates = listOf("ᡁ"),
            upperCaseAlternateHints = listOf("zh")
        ),

        KeyEntry(
            name = "row2_7",
            lowercase = "ᠺ",
            lowerCaseRomanization = "k",
            uppercase = "ᠺ",
            upperCaseRomanization = "k",
            lowerCaseAlternates = listOf("ᠻ"),
            lowerCaseAlternateHints = listOf("kh"),
            upperCaseAlternates = listOf("ᠻ"),
            upperCaseAlternateHints = listOf("kh")
        ),

        KeyEntry(
            name = "row2_8",
            lowercase = "ᠯ",
            lowerCaseRomanization = "l",
            uppercase = "ᠯ",
            upperCaseRomanization = "l",
            lowerCaseAlternates = listOf("ᡀ"),
            lowerCaseAlternateHints = listOf("lh"),
            upperCaseAlternates = listOf("ᡀ"),
            upperCaseAlternateHints = listOf("lh")
        ),

        KeyEntry(
            name = "row2_9",
            lowercase = "ᠱ",
            lowerCaseRomanization = "sh",
            buttonType_lowerCase = 5,
            uppercase = "ᠱ",
            upperCaseRomanization = "sh",
            buttonType_uppercase = 5
        )
    )

    val mongolianRow3: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row3_0",
            lowercase = "ᠵ",
            lowerCaseRomanization = "z",
            uppercase = "ᠵ",
            upperCaseRomanization = "z",
            lowerCaseAlternates = listOf("ᠽ", "ᠿ"),
            lowerCaseAlternateHints = listOf("z", "dz"),
            upperCaseAlternates = listOf("ᠽ", "ᠿ"),
            upperCaseAlternateHints = listOf("z", "dz")
        ),

        KeyEntry(
            name = "row3_1",
            lowercase = "ᠩ",
            lowerCaseRomanization = "ng",
            buttonType_lowerCase = 5,
            uppercase = "ᠩ",
            upperCaseRomanization = "ng",
            buttonType_uppercase = 5
        ),

        KeyEntry(
            name = "row3_2",
            lowercase = "ᠴ",
            lowerCaseRomanization = "ch",
            buttonType_lowerCase = 5,
            uppercase = "ᠴ",
            upperCaseRomanization = "ch",
            buttonType_uppercase = 5,
            lowerCaseAlternates = listOf("ᡂ", "ᡸ"),
            lowerCaseAlternateHints = listOf("chi", "c̈h"),
            upperCaseAlternates = listOf("ᡂ", "ᡸ"),
            upperCaseAlternateHints = listOf("chi", "c̈h")
        ),

        KeyEntry(
            name = "row3_3",
            lowercase = "ᠴ",
            lowerCaseRomanization = "ts",
            buttonType_lowerCase = 5,
            uppercase = "ᠴ",
            upperCaseRomanization = "ts",
            buttonType_uppercase = 5,
            lowerCaseAlternates = listOf("ᠼ"),
            lowerCaseAlternateHints = listOf("ts"),
            upperCaseAlternates = listOf("ᠼ"),
            upperCaseAlternateHints = listOf("ts")
        ),

        KeyEntry(
            name = "row3_4",
            lowercase = "ᠪ",
            lowerCaseRomanization = "b",
            uppercase = "ᠪ",
            upperCaseRomanization = "b"
        ),

        KeyEntry(
            name = "row3_5",
            lowercase = "ᠨ",
            lowerCaseRomanization = "n",
            uppercase = "ᠨ",
            upperCaseRomanization = "n"
        ),

        KeyEntry(
            name = "row3_6",
            lowercase = "ᠮ",
            lowerCaseRomanization = "m",
            uppercase = "ᠮ",
            upperCaseRomanization = "m"
        )
    )

    // ---- Todo ----
    val todoRow1: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row1_0",
            lowercase = "ᡍ",
            lowerCaseRomanization = "q",
            uppercase = "ᡍ",
            upperCaseRomanization = "q"
        ),

        KeyEntry(
            name = "row1_1",
            lowercase = "ᡖ",
            lowerCaseRomanization = "w",
            uppercase = "ᡖ",
            upperCaseRomanization = "w"
        ),

        KeyEntry(
            name = "row1_2",
            lowercase = "ᡄ",
            lowerCaseRomanization = "e",
            uppercase = "ᡄ",
            upperCaseRomanization = "e"
        ),

        KeyEntry(
            name = "row1_3",
            lowercase = "ᠷ",
            lowerCaseRomanization = "r",
            uppercase = "ᠷ",
            upperCaseRomanization = "r"
        ),

        KeyEntry(
            name = "row1_4",
            lowercase = "ᡐ",
            lowerCaseRomanization = "t",
            uppercase = "ᡐ",
            upperCaseRomanization = "t"
        ),

        KeyEntry(
            name = "row1_5",
            lowercase = "ᡕ",
            lowerCaseRomanization = "y",
            uppercase = "ᡕ",
            upperCaseRomanization = "y"
        ),

        KeyEntry(
            name = "row1_6",
            lowercase = "ᡇ",
            lowerCaseRomanization = "u",
            uppercase = "ᡇ",
            upperCaseRomanization = "u"
        ),

        KeyEntry(
            name = "row1_7",
            lowercase = "ᡅ",
            lowerCaseRomanization = "i",
            uppercase = "ᡅ",
            upperCaseRomanization = "i"
        ),

        KeyEntry(
            name = "row1_8",
            lowercase = "ᡆ",
            lowerCaseRomanization = "o",
            uppercase = "ᡆ",
            upperCaseRomanization = "o"
        ),

        KeyEntry(
            name = "row1_9",
            lowercase = "ᡌ",
            lowerCaseRomanization = "p",
            uppercase = "ᡌ",
            upperCaseRomanization = "p"
        )
    )

    val todoRow2: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row2_0",
            lowercase = "ᠠ",
            lowerCaseRomanization = "a",
            uppercase = "ᠠ",
            upperCaseRomanization = "a",
            lowerCaseAlternates = listOf("ᡃ"),
            lowerCaseAlternateHints = listOf("ā"),
            upperCaseAlternates = listOf("ᡃ"),
            upperCaseAlternateHints = listOf("ā")
        ),

        KeyEntry(
            name = "row2_1",
            lowercase = "ᠰ",
            lowerCaseRomanization = "s",
            uppercase = "ᠰ",
            upperCaseRomanization = "s"
        ),

        KeyEntry(
            name = "row2_2",
            lowercase = "ᡑ",
            lowerCaseRomanization = "d",
            uppercase = "ᡑ",
            upperCaseRomanization = "d"
        ),

        KeyEntry(
            name = "row2_3",
            lowercase = "ᡉ",
            lowerCaseRomanization = "ü",
            buttonType_lowerCase = 4,
            uppercase = "ᡉ",
            upperCaseRomanization = "ü",
            buttonType_uppercase = 4,
            lowerCaseAlternates = listOf("ᠹ"),
            lowerCaseAlternateHints = listOf("f"),
            upperCaseAlternates = listOf("ᠹ"),
            upperCaseAlternateHints = listOf("f")
        ),

        KeyEntry(
            name = "row2_4",
            lowercase = "ᡎ",
            lowerCaseRomanization = "g",
            uppercase = "ᡎ",
            upperCaseRomanization = "g",
            lowerCaseAlternates = listOf("ᡘ"),
            lowerCaseAlternateHints = listOf("gh"),
            upperCaseAlternates = listOf("ᡘ"),
            upperCaseAlternateHints = listOf("gh")
        ),

        KeyEntry(
            name = "row2_5",
            lowercase = "ᡈ",
            lowerCaseRomanization = "ö",
            buttonType_lowerCase = 4,
            uppercase = "ᡈ",
            upperCaseRomanization = "ö",
            buttonType_uppercase = 4,
            lowerCaseAlternates = listOf("ᡙ"),
            lowerCaseAlternateHints = listOf("h"),
            upperCaseAlternates = listOf("ᡙ"),
            upperCaseAlternateHints = listOf("h")
        ),

        KeyEntry(
            name = "row2_6",
            lowercase = "ᡓ",
            lowerCaseRomanization = "j",
            uppercase = "ᡓ",
            upperCaseRomanization = "j",
            lowerCaseAlternates = listOf("ᡚ"),
            lowerCaseAlternateHints = listOf("ji"),
            upperCaseAlternates = listOf("ᡚ"),
            upperCaseAlternateHints = listOf("ji")
        ),

        KeyEntry(
            name = "row2_7",
            lowercase = "ᡗ",
            lowerCaseRomanization = "k",
            uppercase = "ᡗ",
            upperCaseRomanization = "k"
        ),

        KeyEntry(
            name = "row2_8",
            lowercase = "ᠯ",
            lowerCaseRomanization = "l",
            uppercase = "ᠯ",
            upperCaseRomanization = "l",
            lowerCaseAlternates = listOf("ᡀ"),
            lowerCaseAlternateHints = listOf("lh"),
            upperCaseAlternates = listOf("ᡀ"),
            upperCaseAlternateHints = listOf("lh")
        ),

        KeyEntry(
            name = "row2_9",
            lowercase = "ᠱ",
            lowerCaseRomanization = "sh",
            buttonType_lowerCase = 5,
            uppercase = "ᠱ",
            upperCaseRomanization = "sh",
            buttonType_uppercase = 5
        )
    )

    val todoRow3: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row3_0",
            lowercase = "ᠽ",
            lowerCaseRomanization = "z",
            uppercase = "ᠽ",
            upperCaseRomanization = "z",
            lowerCaseAlternates = listOf("ᡜ"),
            lowerCaseAlternateHints = listOf("dz"),
            upperCaseAlternates = listOf("ᡜ"),
            upperCaseAlternateHints = listOf("dz")
        ),

        KeyEntry(
            name = "row3_1",
            lowercase = "ᡊ",
            lowerCaseRomanization = "ng",
            buttonType_lowerCase = 5,
            uppercase = "ᡊ",
            upperCaseRomanization = "ng",
            buttonType_uppercase = 5
        ),

        KeyEntry(
            name = "row3_2",
            lowercase = "ᡒ",
            lowerCaseRomanization = "ch",
            buttonType_lowerCase = 5,
            uppercase = "ᡒ",
            upperCaseRomanization = "ch",
            buttonType_uppercase = 5
        ),

        KeyEntry(
            name = "row3_3",
            lowercase = "ᡔ",
            lowerCaseRomanization = "ts",
            buttonType_lowerCase = 5,
            uppercase = "ᡔ",
            upperCaseRomanization = "ts",
            buttonType_uppercase = 5
        ),

        KeyEntry(
            name = "row3_4",
            lowercase = "ᡋ",
            lowerCaseRomanization = "b",
            uppercase = "ᡋ",
            upperCaseRomanization = "b"
        ),

        KeyEntry(
            name = "row3_5",
            lowercase = "ᠨ",
            lowerCaseRomanization = "n",
            uppercase = "ᠨ",
            upperCaseRomanization = "n",
            lowerCaseAlternates = listOf("ᡛ"),
            lowerCaseAlternateHints = listOf("ni"),
            upperCaseAlternates = listOf("ᡛ"),
            upperCaseAlternateHints = listOf("ni")
        ),

        KeyEntry(
            name = "row3_6",
            lowercase = "ᡏ",
            lowerCaseRomanization = "m",
            uppercase = "ᡏ",
            upperCaseRomanization = "m"
        )
    )

    // ---- Old Uyghur ----
    val uyghurRow1: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row1_0",
            lowercase = "𐽷",
            lowerCaseRomanization = "q",
            uppercase = "𐽷",
            upperCaseRomanization = "q"
        ),

        KeyEntry(
            name = "row1_1",
            lowercase = "𐽳",
            lowerCaseRomanization = "w",
            uppercase = "𐽳",
            upperCaseRomanization = "w"
        ),

        KeyEntry(
            name = "row1_2",
            lowercase = "𐽰",
            lowerCaseRomanization = "e",
            uppercase = "𐽰",
            upperCaseRomanization = "e"
        ),

        KeyEntry(
            name = "row1_3",
            lowercase = "𐽾",
            lowerCaseRomanization = "r",
            uppercase = "𐽾",
            upperCaseRomanization = "r"
        ),

        KeyEntry(
            name = "row1_4",
            lowercase = "𐾀",
            lowerCaseRomanization = "t",
            uppercase = "𐾀",
            upperCaseRomanization = "t"
        ),

        KeyEntry(
            name = "row1_5",
            lowercase = "𐽶",
            lowerCaseRomanization = "y",
            uppercase = "𐽶",
            upperCaseRomanization = "y"
        ),

        KeyEntry(
            name = "row1_6",
            lowercase = "𐽳",
            lowerCaseRomanization = "u",
            uppercase = "𐽳",
            upperCaseRomanization = "u"
        ),

        KeyEntry(
            name = "row1_7",
            lowercase = "𐽶",
            lowerCaseRomanization = "i",
            uppercase = "𐽶",
            upperCaseRomanization = "i"
        ),

        KeyEntry(
            name = "row1_8",
            lowercase = "𐽳",
            lowerCaseRomanization = "o",
            uppercase = "𐽳",
            upperCaseRomanization = "o"
        ),

        KeyEntry(
            name = "row1_9",
            lowercase = "𐽼",
            lowerCaseRomanization = "p",
            uppercase = "𐽼",
            upperCaseRomanization = "p"
        )
    )

    val uyghurRow2: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row2_0",
            lowercase = "𐽰",
            lowerCaseRomanization = "a",
            uppercase = "𐽰",
            upperCaseRomanization = "a"
        ),

        KeyEntry(
            name = "row2_1",
            lowercase = "𐽻",
            lowerCaseRomanization = "s",
            uppercase = "𐽻",
            upperCaseRomanization = "s"
        ),

        KeyEntry(
            name = "row2_2",
            lowercase = "𐾀",
            lowerCaseRomanization = "d",
            uppercase = "𐾀",
            upperCaseRomanization = "d"
        ),

        KeyEntry(
            name = "row2_3",
            lowercase = "𐽳",
            lowerCaseRomanization = "ü",
            buttonType_lowerCase = 4,
            uppercase = "𐽳",
            upperCaseRomanization = "ü",
            buttonType_uppercase = 4
        ),

        KeyEntry(
            name = "row2_4",
            lowercase = "𐽲",
            lowerCaseRomanization = "g",
            uppercase = "𐽲",
            upperCaseRomanization = "g"
        ),

        KeyEntry(
            name = "row2_5",
            lowercase = "𐽵",
            lowerCaseRomanization = "h",
            uppercase = "𐽵",
            upperCaseRomanization = "h"
        ),

        KeyEntry(
            name = "row2_6",
            lowercase = "𐾁",
            lowerCaseRomanization = "lş",
            buttonType_lowerCase = 5,
            uppercase = "𐾁",
            upperCaseRomanization = "lş",
            buttonType_uppercase = 5
        ),

        KeyEntry(
            name = "row2_7",
            lowercase = "𐽷",
            lowerCaseRomanization = "k",
            uppercase = "𐽷",
            upperCaseRomanization = "k"
        ),

        KeyEntry(
            name = "row2_8",
            lowercase = "𐽸",
            lowerCaseRomanization = "l",
            uppercase = "𐽸",
            upperCaseRomanization = "l"
        )
    )

    val uyghurRow3: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row3_0",
            lowercase = "𐽴",
            lowerCaseRomanization = "z",
            uppercase = "𐽴",
            upperCaseRomanization = "z"
        ),

        KeyEntry(
            name = "row3_1",
            lowercase = "𐽵",
            lowerCaseRomanization = "x",
            uppercase = "𐽵",
            upperCaseRomanization = "x"
        ),

        KeyEntry(
            name = "row3_2",
            lowercase = "𐽽",
            lowerCaseRomanization = "ç",
            buttonType_lowerCase = 5,
            uppercase = "𐽽",
            upperCaseRomanization = "ç",
            buttonType_uppercase = 5
        ),

        KeyEntry(
            name = "row3_3",
            lowercase = "𐽿",
            lowerCaseRomanization = "ş",
            buttonType_lowerCase = 5,
            uppercase = "𐽿",
            upperCaseRomanization = "ş",
            buttonType_uppercase = 5
        ),

        KeyEntry(
            name = "row3_4",
            lowercase = "𐽱",
            lowerCaseRomanization = "b",
            uppercase = "𐽱",
            upperCaseRomanization = "b"
        ),

        KeyEntry(
            name = "row3_5",
            lowercase = "𐽺",
            lowerCaseRomanization = "n",
            uppercase = "𐽺",
            upperCaseRomanization = "n"
        ),

        KeyEntry(
            name = "row3_6",
            lowercase = "𐽹",
            lowerCaseRomanization = "m",
            uppercase = "𐽹",
            upperCaseRomanization = "m"
        )
    )

    /** What the modifiers key (where Shift would be) offers, as (glyph, name). Rows of the chooser wrap when they do not fit. */
    val mongolianModifiers: List<Pair<String, String>> = listOf("\u180B" to "FVS1", "\u180C" to "FVS2", "\u180D" to "FVS3", "\u180F" to "FVS4", "\u202F" to "NNBSP", "\u200D" to "ZWJ", "\u180E" to "MVS", "\u180A" to "–", "᠂" to ",", "᠃" to ".", "᠄" to ":", "᠅" to "….", "᠁" to "…", "᠀" to "birga", "᠈" to ",", "᠉" to ".", "᠇" to "sibe", "᠆" to "-")
    val todoModifiers: List<Pair<String, String>> = mongolianModifiers
    val uyghurModifiers: List<Pair<String, String>> = listOf("𐾂" to "˙", "𐾃" to "˛", "𐾄" to "¨", "𐾅" to "₂", "𐾆" to "|", "𐾇" to "||", "𐾈" to ":", "𐾉" to "::")
}
