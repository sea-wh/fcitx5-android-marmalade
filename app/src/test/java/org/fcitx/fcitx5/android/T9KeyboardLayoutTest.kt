package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.keyboard.KeyAction
import org.fcitx.fcitx5.android.input.keyboard.KeyDef
import org.fcitx.fcitx5.android.input.keyboard.T9Keyboard
import org.fcitx.fcitx5.android.input.keyboard.T9NumberKeyboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class T9KeyboardLayoutTest {

    @Test
    fun chineseKeyboardUsesSogouFourRowMatrixAndLeftQuickSymbolRail() {
        val layout = T9Keyboard.Layout

        assertEquals(4, layout.size)
        assertTrue(layout.all { it.size == 5 })
        layout.take(3).forEachIndexed { index, row ->
            assertEquals("digit row $index must fill the width", 1.0, row.sumOf {
                it.appearance.percentWidth.toDouble()
            }, 0.001)
        }
        assertEquals(listOf(",", ".", "?", "!"), T9Keyboard.QuickSymbols)
    }

    @Test
    fun chineseKeyboardContainsDigitsOneThroughNineAndZeroInSogouPositions() {
        val layout = T9Keyboard.Layout
        val digitKeys = listOf(
            layout[0][1], layout[0][2], layout[0][3],
            layout[1][1], layout[1][2], layout[1][3],
            layout[2][1], layout[2][2], layout[2][3]
        )
        val digits = digitKeys.map {
            val appearance = it.appearance
            if (appearance is KeyDef.Appearance.AltText) appearance.altText
            else (appearance as KeyDef.Appearance.Text).displayText
        }

        assertEquals((1..9).map { it.toString() }, digits)
        val letters = listOf("ABC", "DEF", "GHI", "JKL", "MNO", "PQRS", "TUV", "WXYZ")
        digitKeys.drop(1).forEachIndexed { index, key ->
            val appearance = key.appearance as KeyDef.Appearance.AltText
            assertEquals(letters[index], appearance.displayText)
            assertTrue(appearance.forceTopRight)
        }
        assertEquals("0", (layout[2][4].appearance as KeyDef.Appearance.Text).displayText)
    }

    @Test
    fun bottomFunctionRowMatchesSogouOrderAndKeepsExistingActions() {
        val layout = T9Keyboard.Layout

        assertTrue(
            layout[3][0].hasPressAction(
                KeyAction.PickerSwitchAction(org.fcitx.fcitx5.android.input.picker.PickerWindow.Key.Symbol)
            )
        )
        assertTrue(
            layout[3][1].hasPressAction(
                KeyAction.LayoutSwitchAction(T9NumberKeyboard.Name)
            )
        )
        assertTrue(layout[3][2].hasPressAction(KeyAction.T9SpaceAction))
        assertTrue(layout[3][3].hasPressAction(KeyAction.LangSwitchAction))
        assertTrue(layout[3][4].hasPressAction(KeyAction.SymAction(
            org.fcitx.fcitx5.android.core.KeySym(
                org.fcitx.fcitx5.android.core.FcitxKeyMapping.FcitxKey_Return
            )
        )))
    }

    @Test
    fun spaceActionsAreIndependentForNineAndTwentySixKeys() {
        assertTrue(T9Keyboard.Layout[3][2].hasPressAction(KeyAction.T9SpaceAction))
        val textSpace = org.fcitx.fcitx5.android.input.keyboard.TextKeyboard.Layout[3][2]
        assertTrue(textSpace.hasPressAction(KeyAction.TextSpaceAction))
        assertTrue(!textSpace.hasPressAction(KeyAction.T9SpaceAction))
    }

    @Test
    fun rightRailKeepsDeleteResetAndZeroInSogouPositions() {
        val layout = T9Keyboard.Layout

        assertTrue(layout[1][4].hasPressAction(KeyAction.ResetCompositionAction))
        assertTrue(layout[2][4].hasPressAction(KeyAction.CommitAction("0")))
    }

    @Test
    fun chineseNineKeyDoesNotShowDigitPreviewButRetainsLongPress() {
        for (row in 0..2) {
            for (column in 1..3) {
                val key = T9Keyboard.Layout[row][column]
                val digit = (row * 3 + column).toString()
                assertTrue("No preview popup for digit $digit", key.popup.isNullOrEmpty())
                assertTrue(key.behaviors.any {
                    it is KeyDef.Behavior.LongPress &&
                        it.action == KeyAction.CommitAction(digit)
                })
                assertTrue(key.behaviors.any {
                    it is KeyDef.Behavior.Press &&
                        it.action == KeyAction.FcitxKeyAction(
                            digit,
                            states = org.fcitx.fcitx5.android.core.KeyStates(
                                org.fcitx.fcitx5.android.core.KeyState.Virtual,
                                org.fcitx.fcitx5.android.core.KeyState.Alt
                            )
                        )
                })
            }
        }
    }

    private fun KeyDef.hasPressAction(expected: KeyAction): Boolean =
        behaviors.any { it is KeyDef.Behavior.Press && it.action == expected }
}