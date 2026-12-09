package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.keyboard.KeyAction
import org.fcitx.fcitx5.android.input.keyboard.KeyDef
import org.fcitx.fcitx5.android.input.keyboard.TextKeyboard
import org.junit.Assert.*
import org.junit.Test

class TextKeyboardLayoutTest {
    @Test fun languageSwitchIsImmediatelyRightOfPeriod() {
        val row = TextKeyboard.Layout.last()
        val periodIndex = row.indexOfFirst {
            (it.appearance as? KeyDef.Appearance.Text)?.displayText == "."
        }
        assertTrue(periodIndex >= 0)
        val languageKey = row[periodIndex + 1]
        assertEquals("中/英", (languageKey.appearance as KeyDef.Appearance.Text).displayText)
        assertTrue(languageKey.behaviors.any {
            it is KeyDef.Behavior.Press && it.action == KeyAction.LangSwitchAction
        })
        assertTrue(languageKey.behaviors.any {
            it is KeyDef.Behavior.LongPress && it.action == KeyAction.ShowInputMethodPickerAction
        })
    }
}
