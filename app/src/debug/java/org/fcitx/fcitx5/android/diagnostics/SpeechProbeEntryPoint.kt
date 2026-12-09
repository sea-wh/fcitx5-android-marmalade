package org.fcitx.fcitx5.android.diagnostics

import app.marmalade.stt.speech.SpeechEngineManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Debug-only entry point for local instrumentation, not an exported component. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface SpeechProbeEntryPoint {
    fun speechEngineManager(): SpeechEngineManager
}
