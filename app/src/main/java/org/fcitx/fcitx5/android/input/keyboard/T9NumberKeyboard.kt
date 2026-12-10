/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import androidx.constraintlayout.widget.ConstraintLayout
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.FcitxKeyMapping
import org.fcitx.fcitx5.android.core.KeySym
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.picker.PickerWindow

private class NumericRailSpacer(width: Float) : KeyDef(
    Appearance.Text(
        displayText = "", textSize = 1f, percentWidth = width,
        border = Appearance.Border.Off, margin = false
    ),
    emptySet()
)

private class NumericCommitKey(
    text: String,
    percentWidth: Float,
    alternative: Boolean = false,
    label: String = text
) : KeyDef(
    Appearance.Text(
        displayText = label, textSize = 18f, percentWidth = percentWidth,
        variant = if (alternative) Appearance.Variant.Alternative else Appearance.Variant.Normal
    ),
    setOf(Behavior.Press(KeyAction.CommitAction(text)))
)

private class NumericFunctionKey(
    label: String,
    percentWidth: Float,
    action: KeyAction,
    id: Int = -1
) : KeyDef(
    Appearance.Text(
        displayText = label, textSize = 14f, percentWidth = percentWidth,
        variant = Appearance.Variant.Alternative, viewId = id
    ),
    setOf(Behavior.Press(action))
)

/** Direct numeric keypad, using the same five-column proportions as Chinese T9. */
@SuppressLint("ViewConstructor")
class T9NumberKeyboard(
    context: Context,
    theme: Theme,
) : BaseKeyboard(context, theme, Layout) {
    companion object {
        const val Name = "T9Number"
        const val ReturnToText = "ReturnToText"
        private const val SIDE = 0.16f
        private const val CENTER = 0.22666667f
        val QuickSymbols = listOf("%", ":", "-", "+")

        val Layout: List<List<KeyDef>> = listOf(
            listOf(
                NumericRailSpacer(SIDE),
                NumericCommitKey("1", CENTER),
                NumericCommitKey("2", CENTER),
                NumericCommitKey("3", CENTER),
                BackspaceKey(SIDE)
            ),
            listOf(
                NumericRailSpacer(SIDE),
                NumericCommitKey("4", CENTER),
                NumericCommitKey("5", CENTER),
                NumericCommitKey("6", CENTER),
                NumericCommitKey(".", SIDE, alternative = true, label = "·")
            ),
            listOf(
                NumericRailSpacer(SIDE),
                NumericCommitKey("7", CENTER),
                NumericCommitKey("8", CENTER),
                NumericCommitKey("9", CENTER),
                NumericCommitKey("@", SIDE, alternative = true)
            ),
            listOf(
                NumericFunctionKey("符", SIDE, KeyAction.PickerSwitchAction(PickerWindow.Key.Symbol)),
                NumericFunctionKey("返回", CENTER, KeyAction.LayoutSwitchAction(ReturnToText)),
                NumericCommitKey("0", CENTER),
                NumericFunctionKey("␣", CENTER, KeyAction.CommitAction(" ")),
                NumericFunctionKey("换行", SIDE,
                    KeyAction.SymAction(KeySym(FcitxKeyMapping.FcitxKey_Return)), R.id.button_return)
            )
        )
    }

    private val quickSymbolRail = T9QuickSymbolRail(
        context, theme, pages = listOf(QuickSymbols), showSeparators = false
    ) { symbol -> onAction(KeyAction.CommitAction(symbol)) }

    init {
        addView(quickSymbolRail, ConstraintLayout.LayoutParams(0, 0).apply {
            leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID
            topToTop = ConstraintLayout.LayoutParams.PARENT_ID
            matchConstraintDefaultWidth = ConstraintLayout.LayoutParams.MATCH_CONSTRAINT_PERCENT
            matchConstraintPercentWidth = SIDE
            matchConstraintDefaultHeight = ConstraintLayout.LayoutParams.MATCH_CONSTRAINT_PERCENT
            matchConstraintPercentHeight = 0.75f
        })
    }

    override fun onAttach() {
        super.onAttach()
        quickSymbolRail.resetPage()
    }

    private val returnKey: TextKeyView by lazy { findViewById(R.id.button_return) }

    override fun onReturnDrawableUpdate(returnDrawable: Int) {
        returnKey.mainText.text = when (returnDrawable) {
            R.drawable.ic_baseline_send_24 -> "发送"
            R.drawable.ic_baseline_search_24 -> "搜索"
            R.drawable.ic_baseline_arrow_forward_24 -> "前往"
            R.drawable.ic_baseline_keyboard_tab_24 -> "下一项"
            R.drawable.ic_baseline_keyboard_tab_reverse_24 -> "上一项"
            R.drawable.ic_baseline_done_24 -> "完成"
            else -> "换行"
        }
    }
}
