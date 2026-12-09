package org.fcitx.fcitx5.android.input.voice

/** Tap-to-talk starts expanded. Only an explicit user action collapses it. */
enum class CompactVoicePhase {
    Hidden, Starting, Listening, Processing,
    CompactStarting, CompactListening, CompactProcessing;

    val active: Boolean get() = this != Hidden
    val visible: Boolean get() = this == CompactStarting || this == CompactListening || this == CompactProcessing
    val processing: Boolean get() = this == Processing || this == CompactProcessing

    fun minimize(): CompactVoicePhase = when (this) {
        Starting -> CompactStarting
        Listening -> CompactListening
        Processing -> CompactProcessing
        else -> this
    }

    fun expand(): CompactVoicePhase = when (this) {
        CompactStarting -> Starting
        CompactListening -> Listening
        CompactProcessing -> Processing
        else -> this
    }

    fun microphoneOpened(): CompactVoicePhase = when (this) {
        Starting -> Listening
        CompactStarting -> CompactListening
        else -> this
    }

    fun stopRequested(): CompactVoicePhase = when {
        visible -> CompactProcessing
        active -> Processing
        else -> Hidden
    }

    companion object {
        fun start(held: Boolean): CompactVoicePhase = if (held) Hidden else Starting
    }
}
