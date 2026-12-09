package org.fcitx.fcitx5.android

import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import app.marmalade.stt.speech.ListenSurface
import app.marmalade.stt.speech.MicCapture
import app.marmalade.stt.speech.SttEvent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.fcitx.fcitx5.android.diagnostics.SpeechProbeEntryPoint
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

/** Real installed recognizer, synthetic silence only. Does not open the physical microphone. */
class VoiceStartupPerformanceTest {
    @Test fun coldAndWarmStartup(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val start = SystemClock.elapsedRealtime()
        val manager = EntryPointAccessors.fromApplication(context, SpeechProbeEntryPoint::class.java)
            .speechEngineManager()
        val initMs = SystemClock.elapsedRealtime() - start
        assertTrue("Install the selected voice model before running this test", manager.isReady())
        manager.releaseModel()
        Log.i("VoiceBench", "engine=${manager.activeEngine.value.id} providerMs=$initMs idlePssKiB=${Debug.getPss()}")
        val hold = manager.hold(preload = false)
        try {
            for (phase in listOf("cold", "warm")) {
                val started = SystemClock.elapsedRealtime()
                var micMs = -1L
                var readyMs = -1L
                var readyPss = -1L
                withTimeout(90000) {
                    manager.listen(ListenSurface.KEYBOARD, requestedAt = started,
                        audioInput = { hopSamples ->
                            object : MicCapture {
                                private val closed = AtomicBoolean(false)
                                override val live = false
                                override val hops = flow {
                                    while (!closed.get()) {
                                        emit(FloatArray(hopSamples))
                                        delay(20)
                                    }
                                }
                                override fun close() { closed.set(true) }
                            }
                        }, manualStop = true)
                        .flowOn(Dispatchers.Default)
                        .collect { event ->
                            when(event) {
                                SttEvent.Listening -> micMs = SystemClock.elapsedRealtime() - started
                                SttEvent.Ready -> {
                                    readyMs = SystemClock.elapsedRealtime() - started
                                    readyPss = Debug.getPss()
                                    manager.stop()
                                }
                                is SttEvent.Error -> fail("Voice startup failed: ${event.kind}")
                                else -> Unit
                            }
                        }
                }
                assertTrue("$phase recognizer never became ready", readyMs >= 0)
                Log.i("VoiceBench", "$phase syntheticMicMs=$micMs readyMs=$readyMs readyPssKiB=$readyPss")
            }
        } finally {
            hold.close()
            manager.releaseModel()
        }
        Log.i("VoiceBench", "releasedPssKiB=${Debug.getPss()}")
    }
}
