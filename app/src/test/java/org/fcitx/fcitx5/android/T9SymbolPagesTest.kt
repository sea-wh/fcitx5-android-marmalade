package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.keyboard.T9SymbolPages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class T9SymbolPagesTest {
    @Test fun initialPagePreservesOriginalShortcuts() {
        assertEquals(listOf(",", ".", "?", "!"), T9SymbolPages.pages.first())
        assertTrue(T9SymbolPages.pages.all { it.size == 4 })
        assertEquals(12, T9SymbolPages.pages.flatten().distinct().size)
    }

    @Test fun verticalPagingClampsAtBothEnds() {
        assertEquals(0, T9SymbolPages.next(0, -1))
        assertEquals(1, T9SymbolPages.next(0, 1))
        assertEquals(2, T9SymbolPages.next(1, 1))
        assertEquals(2, T9SymbolPages.next(2, 1))
        assertEquals(1, T9SymbolPages.next(2, -1))
    }
}
