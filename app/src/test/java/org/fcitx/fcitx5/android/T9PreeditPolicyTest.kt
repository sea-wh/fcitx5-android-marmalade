package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.preedit.shouldHideT9NumericPreedit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class T9PreeditPolicyTest {
    @Test
    fun hidesNumericCompositionOnlyInT9Layout() {
        assertTrue(shouldHideT9NumericPreedit(true, "64 426"))
        assertFalse(shouldHideT9NumericPreedit(false, "64 426"))
    }

    @Test
    fun keepsOrdinaryPinyinVisibleWhileHidingT9Digits() {
        assertFalse(shouldHideT9NumericPreedit(true, "ni hao"))
        assertTrue(shouldHideT9NumericPreedit(true, "64 426"))
        assertFalse(shouldHideT9NumericPreedit(true, ""))
    }
}
