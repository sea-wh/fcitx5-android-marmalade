package org.fcitx.fcitx5.android

import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.fcitx.fcitx5.android.core.CapabilityFlags
import org.fcitx.fcitx5.android.core.Fcitx
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.core.KeyState
import org.junit.Assert.*
import org.junit.Test

/** Real native-engine smoke/latency benchmark. Run on a disposable emulator, not a user's dictionary. */
class T9EnginePerformanceTest {
    @Test fun commonPhrasesAndDigitConsistentHints(): Unit = runBlocking {
        val fcitx = Fcitx(InstrumentationRegistry.getInstrumentation().targetContext)
        val ready = async(start = CoroutineStart.UNDISPATCHED) {
            withTimeout(120000) { fcitx.eventFlow.filterIsInstance<FcitxEvent.ReadyEvent>().first() }
        }
        fcitx.start()
        ready.await()
        val prior = fcitx.enabledIme().map { it.uniqueName }.toTypedArray()
        val samples = mutableListOf<Double>()
        try {
            fcitx.setEnabledIme(arrayOf("pinyin"))
            // The isolated test must create an input context just like the IME service.
            fcitx.activate(android.os.Process.myUid(), "org.fcitx.fcitx5.android.debug.test")
            fcitx.setCapFlags(CapabilityFlags.DefaultFlags)
            fcitx.focus(true)
            fcitx.setCandidatePagingMode(0)
            fcitx.activateIme("pinyin")
            val phrases = listOf("你好" to "nihao", "谢谢" to "xiexie", "中国" to "zhongguo",
                "今天" to "jintian", "明天" to "mingtian", "我们" to "women",
                "可以" to "keyi", "工作" to "gongzuo", "时间" to "shijian", "没有" to "meiyou",
                "朋友" to "pengyou", "输入法" to "shurufa")
            var top1 = 0
            var top5 = 0
            for ((word, pinyin) in phrases) {
                fcitx.reset()
                val code = digits(pinyin)
                for ((index, c) in code.withIndex()) {
                    val started = SystemClock.elapsedRealtimeNanos()
                    fcitx.sendKey(c.toString(), states = KeyState.Virtual.state or KeyState.Alt.state)
                    samples += (SystemClock.elapsedRealtimeNanos() - started) / 1e6
                    val hint = fcitx.inputPanelCached.auxUp.strings.joinToString("")
                    if (hint.isNotBlank()) {
                        assertEquals("Hint must use typed digits: $hint", code.substring(0, index + 1), digits(hint))
                    }
                }
                val candidates = fcitx.getCandidates(0, 10).map { it.text }
                val rank = candidates.indexOf(word) + 1
                if (rank == 1) top1++
                if (rank in 1..5) top5++
                Log.i("T9Bench", "$word code=$code rank=$rank count=${candidates.size}")
                assertTrue("No candidates for $code", candidates.isNotEmpty())
                if (word == "你好") assertTrue("你好 must be available", rank in 1..5)
            }
            // Regression: incomplete syllable should not make the visible pinyin disappear.
            fcitx.reset()
            for (c in "644") fcitx.sendKey(c.toString(), states = KeyState.Virtual.state or KeyState.Alt.state)
            val hint = fcitx.inputPanelCached.auxUp.strings.joinToString("")
            assertTrue("Expected a digit-consistent prefix for 644, got $hint", hint.isNotBlank() && digits(hint) == "644")
            // Regression: lock two or more syllables without committing the first word.
            suspend fun lock(syllable: String) {
                val metadata = fcitx.inputPanelCached.auxDown.toString()
                assertTrue("Missing T9 rail: $metadata", metadata.startsWith("T9LOCK1;"))
                val choice = metadata.removePrefix("T9LOCK1;").split(';')
                    .firstOrNull { it.substringAfter('=') == syllable }
                assertNotNull("Missing syllable $syllable in $metadata", choice)
                fcitx.sendKey(0x0100e000 + choice!!.substringBefore('=').toInt(),
                    states = KeyState.Virtual.state or KeyState.Alt.state)
            }
            for ((word, syllables) in listOf(
                "你好" to listOf("ni", "hao"),
                "输入法" to listOf("shu", "ru", "fa")
            )) {
                fcitx.reset()
                for (c in digits(syllables.joinToString(""))) {
                    fcitx.sendKey(c.toString(), states = KeyState.Virtual.state or KeyState.Alt.state)
                }
                for (syllable in syllables) lock(syllable)
                assertEquals(syllables.joinToString(" "), fcitx.inputPanelCached.auxUp.toString().trim())
                assertTrue("$word missing after locking", fcitx.getCandidates(0, 50).any { it.text == word })
                lock("undo")
                lock(syllables.last())
                assertEquals(syllables.joinToString(" "), fcitx.inputPanelCached.auxUp.toString().trim())
            }
            val sorted = samples.sorted()
            Log.i("T9Bench", "total=${phrases.size} top1=$top1 top5=$top5 keys=${samples.size} medianMs=${sorted[sorted.size/2]} p95Ms=${sorted[(sorted.lastIndex*0.95).toInt()]}")
        } finally {
            fcitx.reset()
            fcitx.focus(false)
            fcitx.deactivate(android.os.Process.myUid())
            fcitx.setEnabledIme(prior)
            fcitx.stop()
        }
    }
    private fun digits(pinyin: String): String = buildString {
        for (c in pinyin.lowercase()) {
            val n = when(c) {
                in 'a'..'c' -> '2'; in 'd'..'f' -> '3'; in 'g'..'i' -> '4'; in 'j'..'l' -> '5'
                in 'm'..'o' -> '6'; in 'p'..'s' -> '7'; in 't'..'v' -> '8'; in 'w'..'z' -> '9'; else -> null
            }
            if (n != null) append(n)
        }
    }
}
