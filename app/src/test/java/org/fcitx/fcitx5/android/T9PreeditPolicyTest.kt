package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.preedit.shouldHideT9NumericPreedit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class T9PreeditPolicyTest {
    @Test
    fun hidesNumericCompositionOnlyInT9Layout() {
        assertTrue(shouldHideT9NumericPreedit(true, "64 426", hasPinyinHint = true))
        assertFalse(shouldHideT9NumericPreedit(false, "64 426", hasPinyinHint = true))
    }

    @Test
    fun keepsOrdinaryPinyinVisibleWhileHidingT9Digits() {
        assertFalse(shouldHideT9NumericPreedit(true, "ni hao", hasPinyinHint = true))
        assertTrue(shouldHideT9NumericPreedit(true, "64 426", hasPinyinHint = true))
        assertFalse(shouldHideT9NumericPreedit(true, "", hasPinyinHint = true))
    }

    @Test
    fun keepsNumericCompositionVisibleWhenNoPinyinHint() {
        // Long T9 compositions may have no auxUp hint; the code must
        // stay visible instead of leaving a blank preedit row.
        assertFalse(shouldHideT9NumericPreedit(true, "6442664342664342", hasPinyinHint = false))
    }
}
