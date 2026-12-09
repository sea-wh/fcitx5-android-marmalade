package org.fcitx.fcitx5.android.input.preedit

/**
 * T9 composition is a numeric code used only by the pinyin engine.
 * Candidate words are more useful than repeating that code above the keyboard.
 */
internal fun shouldHideT9NumericPreedit(
    isT9Layout: Boolean,
    preedit: String,
): Boolean =
    isT9Layout &&
        preedit.isNotEmpty() &&
        preedit.all { it in '0'..'9' || it.isWhitespace() }
