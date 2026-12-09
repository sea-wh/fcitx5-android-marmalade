package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.voice.CompactVoicePhase
import org.junit.Assert.*
import org.junit.Test

class CompactVoicePhaseTest {
    @Test fun tapVoiceStartsExpandedUntilExplicitMinimize() {
        val starting = CompactVoicePhase.start(held = false)
        assertTrue(starting.active)
        assertFalse(starting.visible)
        val listening = starting.microphoneOpened()
        assertEquals(CompactVoicePhase.Listening, listening)
        assertFalse(listening.visible)
        val compact = listening.minimize()
        assertTrue(compact.visible)
        assertEquals(listening, compact.expand())
    }

    @Test fun minimizeWhileStartingPreservesCompactModeWhenMicOpens() {
        val compact = CompactVoicePhase.start(held = false).minimize()
        assertEquals(CompactVoicePhase.CompactStarting, compact)
        assertEquals(CompactVoicePhase.CompactListening, compact.microphoneOpened())
    }

    @Test fun heldSpacebarNeverCollapsesKeyboard() {
        val hidden = CompactVoicePhase.start(held = true)
        assertFalse(hidden.active)
        assertFalse(hidden.visible)
        assertEquals(hidden, hidden.minimize())
        assertEquals(hidden, hidden.microphoneOpened())
        assertEquals(hidden, hidden.stopRequested())
    }

    @Test fun lateMicOpenCannotUndoStopRequest() {
        for (starting in listOf(CompactVoicePhase.Starting, CompactVoicePhase.CompactStarting)) {
            val processing = starting.stopRequested()
            assertTrue(processing.processing)
            assertEquals(starting.visible, processing.visible)
            assertEquals(processing, processing.microphoneOpened())
            assertEquals(processing, processing.stopRequested())
        }
    }

    @Test fun expandAndMinimizeDoNotRestartOrStopRecognition() {
        val phase = CompactVoicePhase.Processing
        assertEquals(phase, phase.minimize().expand())
        assertEquals(CompactVoicePhase.CompactProcessing, phase.minimize())
        assertFalse(CompactVoicePhase.Hidden.minimize().visible)
    }
}
