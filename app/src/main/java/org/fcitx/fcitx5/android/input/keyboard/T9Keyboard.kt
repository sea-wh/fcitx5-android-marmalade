/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import androidx.constraintlayout.widget.ConstraintLayout
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.KeyState
import org.fcitx.fcitx5.android.core.KeyStates
import org.fcitx.fcitx5.android.core.FcitxKeyMapping
import org.fcitx.fcitx5.android.core.KeySym
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.picker.PickerWindow
import splitties.dimensions.dp
import splitties.views.imageResource

/**
 * A blank first-column cell. The Sogou quick-symbol rail is drawn over the
 * first three rows, with four compact punctuation buttons in that rail.
 */
private class T9RailSpacerKey(width: Float) : KeyDef(
    KeyDef.Appearance.Text(
        displayText = "",
        textSize = 1f,
        percentWidth = width,
        border = KeyDef.Appearance.Border.Off,
        margin = false
    ),
    emptySet()
)

private class T9DigitKey(
    digit: String,
    letters: String,
    percentWidth: Float = 0.22666667f
) : KeyDef(
    if (letters.isEmpty()) KeyDef.Appearance.Text(
        displayText = digit,
        textSize = 22f,
        percentWidth = percentWidth
    ) else KeyDef.Appearance.AltText(
        displayText = letters,
        altText = digit,
        textSize = 21f,
        percentWidth = percentWidth,
        forceTopRight = true
    ),
    setOf(
        Behavior.Press(
            KeyAction.FcitxKeyAction(
                digit,
                states = KeyStates(KeyState.Virtual, KeyState.Alt)
            )
        ),
        Behavior.LongPress(KeyAction.CommitAction(digit))
    )
)

private class T9ZeroKey(width: Float) : KeyDef(
    KeyDef.Appearance.Text(
        displayText = "0",
        textSize = 20f,
        percentWidth = width,
        variant = KeyDef.Appearance.Variant.Normal
    ),
    setOf(Behavior.Press(KeyAction.CommitAction("0")))
)

private class T9TextActionKey(
    label: String,
    action: KeyAction,
    percentWidth: Float,
    longPressAction: KeyAction? = null
) : KeyDef(
    KeyDef.Appearance.Text(
        displayText = label,
        textSize = if (label.length >= 3) 12f else 14f,
        textStyle = android.graphics.Typeface.BOLD,
        percentWidth = percentWidth,
        variant = KeyDef.Appearance.Variant.Alternative
    ),
    setOf(Behavior.Press(action)) +
        listOfNotNull(longPressAction?.let { Behavior.LongPress(it) })
)

