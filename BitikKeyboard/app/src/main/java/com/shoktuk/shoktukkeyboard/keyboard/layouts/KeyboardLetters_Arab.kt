package com.shoktuk.shoktukkeyboard.keyboard.layouts

import com.shoktuk.shoktukkeyboard.keyboard.KeyEntry
import com.shoktuk.shoktukkeyboard.keyboard.KeyboardLayout

/** Arabic layout, mirrors iOS KeyboardLetters_Arab. */
object KeyboardLetters_Arab {
    // Highlight tap outputs that differ from the standard Arabic positions this layout is based on at the same position.
    // Reference rows: ض ص ث ق ف غ ع ه خ ح ج / ش س ي ب ل ا ت ن م ك ة / ء ظ ط ذ د ز ر و ى.
    val row1: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row1_0",
            lowercase = "ۇ",
            lowerCaseRomanization_Alt = "u",
            buttonType_lowerCase = 4,
            lowerCaseAlternates = listOf("ض", "ۆ", "ۈ", "ۊ"),
            lowerCaseAlternateHints = listOf("ḍ", "ö", "ü", "u"),
            uppercase = "ۇ",
            upperCaseRomanization_Alt = "u",
            buttonType_uppercase = 4,
            upperCaseAlternates = listOf("ض", "ۆ", "ۈ", "ۊ"),
            upperCaseAlternateHints = listOf("ḍ", "ö", "ü", "u")
        ),
        KeyEntry(
            name = "row1_1",
            lowercase = "پ",
            buttonType_lowerCase = 5,
            lowerCaseRomanization_Alt = "p",
            lowerCaseAlternates = listOf("ص", "ݐ", "ڦ"),
            lowerCaseAlternateHints = listOf("ṣ", "p", "p"),
            uppercase = "پ",
            buttonType_uppercase = 5,
            upperCaseRomanization_Alt = "p",
            upperCaseAlternates = listOf("ص", "ݐ", "ڦ"),
            upperCaseAlternateHints = listOf("ṣ", "p", "p")
        ),
        KeyEntry(
            name = "row1_2",
            lowercase = "ۉ",
            lowerCaseRomanization_Alt = "ü",
            buttonType_lowerCase = 4,
            lowerCaseAlternates = listOf("ث"),
            lowerCaseAlternateHints = listOf("ṯ"),
            uppercase = "ۉ",
            upperCaseRomanization_Alt = "ü",
            buttonType_uppercase = 4,
            upperCaseAlternates = listOf("ث"),
            upperCaseAlternateHints = listOf("ṯ")
        ),
        KeyEntry(
            name = "row1_3",
            lowercase = "ق",
            lowerCaseRomanization_Alt = "q",
            lowerCaseAlternates = listOf("ڧ", "ڨ", "ٯ"),
            lowerCaseAlternateHints = listOf("q", "q", "q"),
            uppercase = "ق",
            upperCaseRomanization_Alt = "q",
            upperCaseAlternates = listOf("ڧ", "ڨ", "ٯ"),
            upperCaseAlternateHints = listOf("q", "q", "q")
        ),
        KeyEntry(
            name = "row1_4",
            lowercase = "ف",
            lowerCaseRomanization_Alt = "f",
            lowerCaseAlternates = listOf("ڣ"),
            lowerCaseAlternateHints = listOf("f"),
            uppercase = "ف",
            upperCaseRomanization_Alt = "f",
            upperCaseAlternates = listOf("ڣ"),
            upperCaseAlternateHints = listOf("f")
        ),
        KeyEntry(
            name = "row1_5",
            lowercase = "ڭ",
            buttonType_lowerCase = 5,
            lowerCaseRomanization_Alt = "ñ",
            lowerCaseAlternates = listOf("غ", "ݣ"),
            lowerCaseAlternateHints = listOf("ġ", "ñ"),
            uppercase = "ڭ",
            buttonType_uppercase = 5,
            upperCaseRomanization_Alt = "ñ",
            upperCaseAlternates = listOf("غ", "ݣ"),
            upperCaseAlternateHints = listOf("ġ", "ñ")
        ),
        KeyEntry(
            name = "row1_6",
            lowercase = "ع",
            lowerCaseRomanization_Alt = "ğ",
            lowerCaseAlternates = listOf("ڠ", "ݝ"),
            lowerCaseAlternateHints = listOf("ng", "ng"),
            uppercase = "ع",
            upperCaseRomanization_Alt = "ğ",
            upperCaseAlternates = listOf("ڠ", "ݝ"),
            upperCaseAlternateHints = listOf("ng", "ng")
        ),
        KeyEntry(
            name = "row1_7",
            lowercase = "ە",
            lowerCaseRomanization_Alt = "e",
            buttonType_lowerCase = 4,
            lowerCaseAlternates = listOf("ه", "ھ", "ہ", "ۀ"),
            lowerCaseAlternateHints = listOf("h", "h", "h", "h"),
            uppercase = "ە",
            upperCaseRomanization_Alt = "e",
            buttonType_uppercase = 4,
            upperCaseAlternates = listOf("ه", "ھ", "ہ", "ۀ"),
            upperCaseAlternateHints = listOf("h", "h", "h", "h")
        ),
        KeyEntry(
            name = "row1_8",
            lowercase = "ۋ",
            buttonType_lowerCase = 5,
            lowerCaseRomanization_Alt = "v",
            lowerCaseAlternates = listOf("خ", "ڤ", "ڥ"),
            lowerCaseAlternateHints = listOf("ḫ", "v", "v"),
            uppercase = "ۋ",
            buttonType_uppercase = 5,
            upperCaseRomanization_Alt = "v",
            upperCaseAlternates = listOf("خ", "ڤ", "ڥ"),
            upperCaseAlternateHints = listOf("ḫ", "v", "v")
        ),
        KeyEntry(
            name = "row1_9",
            lowercase = "ح",
            lowerCaseRomanization_Alt = "ḥ",
            uppercase = "ح",
            upperCaseRomanization_Alt = "ḥ"
        ),
        KeyEntry(
            name = "row1_10",
            lowercase = "ج",
            lowerCaseRomanization_Alt = "j",
            lowerCaseAlternates = listOf("ڃ", "ڄ", "ځ", "ڂ"),
            lowerCaseAlternateHints = listOf("c", "j", "j", "x"),
            uppercase = "ج",
            upperCaseRomanization_Alt = "j",
            upperCaseAlternates = listOf("ڃ", "ڄ", "ځ", "ڂ"),
            upperCaseAlternateHints = listOf("c", "j", "j", "x")
        )
    )

    val row2: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row2_0",
            lowercase = "ش",
            lowerCaseRomanization_Alt = "š",
            lowerCaseAlternates = listOf("ڛ", "ڜ"),
            lowerCaseAlternateHints = listOf("s", "ş"),
            uppercase = "ش",
            upperCaseRomanization_Alt = "š",
            upperCaseAlternates = listOf("ڛ", "ڜ"),
            upperCaseAlternateHints = listOf("s", "ş")
        ),
        KeyEntry(
            name = "row2_1",
            lowercase = "س",
            lowerCaseRomanization_Alt = "s",
            lowerCaseAlternates = listOf("ڛ", "ڝ"),
            lowerCaseAlternateHints = listOf("s", "s"),
            uppercase = "س",
            upperCaseRomanization_Alt = "s",
            upperCaseAlternates = listOf("ڛ", "ڝ"),
            upperCaseAlternateHints = listOf("s", "s")
        ),
        KeyEntry(
            name = "row2_2",
            lowercase = "ي",
            lowerCaseRomanization_Alt = "y",
            lowerCaseAlternates = listOf("ی", "ێ", "ې", "ۍ", "ے"),
            lowerCaseAlternateHints = listOf("y", "e", "e", "y", "y"),
            uppercase = "ي",
            upperCaseRomanization_Alt = "y",
            upperCaseAlternates = listOf("ی", "ێ", "ې", "ۍ", "ے"),
            upperCaseAlternateHints = listOf("y", "e", "e", "y", "y")
        ),
        KeyEntry(
            name = "row2_3",
            lowercase = "ب",
            lowerCaseRomanization_Alt = "b",
            lowerCaseAlternates = listOf("ٻ", "ڀ", "ٽ"),
            lowerCaseAlternateHints = listOf("b", "b", "t"),
            uppercase = "ب",
            upperCaseRomanization_Alt = "b",
            upperCaseAlternates = listOf("ٻ", "ڀ", "ٽ"),
            upperCaseAlternateHints = listOf("b", "b", "t")
        ),
        KeyEntry(
            name = "row2_4",
            lowercase = "ل",
            lowerCaseRomanization_Alt = "l",
            lowerCaseAlternates = listOf("ڵ", "ڶ", "ڷ"),
            lowerCaseAlternateHints = listOf("l", "l", "l"),
            uppercase = "ل",
            upperCaseRomanization_Alt = "l",
            upperCaseAlternates = listOf("ڵ", "ڶ", "ڷ"),
            upperCaseAlternateHints = listOf("l", "l", "l")
        ),
        KeyEntry(
            name = "row2_5",
            lowercase = "ا",
            lowerCaseRomanization_Alt = "a",
            lowerCaseAlternates = listOf("أ", "إ", "آ", "ٱ", "ٲ", "ٳ"),
            lowerCaseAlternateHints = listOf("ʾa", "ʾi", "ʾā", "a", "a", "a"),
            uppercase = "ا",
            upperCaseRomanization_Alt = "a",
            upperCaseAlternates = listOf("أ", "إ", "آ", "ٱ", "ٲ", "ٳ"),
            upperCaseAlternateHints = listOf("ʾa", "ʾi", "ʾā", "a", "a", "a")
        ),
        KeyEntry(
            name = "row2_6",
            lowercase = "ت",
            lowerCaseRomanization_Alt = "t",
            lowerCaseAlternates = listOf("ٹ", "ټ"),
            lowerCaseAlternateHints = listOf("t", "t"),
            uppercase = "ت",
            upperCaseRomanization_Alt = "t",
            upperCaseAlternates = listOf("ٹ", "ټ"),
            upperCaseAlternateHints = listOf("t", "t")
        ),
        KeyEntry(
            name = "row2_7",
            lowercase = "ن",
            lowerCaseRomanization_Alt = "n",
            lowerCaseAlternates = listOf("ں", "ڻ", "ڼ", "ڽ"),
            lowerCaseAlternateHints = listOf("n", "n", "n", "n"),
            uppercase = "ن",
            upperCaseRomanization_Alt = "n",
            upperCaseAlternates = listOf("ں", "ڻ", "ڼ", "ڽ"),
            upperCaseAlternateHints = listOf("n", "n", "n", "n")
        ),
        KeyEntry(
            name = "row2_8",
            lowercase = "م",
            lowerCaseRomanization_Alt = "m",
            uppercase = "م",
            upperCaseRomanization_Alt = "m"
        ),
        KeyEntry(
            name = "row2_9",
            lowercase = "ك",
            lowerCaseRomanization_Alt = "k",
            lowerCaseAlternates = listOf("ک", "ګ", "ڪ", "ݢ"),
            lowerCaseAlternateHints = listOf("k", "k", "k", "g"),
            uppercase = "ك",
            upperCaseRomanization_Alt = "k",
            upperCaseAlternates = listOf("ک", "ګ", "ڪ", "ݢ"),
            upperCaseAlternateHints = listOf("k", "k", "k", "g")
        ),
        KeyEntry(
            name = "row2_10",
            lowercase = "چ",
            buttonType_lowerCase = 5,
            lowerCaseRomanization_Alt = "ç",
            lowerCaseAlternates = listOf("ة", "ڇ", "ڿ", "ݘ"),
            lowerCaseAlternateHints = listOf("ẗ", "ç", "c", "c"),
            uppercase = "چ",
            buttonType_uppercase = 5,
            upperCaseRomanization_Alt = "ç",
            upperCaseAlternates = listOf("ة", "ڇ", "ڿ", "ݘ"),
            upperCaseAlternateHints = listOf("ẗ", "ç", "c", "c")
        )
    )

    val row3: List<KeyEntry> = listOf(
        KeyEntry(
            name = "row3_0",
            lowercase = "َ",
            buttonType_lowerCase = 1,
            lowerCaseAlternates = listOf("ُ", "ِ", "ّ", "ْ", "ً", "ٌ", "ٍ", "ٰ", "ٓ"),
            lowerCaseAlternateHints = listOf("u", "i", "×2", "∅", "-an", "-un", "-in", "ā", "ʼā"),
            uppercase = "َ",
            buttonType_uppercase = 1,
            upperCaseAlternates = listOf("ُ", "ِ", "ّ", "ْ", "ً", "ٌ", "ٍ", "ٰ", "ٓ"),
            upperCaseAlternateHints = listOf("u", "i", "×2", "∅", "-an", "-un", "-in", "ā", "ʼā")
        ),
        KeyEntry(
            name = "row3_1",
            lowercase = "گ",
            buttonType_lowerCase = 5,
            lowerCaseRomanization_Alt = "g",
            lowerCaseAlternates = listOf("ظ", "ڳ", "ڲ", "ڰ", "ڴ"),
            lowerCaseAlternateHints = listOf("ẓ", "g", "g", "g", "g"),
            uppercase = "گ",
            buttonType_uppercase = 5,
            upperCaseRomanization_Alt = "g",
            upperCaseAlternates = listOf("ظ", "ڳ", "ڲ", "ڰ", "ڴ"),
            upperCaseAlternateHints = listOf("ẓ", "g", "g", "g", "g")
        ),
        KeyEntry(
            name = "row3_2",
            lowercase = "ۅ",
            lowerCaseRomanization_Alt = "ö",
            buttonType_lowerCase = 4,
            lowerCaseAlternates = listOf("ط"),
            lowerCaseAlternateHints = listOf("ṭ"),
            uppercase = "ۅ",
            upperCaseRomanization_Alt = "ö",
            buttonType_uppercase = 4,
            upperCaseAlternates = listOf("ط"),
            upperCaseAlternateHints = listOf("ṭ")
        ),
        KeyEntry(
            name = "row3_3",
            lowercase = "ئ",
            lowerCaseRomanization_Alt = "i",
            buttonType_lowerCase = 5,
            lowerCaseAlternates = listOf("ذ", "ء", "ٸ"),
            lowerCaseAlternateHints = listOf("ḏ", "ʾ", "ʾy"),
            uppercase = "ئ",
            upperCaseRomanization_Alt = "i",
            buttonType_uppercase = 5,
            upperCaseAlternates = listOf("ذ", "ء", "ٸ"),
            upperCaseAlternateHints = listOf("ḏ", "ʾ", "ʾy")
        ),
        KeyEntry(
            name = "row3_4",
            lowercase = "د",
            lowerCaseRomanization_Alt = "d",
            lowerCaseAlternates = listOf("ڈ", "ڌ", "ڍ", "ڎ"),
            lowerCaseAlternateHints = listOf("d", "d", "d", "z"),
            uppercase = "د",
            upperCaseRomanization_Alt = "d",
            upperCaseAlternates = listOf("ڈ", "ڌ", "ڍ", "ڎ"),
            upperCaseAlternateHints = listOf("d", "d", "d", "z")
        ),
        KeyEntry(
            name = "row3_5",
            lowercase = "ز",
            lowerCaseRomanization_Alt = "z",
            lowerCaseAlternates = listOf("ژ", "ڗ", "ڙ", "ۯ"),
            lowerCaseAlternateHints = listOf("j", "z", "r", "z"),
            uppercase = "ز",
            upperCaseRomanization_Alt = "z",
            upperCaseAlternates = listOf("ژ", "ڗ", "ڙ", "ۯ"),
            upperCaseAlternateHints = listOf("j", "z", "r", "z")
        ),
        KeyEntry(
            name = "row3_6",
            lowercase = "ر",
            lowerCaseRomanization_Alt = "r",
            lowerCaseAlternates = listOf("ڑ", "ړ", "ڕ"),
            lowerCaseAlternateHints = listOf("r", "r", "r"),
            uppercase = "ر",
            upperCaseRomanization_Alt = "r",
            upperCaseAlternates = listOf("ڑ", "ړ", "ڕ"),
            upperCaseAlternateHints = listOf("r", "r", "r")
        ),
        KeyEntry(
            name = "row3_7",
            lowercase = "و",
            lowerCaseRomanization_Alt = "o",
            lowerCaseAlternates = listOf("ؤ", "ٷ", "ٶ", "ۄ"),
            lowerCaseAlternateHints = listOf("ʾw", "u", "ö", "u"),
            uppercase = "و",
            upperCaseRomanization_Alt = "o",
            upperCaseAlternates = listOf("ؤ", "ٷ", "ٶ", "ۄ"),
            upperCaseAlternateHints = listOf("ʾw", "u", "ö", "u")
        ),
        KeyEntry(
            name = "row3_8",
            lowercase = "ى",
            lowerCaseRomanization_Alt = "ı",
            lowerCaseAlternates = listOf("ی", "ې"),
            lowerCaseAlternateHints = listOf("y", "e"),
            uppercase = "ى",
            upperCaseRomanization_Alt = "ı",
            upperCaseAlternates = listOf("ی", "ې"),
            upperCaseAlternateHints = listOf("y", "e")
        )
    )

    fun layout(): KeyboardLayout = KeyboardLayout(
        "arabic", "𐱄", "#800d1a", 1, ":",
        listOf(row1, row2, listOf(KeyEntry(name = "Shift", lowercase = "")) + row3 + listOf(KeyEntry(name = "Del", lowercase = "")))
    )
}
