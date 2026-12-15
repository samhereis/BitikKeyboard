package com.shoktuk.shoktukkeyboard.keyboard

object KeyboardSymbols {
    /** The three rows of the symbols page for a writing system (outside Bitik and Arabic the reversed question mark is a plain "?"). */
    fun rowsFor(ws: com.shoktuk.shoktukkeyboard.project.data.WritingSystem): List<List<KeyboardKey>> {
        val third = if (ws == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Bitik || ws == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Arab) row3
        else row3.map { if (it.name == "?") it.copy(lowercase = "?", uppercase = "?", lowerCaseRomanization = null, upperCaseRomanization = null, lowerCaseHold = null, upperCaseHold = null) else it }
        return listOf(row1, row2, third)
    }

    val row1: List<KeyboardKey> = listOf(
        KeyboardKey(name = "1", lowercase = "1", lowerCaseRomanization = "|", lowerCaseHold = "|", backgroundColorIndexLowercase = 5, uppercase = "1", upperCaseRomanization = "|", upperCaseHold = "|", backgroundColorIndexUppercase = 5),
        KeyboardKey(name = "2", lowercase = "2", lowerCaseRomanization = "@", lowerCaseHold = "@", backgroundColorIndexLowercase = 5, uppercase = "2", upperCaseRomanization = "@", upperCaseHold = "@", backgroundColorIndexUppercase = 5),
        KeyboardKey(name = "3", lowercase = "3", lowerCaseRomanization = "#", lowerCaseHold = "#", backgroundColorIndexLowercase = 5, uppercase = "3", upperCaseRomanization = "#", upperCaseHold = "#", backgroundColorIndexUppercase = 5),
        KeyboardKey(name = "4", lowercase = "4", lowerCaseRomanization = "%", lowerCaseHold = "%", backgroundColorIndexLowercase = 5, uppercase = "4", upperCaseRomanization = "%", upperCaseHold = "%", backgroundColorIndexUppercase = 5),
        KeyboardKey(name = "5", lowercase = "5", lowerCaseRomanization = "&", lowerCaseHold = "&", backgroundColorIndexLowercase = 5, uppercase = "5", upperCaseRomanization = "&", upperCaseHold = "&", backgroundColorIndexUppercase = 5),
        KeyboardKey(name = "6", lowercase = "6", lowerCaseRomanization = "*", lowerCaseHold = "*", backgroundColorIndexLowercase = 5, uppercase = "6", upperCaseRomanization = "*", upperCaseHold = "*", backgroundColorIndexUppercase = 5),
        KeyboardKey(name = "7", lowercase = "7", lowerCaseRomanization = "{", lowerCaseHold = "{", backgroundColorIndexLowercase = 5, uppercase = "7", upperCaseRomanization = "{", upperCaseHold = "{", backgroundColorIndexUppercase = 5),
        KeyboardKey(name = "8", lowercase = "8", lowerCaseRomanization = "}", lowerCaseHold = "}", backgroundColorIndexLowercase = 5, uppercase = "8", upperCaseRomanization = "}", upperCaseHold = "}", backgroundColorIndexUppercase = 5),
        KeyboardKey(name = "9", lowercase = "9", lowerCaseRomanization = "[", lowerCaseHold = "[", backgroundColorIndexLowercase = 5, uppercase = "9", upperCaseRomanization = "[", upperCaseHold = "[", backgroundColorIndexUppercase = 5),
        KeyboardKey(name = "0", lowercase = "0", lowerCaseRomanization = "]", lowerCaseHold = "]", backgroundColorIndexLowercase = 5, uppercase = "0", upperCaseRomanization = "]", upperCaseHold = "]", backgroundColorIndexUppercase = 5),
    )

    val row2: List<KeyboardKey> = listOf(
        KeyboardKey(name = "_", lowercase = "_", uppercase = "_"),
        KeyboardKey(name = ":", lowercase = ":", uppercase = ":"),
        KeyboardKey(name = ";", lowercase = ";", uppercase = ";"),
        KeyboardKey(name = "'", lowercase = "'", uppercase = "'"),
        KeyboardKey(name = "\"", lowercase = "\"", uppercase = "\""),
        KeyboardKey(name = "(", lowercase = "(", uppercase = "("),
        KeyboardKey(name = ")", lowercase = ")", uppercase = ")"),
        KeyboardKey(name = "|", lowercase = "|", uppercase = "|"),
        KeyboardKey(name = "/", lowercase = "/", uppercase = "/"),
        KeyboardKey(name = "\\", lowercase = "\\", uppercase = "\\"),
    )

    val row3: List<KeyboardKey> = listOf(
        KeyboardKey(name = "<", lowercase = "<", uppercase = "<"),
        KeyboardKey(name = ">", lowercase = ">", uppercase = ">"),
        KeyboardKey(name = "-", lowercase = "-", uppercase = "-"),
        KeyboardKey(name = "+", lowercase = "+", uppercase = "+"),
        KeyboardKey(name = "=", lowercase = "=", uppercase = "="),
        KeyboardKey(name = "!", lowercase = "!", uppercase = "!"),
        KeyboardKey(name = "?", lowercase = "⸮", lowerCaseRomanization = "?", lowerCaseHold = "?", uppercase = "⸮", upperCaseRomanization = "?", upperCaseHold = "?"),
    )
}
