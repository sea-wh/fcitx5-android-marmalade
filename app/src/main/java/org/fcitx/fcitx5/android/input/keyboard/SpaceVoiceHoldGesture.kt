package org.fcitx.fcitx5.android.input.keyboard

/** Tracks ownership of one push-to-talk session, independently of Android touch dispatch. */
internal class SpaceVoiceHoldGesture {
    private var startY = 0f
    private var sessionId: Long? = null
    var triggered = false
        private set

    fun down(y: Float) {
        startY = y
        triggered = false
        sessionId = null
    }

    fun trigger(start: () -> Long?) {
        if (triggered) return
        triggered = true
        sessionId = start()
    }

    fun movedUp(y: Float, threshold: Float): Boolean = startY - y >= threshold

    fun finish(cancelled: Boolean, finishSession: (Long, Boolean) -> Unit) {
        val id = sessionId ?: return
        sessionId = null
        finishSession(id, cancelled)
    }
}
