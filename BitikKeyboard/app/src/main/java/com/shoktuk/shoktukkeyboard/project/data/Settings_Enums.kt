package com.shoktuk.shoktukkeyboard.project.data

enum class BitikVariant(val id: String) {
    CLASSIC("keyboardVariant_Classic"), Modern("keyboardVariant_Standart"), SAMAGAN("keyboardVariant_Modern");

    companion object {
        const val KEY = "keyboard_variant"
    }
}

enum class BitikDialect(val id: String) {
    Altay("keyboardDialect_Altay"), Orkon("keyboardDialect_Orhon");

    companion object {
        const val KEY = "BitikDialect"
    }
}

enum class TextTranscription(val id: String) {
    On("Жанык"), Off("Өчүк");

    companion object {
        const val KEY = "text_transcription"
    }
}

enum class LetterTranscription(val id: String) {
    On("Жанык"), Off("Өчүк");

    companion object {
        const val KEY = "letter_transcription"
    }
}

/** Whether the alphabets' top bar transcribes what is typed into Bitik. */
enum class BitikTranscriptionAlphabets(val id: String) {
    On("Жанык"), Off("Өчүк");

    companion object {
        const val KEY = "bitik_transcription_alphabets"
    }
}

enum class WordSeparator(val id: String) {
    Off("Жок"), NoSpace("⁚"), SpaceBefore("{ }⁚"), ArroundSpace("{ }⁚{ }");

    companion object {
        const val KEY = "WordSeparator"
    }
}

enum class AJ_Letter_Variant(val id: String) {
    Ach("𐰳"), Jaa("𐰖");

    companion object {
        const val KEY = "AJ_Letter_Variant"
    }
}

enum class ANG_Letter_Variant(val id: String) {
    Off("Off"), On("On");

    companion object {
        const val KEY = "ANG_Letter_Variant"
    }
}

enum class EB_Letter_Variant(val id: String) {
    Default("𐰌"), Second("𐰋");

    companion object {
        const val KEY = "EB_Letter_Variant"
    }
}

enum class EN_Letter_Variant(val id: String) {
    Default("𐰤"), Second("𐰥");

    companion object {
        const val KEY = "EN_Letter_Variant"
    }
}

enum class AS_Letter_Variant(val id: String) {
    Default("𐱂"), Second("𐰽");

    companion object {
        const val KEY = "AS_variant"
    }
}

enum class EK_Letter_Variant(val id: String) {
    Default("𐰚"), Second("𐰛");

    companion object {
        const val KEY = "EK_Letter_Variant"
    }
}

enum class ESH_Letter_Variant(val id: String) {
    Default("𐱁"), Second("𐰿");

    companion object {
        const val KEY = "ESH_Letter_Variant"
    }
}

enum class Latin_Status(val id: String) {
    Off("Өчүк"), On("Жанык");

    companion object {
        const val KEY = "Latin_Status"
    }
}

enum class Latin_Variant(val id: String) {
    minimal("latinAlphabet_Kyrgyz"), full("latinAlphabet_Full");

    companion object {
        const val KEY = "Latin_Variant"
    }
}

enum class Latin_ZH(val id: String) {
    j("j"), c("c");

    companion object {
        const val KEY = "Latin_ZH"
    }
}

enum class Latin_CH(val id: String) {
    cedilla("ç"), c("c");

    companion object {
        const val KEY = "Latin_CH"
    }
}

enum class Latin_NG(val id: String) {
    n("ñ"), ng("ŋ");

    companion object {
        const val KEY = "Latin_NG"
    }
}

enum class Latin_O(val id: String) {
    oUmlaut("ö"), oBarred("ɵ");

    companion object {
        const val KEY = "Latin_O"
    }
}

enum class Arabic_Status(val id: String) {
    Off("Өчүк"), On("Жанык");

    companion object {
        const val KEY = "Arabic_Status"
    }
}

/** Which Arabic keyboard: the Arabic letter order, or the minimal Latin (QWERTY) key positions with the same letters. */
enum class Arabic_Variant(val id: String) {
    Arabic("Arabic"), Qwerty("Qwerty");

    companion object {
        const val KEY = "Arabic_Variant"
    }
}

enum class Mongol_Status(val id: String) {
    Off("Off"), On("On");

    companion object {
        const val KEY = "Mongol_Status"
    }
}

/** Which of the Mongolian family of scripts the "Mongol" keyboard writes. */
enum class Mongol_Variant(val id: String) {
    Mongolian("Mongolian"), Todo("Todo"), OldUyghur("Old Uyghur");

    companion object {
        const val KEY = "Mongol_Variant"
    }
}

enum class Kirilisa_Status(val id: String) {
    Off("Өчүк"), On("Жанык");

    companion object {
        const val KEY = "Kirilisa_Status"
    }
}

/** Key-tap vibration: off or one of three strengths (like iOS №1–№3). `On` is the first strength: it keeps the value saved by older versions. */
enum class Vibrations(val id: String) {
    Off("setting_off"), On("№1"), Second("№2"), Third("№3");

    companion object {
        const val KEY = "Vibrations"
    }
}

enum class Coloring(val id: String) {
    On("Жанык"), Off("Өчүк");

    companion object {
        const val KEY = "Coloring"
    }
}

enum class BitikFont(val id: String) {
    System("bitikFont_System"), Zamanchak("bitikFont_Zamanchak"), Zamanchak2("bitikFont_Zamanchak2");

    companion object {
        const val KEY = "BitikFont"
    }
}

enum class Sounds(val id: String) {
    Off("Өчүк"), On("Жанык");

    companion object {
        const val KEY = "Sounds"
    }
}

enum class WritingSystem(val id: String) {
    Bitik("Bitik"), Latin("latin"), Arab("arabic"), Kiril("kiril"), Mongol("mongol");

    companion object {
        const val KEY = "WritingSystem"
    }
}

enum class NavBarPaddingSolution(val id: String) {
    Solution_Auto("Auto"), Solution_Enable_1("№1"), Solution_Enable_2("№2"), Solution_Enable_Off("№3");

    companion object {
        // Bumped so existing installs also land on the new "Auto" default.
        const val KEY = "NavBarPaddingSolution_3"
    }
}