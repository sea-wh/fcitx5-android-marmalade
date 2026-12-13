package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.core.CandidateWord
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CandidateWordIdentityTest {
    @Test fun bulkSnapshotMayOmitCandidateLabel() {
        val displayed = CandidateWord("", "你好", "nǐ hǎo")
        val current = CandidateWord("1", "你好", "nǐ hǎo")
        assertTrue(displayed.matchesCandidateSnapshot(current))
    }

    @Test fun changedCandidateTextIsRejected() {
        val displayed = CandidateWord("1", "你好", "")
        val current = CandidateWord("1", "你们好", "")
        assertFalse(displayed.matchesCandidateSnapshot(current))
    }

    @Test fun changedCandidateCommentIsRejected() {
        val displayed = CandidateWord("1", "你好", "nǐ hǎo")
        val current = CandidateWord("1", "你好", "ní hǎo")
        assertFalse(displayed.matchesCandidateSnapshot(current))
    }

    @Test fun differentExplicitLabelsAreRejected() {
        val displayed = CandidateWord("1", "同词", "")
        val current = CandidateWord("2", "同词", "")
        assertFalse(displayed.matchesCandidateSnapshot(current))
    }

    @Test fun missingCurrentCandidateIsRejected() {
        val displayed = CandidateWord("1", "你好", "")
        assertFalse(displayed.matchesCandidateSnapshot(null))
    }
}
