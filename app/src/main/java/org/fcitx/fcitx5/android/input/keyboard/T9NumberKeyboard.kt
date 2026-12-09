/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import splitties.views.imageResource

/**
 * Direct numeric 3x4 keypad paired with the predictive [T9Keyboard].
 * Digits are committed as text and never enter the pinyin engine.
 */
private class NumericCommitKey(
    digit: String,
    percentWidth: Float = 0.3333f,
) : KeyDef(
    KeyDef.Appearance.Text(
        displayText = digit,
        textSize = 25f,
        percentWidth = percentWidth,
    ),
    setOf(
        KeyDef.Behavior.Press(KeyAction.CommitAction(digit))
    )
)

@SuppressLint("ViewConstructor")
class T9NumberKeyboard(
    context: Context,
    theme: Theme,
) : BaseKeyboard(context, theme, Layout) {

    companion object {
        const val Name = "T9Number"
        const val ReturnToText = "ReturnToText"

        val Layout: List<List<KeyDef>> = listOf(
            listOf(
                NumericCommitKey("1"),
                NumericCommitKey("2"),
                NumericCommitKey("3"),
            ),
            listOf(
                NumericCommitKey("4"),
                NumericCommitKey("5"),
                NumericCommitKey("6"),
            ),
            listOf(
                NumericCommitKey("7"),
                NumericCommitKey("8"),
                NumericCommitKey("9"),
            ),
            listOf(
                LayoutSwitchKey("返回", ReturnToText, 0.3333f),
                NumericCommitKey("0", 0.3333f),
                BackspaceKey(0.1667f),
                ReturnKey(0.1667f),
            ),
        )
    }

    private val returnKey: ImageKeyView by lazy { findViewById(R.id.button_return) }

    override fun onReturnDrawableUpdate(returnDrawable: Int) {
        returnKey.img.imageResource = returnDrawable
    }
}
