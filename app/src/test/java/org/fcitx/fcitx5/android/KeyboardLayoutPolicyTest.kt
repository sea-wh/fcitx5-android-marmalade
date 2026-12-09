package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.keyboard.KeyboardLayoutPolicy
import org.fcitx.fcitx5.android.input.keyboard.T9Keyboard
import org.fcitx.fcitx5.android.input.keyboard.TextKeyboard
import org.fcitx.fcitx5.android.input.keyboard.T9NumberKeyboard
import org.fcitx.fcitx5.android.input.keyboard.KeyDef
import org.fcitx.fcitx5.android.input.keyboard.KeyAction
import org.junit.Assert.*
import org.junit.Test

class KeyboardLayoutPolicyTest {
    @Test fun chineseLayoutIsIndependentOfEnglish() {
        for (nine in listOf(true, false)) {
            assertEquals(if (nine) T9Keyboard.Name else TextKeyboard.Name,
                KeyboardLayoutPolicy.textLayout("pinyin", "zh_CN", nine))
            assertEquals(TextKeyboard.Name,
                KeyboardLayoutPolicy.textLayout("keyboard-us", "en", nine))
        }
    }

    @Test fun languageToggleReturnsToSavedChineseLayout() {
        val english = KeyboardLayoutPolicy.oppositeEngine("pinyin")
        assertEquals("keyboard-us", english)
        val chinese = KeyboardLayoutPolicy.oppositeEngine(english!!)
        assertEquals("pinyin", chinese)
        assertEquals(TextKeyboard.Name, KeyboardLayoutPolicy.textLayout(chinese!!, "zh", false))
        assertEquals(T9Keyboard.Name, KeyboardLayoutPolicy.textLayout(chinese, "zh", true))
    }

    @Test fun otherChineseEnginesDoNotReceiveT9DigitKeys() {
        assertEquals(TextKeyboard.Name, KeyboardLayoutPolicy.textLayout("wubi", "zh_CN", true))
        assertNull(KeyboardLayoutPolicy.oppositeEngine("wubi"))
    }

    @Test fun numericReturnResolvesCurrentTextLanguageInsteadOfForcingT9() {
        assertTrue(T9NumberKeyboard.Layout.last().first().behaviors.any {
            it is KeyDef.Behavior.Press &&
                it.action == KeyAction.LayoutSwitchAction(T9NumberKeyboard.ReturnToText)
        })
    }
}