@SuppressLint("ViewConstructor")
class T9Keyboard(
    context: Context,
    theme: Theme
) : BaseKeyboard(context, theme, Layout) {

    companion object {
        const val Name = "T9"

        private const val SIDE_WIDTH = 0.16f

        // These are the four quick punctuation shortcuts shown in Sogou's
        // independent left rail; the rail is shorter than the full key area.
        val QuickSymbols = T9SymbolPages.pages.first()

        val Layout: List<List<KeyDef>> = listOf(
            // Left rail spacer, 1-3, delete.
            listOf(
                T9RailSpacerKey(SIDE_WIDTH),
                T9DigitKey("1", ""),
                T9DigitKey("2", "ABC"),
                T9DigitKey("3", "DEF"),
                BackspaceKey(SIDE_WIDTH)
            ),
            // Left rail spacer, 4-6, reset composition.
            listOf(
                T9RailSpacerKey(SIDE_WIDTH),
                T9DigitKey("4", "GHI"),
                T9DigitKey("5", "JKL"),
                T9DigitKey("6", "MNO"),
                T9TextActionKey("重输", KeyAction.ResetCompositionAction, SIDE_WIDTH)
            ),
            // Left rail spacer, 7-9, direct zero.
            listOf(
                T9RailSpacerKey(SIDE_WIDTH),
                T9DigitKey("7", "PQRS"),
                T9DigitKey("8", "TUV"),
                T9DigitKey("9", "WXYZ"),
                T9ZeroKey(SIDE_WIDTH)
            ),
            // Sogou bottom function row: symbols, numeric mode, space, language, enter.
            listOf(
                T9TextActionKey(
                    "符",
                    KeyAction.PickerSwitchAction(PickerWindow.Key.Symbol),
                    SIDE_WIDTH
                ),
                T9TextActionKey(
                    "123",
                    KeyAction.LayoutSwitchAction(T9NumberKeyboard.Name),
                    SIDE_WIDTH
                ),
                SpaceKey(KeyAction.T9SpaceAction),
                T9TextActionKey(
                    "中/英",
                    KeyAction.LangSwitchAction,
                    SIDE_WIDTH,
                    KeyAction.ShowInputMethodPickerAction
                ),
                ReturnKey(SIDE_WIDTH)
            )
        )
    }

    private val quickSymbolRail = T9QuickSymbolRail(context, theme) { symbol ->
        onAction(KeyAction.FcitxKeyAction(symbol))
    }

    fun updatePinyinRail(metadata: String) {
        quickSymbolRail.setPinyinChoices(T9LockProtocol.parse(metadata)) { choice ->
            onAction(KeyAction.SymAction(
                KeySym(T9LockProtocol.KEY_BASE + choice.id),
                KeyStates(KeyState.Virtual, KeyState.Alt)
            ))
        }
    }

    override fun onAttach() {
        super.onAttach()
        quickSymbolRail.resetPage()
    }

    private val voiceIcon = ImageView(context).apply {
        setImageResource(R.drawable.ic_baseline_keyboard_voice_24)
        imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
        contentDescription = context.getString(R.string.start_voice_input)
        isClickable = true
        isFocusable = true
        setOnClickListener {
            keyActionListener?.onKeyAction(
                KeyAction.VoiceInputAction,
                KeyActionListener.Source.Keyboard
            )
        }
        setOnLongClickListener {
            keyActionListener?.onKeyAction(
                KeyAction.VoiceInputSettingsAction,
                KeyActionListener.Source.Keyboard
            )
            true
        }
    }

    init {
        // Four compact punctuation shortcuts occupy the left rail beside the
        // three numeric rows; the fourth shortcut sits above the bottom row.
        addView(
            quickSymbolRail,
            ConstraintLayout.LayoutParams(0, 0).apply {
                leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID
                topToTop = ConstraintLayout.LayoutParams.PARENT_ID
                matchConstraintDefaultWidth = ConstraintLayout.LayoutParams.MATCH_CONSTRAINT_PERCENT
                matchConstraintPercentWidth = SIDE_WIDTH
                matchConstraintDefaultHeight = ConstraintLayout.LayoutParams.MATCH_CONSTRAINT_PERCENT
                matchConstraintPercentHeight = 0.75f
            }
        )

        // The microphone is visually embedded in the wide space bar. The
        // surrounding space-bar area still inserts a normal space.
        addView(
            voiceIcon,
            ConstraintLayout.LayoutParams(dp(22), dp(22)).apply {
                leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID
                rightToRight = ConstraintLayout.LayoutParams.PARENT_ID
                topToTop = ConstraintLayout.LayoutParams.PARENT_ID
                bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
                horizontalBias = 0.5f
                verticalBias = 0.875f
            }
        )
    }

    fun setVoiceInputVisible(visible: Boolean) {
        voiceIcon.visibility = if (visible) View.VISIBLE else View.INVISIBLE
    }

    fun setVoiceListening(listening: Boolean) {
        voiceIcon.setImageResource(
            if (listening) R.drawable.ic_baseline_stop_24
            else R.drawable.ic_baseline_keyboard_voice_24
        )
        voiceIcon.contentDescription = context.getString(
            if (listening) R.string.stop_voice_input else R.string.start_voice_input
        )
    }

    private val returnKey: ImageKeyView by lazy { findViewById(R.id.button_return) }

    override fun onReturnDrawableUpdate(returnDrawable: Int) {
        returnKey.img.imageResource = returnDrawable
    }
}