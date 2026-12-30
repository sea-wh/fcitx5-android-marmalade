package org.fcitx.fcitx5.android.input.preedit

/**
 * T9 composition is a numeric code used only by the pinyin engine.
 * Candidate words are more useful than repeating that code above the keyboard.
 */
internal fun shouldHideT9NumericPreedit(
    isT9Layout: Boolean,
    preedit: String,
    hasPinyinHint: Boolean,
): Boolean =
    // Only suppress the numeric code when a pinyin hint replaces it.
    // On long compositions the engine may provide no hint at all;
    // hiding the code then would leave the preedit row blank.
    isT9Layout &&
        hasPinyinHint &&
        preedit.isNotEmpty() &&
        preedit.all { it in '0'..'9' || it.isWhitespace() }
