package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.keyboard.KeyAction
import org.fcitx.fcitx5.android.input.keyboard.KeyDef
import org.fcitx.fcitx5.android.input.keyboard.T9Keyboard
import org.fcitx.fcitx5.android.input.keyboard.T9NumberKeyboard
import org.fcitx.fcitx5.android.input.keyboard.KeyboardLayoutPolicy
import org.fcitx.fcitx5.android.input.keyboard.TextKeyboard
import org.junit.Assert.*
import org.junit.Test

class TextKeyboardLayoutTest {
    @Test fun bothTextLayoutsOpenTheSameNumericTemplate() {
        val numericAction = KeyAction.LayoutSwitchAction(T9NumberKeyboard.Name)
        for (layout in listOf(TextKeyboard.Layout, T9Keyboard.Layout)) {
            assertTrue(layout.last().any { key -> key.behaviors.any {
                it is KeyDef.Behavior.Press && it.action == numericAction
            } })
        }
    }

    @Test fun numericReturnUsesCurrentLanguageAndSavedChineseLayout() {
        val returnAction = KeyAction.LayoutSwitchAction(T9NumberKeyboard.ReturnToText)
        assertTrue(T9NumberKeyboard.Layout.last().any { key -> key.behaviors.any {
            it is KeyDef.Behavior.Press && it.action == returnAction
        } })
        assertEquals(T9Keyboard.Name, KeyboardLayoutPolicy.textLayout("pinyin", "zh_CN", true))
        assertEquals(TextKeyboard.Name, KeyboardLayoutPolicy.textLayout("pinyin", "zh_CN", false))
        assertEquals(TextKeyboard.Name, KeyboardLayoutPolicy.textLayout("keyboard-us", "en", true))
    }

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
