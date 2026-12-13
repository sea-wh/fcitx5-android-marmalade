package org.fcitx.fcitx5.android

import kotlinx.coroutines.runBlocking
import org.fcitx.fcitx5.android.input.keyboard.handleT9Space
import org.junit.Assert.assertEquals
import org.junit.Test

class T9SpaceBehaviorTest {
    @Test fun candidateSelectionDoesNotAppendSpace() = runBlocking {
        val text = StringBuilder()
        var preserved = false
        handleT9Space(
            hasComposition = true,
            selectFirst = { text.append("你好"); true },
            preserveComposition = { preserved = true },
            insertSpace = { text.append(" ") }
        )
        assertEquals("你好", text.toString())
        assertEquals(false, preserved)
    }

    @Test fun idlePredictionCandidateIsNotCommittedBySpace() = runBlocking {
        val text = StringBuilder()
        var selected = false
        var preserved = false
        handleT9Space(
            hasComposition = false,
            selectFirst = { selected = true; true },
            preserveComposition = { preserved = true },
            insertSpace = { text.append(" ") }
        )
        assertEquals(false, selected)
        assertEquals(false, preserved)
        assertEquals(" ", text.toString())
    }

    @Test fun noCandidatePreservesTypedCompositionBeforeSpace() = runBlocking {
        val text = StringBuilder("已有文字")
        var selects = 0
        handleT9Space(
            hasComposition = true,
            selectFirst = { selects++; false },
            preserveComposition = { text.append("nihao") },
            insertSpace = { text.append(" ") }
        )
        assertEquals(1, selects)
        assertEquals("已有文字nihao ", text.toString())
    }

    @Test fun repeatedEmptySpaceTapsAreNotLost() = runBlocking {
        val text = StringBuilder()
        repeat(3) {
            handleT9Space(
                hasComposition = false,
                selectFirst = { false },
                preserveComposition = {},
                insertSpace = { text.append(" ") }
            )
        }
        assertEquals("   ", text.toString())
    }
}
