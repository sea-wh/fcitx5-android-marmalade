package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.keyboard.BackspaceKey
import org.fcitx.fcitx5.android.input.keyboard.NumberKeyboard
import org.fcitx.fcitx5.android.input.keyboard.T9Keyboard
import org.fcitx.fcitx5.android.input.keyboard.KeyAction
import org.fcitx.fcitx5.android.input.keyboard.KeyDef
import org.fcitx.fcitx5.android.input.keyboard.T9NumberKeyboard
import org.fcitx.fcitx5.android.input.picker.PickerWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class T9NumberKeyboardLayoutTest {
    private fun KeyDef.hasPress(expected: KeyAction) =
        behaviors.any { it is KeyDef.Behavior.Press && it.action == expected }

    @Test fun deleteKeyAlwaysAtTopRightOfNumericRows() {
        listOf(T9Keyboard.Layout, T9NumberKeyboard.Layout, NumberKeyboard.Layout).forEach { layout ->
            assertTrue(layout[0][4] is BackspaceKey)
            assertEquals(1, layout.flatten().count { it is BackspaceKey })
        }
    }

    @Test fun matchesReferenceFiveColumnMatrix() {
        val layout = T9NumberKeyboard.Layout
        assertEquals(4, layout.size)
        assertTrue(layout.all { it.size == 5 })
        layout.forEach { row ->
            assertEquals(1.0, row.sumOf { it.appearance.percentWidth.toDouble() }, 0.001)
        }
        for (row in 0..2) for (column in 1..3) {
            assertTrue(layout[row][column].hasPress(KeyAction.CommitAction((row * 3 + column).toString())))
        }
        assertEquals(listOf("%", ":", "-", "+"), T9NumberKeyboard.QuickSymbols)
        assertTrue(layout[1][4].hasPress(KeyAction.CommitAction(".")))
        assertTrue(layout[2][4].hasPress(KeyAction.CommitAction("@")))
        assertTrue(layout[3][0].hasPress(KeyAction.PickerSwitchAction(PickerWindow.Key.Symbol)))
        assertTrue(layout[3][1].hasPress(KeyAction.LayoutSwitchAction(T9NumberKeyboard.ReturnToText)))
        assertTrue(layout[3][2].hasPress(KeyAction.CommitAction("0")))
        assertTrue(layout[3][3].hasPress(KeyAction.CommitAction(" ")))
    }
}
