package com.shoktuk.shoktukkeyboard.keyboard.layouts

import com.shoktuk.shoktukkeyboard.keyboard.KeyEntry
import com.shoktuk.shoktukkeyboard.keyboard.KeyboardLayout

/** Latin (minimal) layout, mirrors iOS KeyboardLetters_Latin. */
object KeyboardLetters_Latin {
    // Highlight tap outputs that differ from US QWERTY at the same position.
    val row1: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row1_0",
            lowercase = "q",
            uppercase = "Q"
        ),
        KeyEntry(
            name = "row1_1",
            lowercase = "ş",
            buttonType_lowerCase = 5,
            lowerCaseRomanization = "w",
            lowerCaseAlternates = listOf("w", "š", "ʃ"),
            uppercase = "Ş",
            buttonType_uppercase = 5,
            upperCaseRomanization = "W",
            upperCaseAlternates = listOf("W", "Š", "Ʃ")
        ),
        KeyEntry(
            name = "row1_2",
            lowercase = "e",
            lowerCaseRomanization = "ə",
            lowerCaseAlternates = listOf("ə", "é", "è", "ê", "ë", "ē", "ė", "ę"),
            uppercase = "E",
            upperCaseRomanization = "Ə",
            upperCaseAlternates = listOf("Ə", "É", "È", "Ê", "Ë", "Ē", "Ė", "Ę")
        ),
        KeyEntry(
            name = "row1_3",
            lowercase = "r",
            lowerCaseAlternates = listOf("ř"),
            uppercase = "R",
            upperCaseAlternates = listOf("Ř")
        ),
        KeyEntry(
            name = "row1_4",
            lowercase = "t",
            lowerCaseAlternates = listOf("ť", "þ"),
            uppercase = "T",
            upperCaseAlternates = listOf("Ť", "Þ")
        ),
        KeyEntry(
            name = "row1_5",
            lowercase = "y",
            lowerCaseAlternates = listOf("ý", "ÿ"),
            uppercase = "Y",
            upperCaseAlternates = listOf("Ý", "Ÿ")
        ),
        KeyEntry(
            name = "row1_6",
            lowercase = "u",
            lowerCaseAlternates = listOf("ū", "ú", "ù", "û", "ů"),
            uppercase = "U",
            upperCaseAlternates = listOf("Ū", "Ú", "Ù", "Û", "Ů")
        ),
        KeyEntry(
            name = "row1_7",
            lowercase = "i",
            lowerCaseAlternates = listOf("í", "ì", "î", "ï", "ī", "į"),
            uppercase = "İ",
            buttonType_uppercase = 4,
            upperCaseAlternates = listOf("Í", "Ì", "Î", "Ï", "Ī", "Į")
        ),
        KeyEntry(
            name = "row1_8",
            lowercase = "o",
            lowerCaseAlternates = listOf("ó", "ò", "ô", "õ", "ø", "ō", "œ"),
            uppercase = "O",
            upperCaseAlternates = listOf("Ó", "Ò", "Ô", "Õ", "Ø", "Ō", "Œ")
        ),
        KeyEntry(
            name = "row1_9",
            lowercase = "p",
            uppercase = "P"
        )
    )

    val row2: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row2_0",
            lowercase = "a",
            lowerCaseAlternates = listOf("ä", "á", "à", "â", "ã", "å", "ā", "æ"),
            uppercase = "A",
            upperCaseAlternates = listOf("Ä", "Á", "À", "Â", "Ã", "Å", "Ā", "Æ")
        ),
        KeyEntry(
            name = "row2_1",
            lowercase = "s",
            lowerCaseAlternates = listOf("ś", "ß"),
            uppercase = "S",
            upperCaseAlternates = listOf("Ś", "ẞ")
        ),
        KeyEntry(
            name = "row2_2",
            lowercase = "d",
            lowerCaseAlternates = listOf("ď", "ð"),
            uppercase = "D",
            upperCaseAlternates = listOf("Ď", "Ð")
        ),
        KeyEntry(
            name = "row2_3",
            lowercase = "ü",
            lowerCaseRomanization = "f",
            buttonType_lowerCase = 4,
            lowerCaseAlternates = listOf("f"),
            uppercase = "Ü",
            upperCaseRomanization = "F",
            buttonType_uppercase = 4,
            upperCaseAlternates = listOf("F")
        ),
        KeyEntry(
            name = "row2_4",
            lowercase = "g",
            lowerCaseAlternates = listOf("ĝ", "ġ", "ģ", "ǧ", "ǵ"),
            uppercase = "G",
            upperCaseAlternates = listOf("Ĝ", "Ġ", "Ģ", "Ǧ", "Ǵ")
        ),
        KeyEntry(
            name = "row2_5",
            lowercase = "ö",
            lowerCaseRomanization = "h",
            buttonType_lowerCase = 4,
            lowerCaseAlternates = listOf("h", "ɵ"),
            uppercase = "Ö",
            upperCaseRomanization = "H",
            buttonType_uppercase = 4,
            upperCaseAlternates = listOf("H", "Ɵ")
        ),
        KeyEntry(
            name = "row2_6",
            lowercase = "j",
            uppercase = "J"
        ),
        KeyEntry(
            name = "row2_7",
            lowercase = "k",
            uppercase = "K"
        ),
        KeyEntry(
            name = "row2_8",
            lowercase = "l",
            lowerCaseAlternates = listOf("ł", "ľ"),
            uppercase = "L",
            upperCaseAlternates = listOf("Ł", "Ľ")
        ),
        KeyEntry(
            name = "row2_9",
            lowercase = "ğ",
            buttonType_lowerCase = 5,
            lowerCaseAlternates = listOf("ƣ", "ɣ"),
            uppercase = "Ğ",
            buttonType_uppercase = 5,
            upperCaseAlternates = listOf("Ƣ", "Ɣ")
        )
    )

    val row3: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row3_0",
            lowercase = "z",
            lowerCaseAlternates = listOf("ž", "ź", "ż"),
            uppercase = "Z",
            upperCaseAlternates = listOf("Ž", "Ź", "Ż")
        ),
        KeyEntry(
            name = "row3_1",
            lowercase = "ñ",
            buttonType_lowerCase = 5,
            lowerCaseRomanization = "x",
            lowerCaseAlternates = listOf("x", "ŋ"),
            uppercase = "Ñ",
            buttonType_uppercase = 5,
            upperCaseRomanization = "X",
            upperCaseAlternates = listOf("X", "Ŋ")
        ),
        KeyEntry(
            name = "row3_2",
            lowercase = "ç",
            buttonType_lowerCase = 5,
            lowerCaseRomanization = "c",
            lowerCaseAlternates = listOf("c"),
            uppercase = "Ç",
            buttonType_uppercase = 5,
            upperCaseRomanization = "C",
            upperCaseAlternates = listOf("C")
        ),
        KeyEntry(
            name = "row3_3",
            lowercase = "ı",
            lowerCaseRomanization = "v",
            buttonType_lowerCase = 4,
            lowerCaseAlternates = listOf("v"),
            uppercase = "I",
            upperCaseRomanization = "V",
            buttonType_uppercase = 4,
            upperCaseAlternates = listOf("V")
        ),
        KeyEntry(
            name = "row3_4",
            lowercase = "b",
            uppercase = "B"
        ),
        KeyEntry(
            name = "row3_5",
            lowercase = "n",
            lowerCaseAlternates = listOf("ń", "ň"),
            uppercase = "N",
            upperCaseAlternates = listOf("Ń", "Ň")
        ),
        KeyEntry(
            name = "row3_6",
            lowercase = "m",
            uppercase = "M"
        )
    )

    fun layout(): KeyboardLayout = KeyboardLayout(
        "latin", "𐱄", "#800d1a", 1, ":",
        listOf(row1, row2, listOf(KeyEntry(name = "Shift", lowercase = "")) + row3 + listOf(KeyEntry(name = "Del", lowercase = "")))
    )
}
