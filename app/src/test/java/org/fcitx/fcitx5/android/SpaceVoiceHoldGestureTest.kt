package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.keyboard.SpaceVoiceHoldGesture
import org.junit.Assert.*
import org.junit.Test

class SpaceVoiceHoldGestureTest {
    @Test fun shortTapDoesNotStartOrStopVoice() {
        val hold = SpaceVoiceHoldGesture()
        hold.down(100f)
        hold.finish(false) { _, _ -> fail("No session was started") }
        assertFalse(hold.triggered)
    }

    @Test fun longPressReleaseFinishesExactlyOnce() {
        val hold = SpaceVoiceHoldGesture()
        hold.down(100f)
        var starts = 0
        hold.trigger { ++starts; 42L }
        hold.trigger { ++starts; 43L }
        val events = mutableListOf<Pair<Long, Boolean>>()
        hold.finish(false) { id, cancelled -> events.add(id to cancelled) }
        hold.finish(true) { id, cancelled -> events.add(id to cancelled) }
        assertEquals(1, starts)
        assertTrue(hold.triggered)
        assertEquals(listOf(42L to false), events)
    }

    @Test fun upwardSwipeCancelsWithoutCommit() {
        val hold = SpaceVoiceHoldGesture()
        hold.down(100f)
        hold.trigger { 42L }
        assertFalse(hold.movedUp(70f, 48f))
        assertTrue(hold.movedUp(52f, 48f))
        val events = mutableListOf<Pair<Long, Boolean>>()
        hold.finish(true) { id, cancelled -> events.add(id to cancelled) }
        hold.finish(false) { id, cancelled -> events.add(id to cancelled) }
        assertEquals(listOf(42L to true), events)
        assertTrue(hold.triggered)
    }

    @Test fun deliberateHorizontalSwipeOnlyBeforeVoiceStarts() {
        val hold = SpaceVoiceHoldGesture()
        hold.down(100f, 100f)
        assertFalse(hold.movedHorizontally(112f, 100f, 24f))
        assertFalse(hold.movedHorizontally(140f, 50f, 24f))
        assertTrue(hold.movedHorizontally(140f, 105f, 24f))
        hold.trigger { 42L }
        assertFalse(hold.movedHorizontally(180f, 100f, 24f))
    }

    @Test fun missingPermissionOrModelDoesNotStopAnotherSession() {
        val hold = SpaceVoiceHoldGesture()
        hold.down(100f)
        hold.trigger { null }
        assertTrue(hold.triggered)
        hold.finish(false) { _, _ -> fail("No owned session") }
        hold.down(100f)
        assertFalse(hold.triggered)
    }
}
