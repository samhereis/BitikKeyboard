package com.shoktuk.shoktukkeyboard.keyboard

import java.util.UUID

data class KeyboardKey(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    var lowercase: String,
    var lowerCaseRomanization: String? = null,
    var lowerCaseRomanization2: String? = null,
    var lowerCaseHold: String? = null,
    var lowerCaseHoldHint: String? = null,
    var backgroundColorIndexLowercase: Int? = 1,
    var backgroundColorIndexLowercaseHold: Int? = 1,
    var uppercase: String,
    var upperCaseRomanization: String? = null,
    var upperCaseRomanization2: String? = null,
    var upperCaseHold: String? = null,
    var upperCaseHoldHint: String? = null,
    var backgroundColorIndexUppercase: Int? = 1,
    var backgroundColorIndexUppercaseHold: Int? = 1,
    /** Everything a long press can pick (the old keyboard's hold popup); [lowerCaseHold] is the first of them. */
    val lowerCaseAlternates: List<String> = emptyList(),
    val upperCaseAlternates: List<String> = emptyList(),
    val lowerCaseAlternateHints: List<String> = emptyList(),
    val upperCaseAlternateHints: List<String> = emptyList()
) {
    init {
        if (backgroundColorIndexLowercase != null && backgroundColorIndexLowercaseHold == null) {
            backgroundColorIndexLowercaseHold = backgroundColorIndexLowercase
        }
        if (backgroundColorIndexUppercase != null && backgroundColorIndexUppercaseHold == null) {
            backgroundColorIndexUppercaseHold = backgroundColorIndexUppercase
        }
    }
}
