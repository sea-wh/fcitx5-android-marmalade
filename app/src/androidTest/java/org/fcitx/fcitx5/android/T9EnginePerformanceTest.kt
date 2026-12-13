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
                for (syllable in syllables) {
                    lock(syllable)
                    val firstPage = fcitx.inputPanelCached.auxDown.toString()
                        .removePrefix("T9LOCK1;").split(';').take(4)
                    assertTrue("Undo must be visible on first page: $firstPage",
                        firstPage.any { it == "1023=undo" })
                }
                assertEquals(syllables.joinToString(" "), fcitx.inputPanelCached.auxUp.toString().trim())
                assertTrue("$word missing after locking", fcitx.getCandidates(0, 50).any { it.text == word })
                lock("undo")
                lock(syllables.last())
                assertEquals(syllables.joinToString(" "), fcitx.inputPanelCached.auxUp.toString().trim())
            }
            val sorted = samples.sorted()
            Log.i("T9Bench", "total=${phrases.size} top1=$top1 top5=$top5 keys=${samples.size} medianMs=${sorted[sorted.size/2]} p95Ms=${sorted[(sorted.lastIndex*0.95).toInt()]}")

            // Use varied phrases, not only the original easy two-character words.
            // Record misses rather than hide them or impose an unmeasured target.
            suspend fun measure(group: String, cases: List<Pair<String, String>>, minimumTop20: Int = 0) {
                var first = 0
                var five = 0
                var twenty = 0
                var nonempty = 0
                val timings = mutableListOf<Double>()
                for ((word, spelling) in cases) {
                    fcitx.reset()
                    val code = digits(spelling)
                    for (c in code) {
                        val start = SystemClock.elapsedRealtimeNanos()
                        fcitx.sendKey(c.toString(), states = KeyState.Virtual.state or KeyState.Alt.state)
                        timings += (SystemClock.elapsedRealtimeNanos() - start) / 1e6
                    }
                    val candidates = fcitx.getCandidates(0, 20).map { it.text }
                    val rank = candidates.indexOf(word) + 1
                    if (rank == 1) first++
                    if (rank in 1..5) five++
                    if (rank in 1..20) twenty++
                    if (candidates.isNotEmpty()) nonempty++
                    Log.i("T9Corpus", "$group word=$word code=$code rank=$rank first=${candidates.firstOrNull()}")
                }
                val times = timings.sorted()
                Log.i("T9Corpus", "$group total=${cases.size} top1=$first top5=$five top20=$twenty nonempty=$nonempty medianMs=${times[times.size/2]} p95Ms=${times[(times.lastIndex*0.95).toInt()]}")
                assertTrue("$group top20=$twenty, minimum=$minimumTop20", twenty >= minimumTop20)
            }
            measure("words", listOf(
                "早上好" to "zaoshanghao", "没问题" to "meiwenti",
                "计算机" to "jisuanji", "数据库" to "shujuku",
                "学习" to "xuexi", "手机" to "shouji",
                "山东" to "shandong", "潍坊" to "weifang",
                "开发工程师" to "kaifagongchengshi", "工作顺利" to "gongzuoshunli",
                "测试一下" to "ceshiyixia", "谢谢你" to "xiexieni"
            ))
            measure("sentences", listOf(
                "今天天气不错" to "jintiantianqibucuo",
                "我们明天见" to "womenmingtianjian",
                "我想回家" to "woxianghuijia",
                "你吃饭了吗" to "nichifanlema",
                "输入法很好用" to "shurufahenhaoyong",
                "这个怎么解决" to "zhegezenmejiejue",
                "现在什么情况" to "xianzaishenmeqingkuang",
                "晚上一起吃饭" to "wanshangyiqichifan"
            ))
            measure("initials", listOf(
                "你好" to "nh", "谢谢" to "xx", "中国" to "zg",
                "我们" to "wm", "明天" to "mt", "输入法" to "srf",
                "没问题" to "mwt", "数据库" to "sjk"
            ), minimumTop20 = 8)

            measure("extended_initials", listOf(
                "人工智能" to "rgzn", "软件开发" to "rjkf",
                "中华人民共和国" to "zhrmghg", "工作安排" to "gzap",
                "计算机网络" to "jsjwl", "项目管理" to "xmgl",
                "输入法设置" to "srfsz", "信息技术" to "xxjs"
            ), minimumTop20 = 2)
            measure("correction", listOf(
                "你好" to "njhao", "谢谢" to "xiexiee",
                "明天" to "mngtian", "数据库" to "shujkku",
                "输入法" to "shurufaa"
            ), minimumTop20 = 1)

            // Nine-key space uses the same native select(0) as the first candidate tap.
            fcitx.reset()
            var insertedSpaces = 0
            org.fcitx.fcitx5.android.input.keyboard.handleT9Space(
                hasComposition = fcitx.clientPreeditCached.isNotEmpty() || fcitx.inputPanelCached.preedit.isNotEmpty(),
                selectFirst = { fcitx.select(0) },
                preserveComposition = { fail("Unexpected failed native selection") },
                insertSpace = { insertedSpaces++ }
            )
            assertEquals("No candidates must fall back to one space", 1, insertedSpaces)
            for (c in digits("nihao")) {
                fcitx.sendKey(c.toString(), states = KeyState.Virtual.state or KeyState.Alt.state)
            }
            val firstWord = fcitx.getCandidates(0, 20).first().text
            val spaceCommit = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(5000) { fcitx.eventFlow.filterIsInstance<FcitxEvent.CommitStringEvent>().first() }
            }
            org.fcitx.fcitx5.android.input.keyboard.handleT9Space(
                hasComposition = fcitx.clientPreeditCached.isNotEmpty() || fcitx.inputPanelCached.preedit.isNotEmpty(),
                selectFirst = { fcitx.select(0) },
                preserveComposition = { fail("Unexpected failed native selection") },
                insertSpace = { insertedSpaces++ }
            )
            assertEquals(firstWord, spaceCommit.await().data.text)
            assertEquals("Selection must not append a space", 1, insertedSpaces)
            Log.i("T9Corpus", "space confirms first candidate=$firstWord")
            // A native prediction can be visible after a commit. A second
            // space must not consume it, even if select(0) would succeed.
            var accidentalSelections = 0
            org.fcitx.fcitx5.android.input.keyboard.handleT9Space(
                hasComposition = fcitx.clientPreeditCached.isNotEmpty() || fcitx.inputPanelCached.preedit.isNotEmpty(),
                selectFirst = { accidentalSelections++; fcitx.select(0) },
                preserveComposition = { fail("Idle prediction is not composition") },
                insertSpace = { insertedSpaces++ }
            )
            assertEquals(0, accidentalSelections)
            assertEquals(2, insertedSpaces)

            // Verify selecting a shortcut commits the complete word, not a digit
            // prefix or an unrelated normal-pinyin candidate.
            for ((word, spelling) in listOf("中国" to "zg", "没问题" to "mwt", "工程师" to "gcs")) {
                fcitx.reset()
                for (c in digits(spelling)) {
                    fcitx.sendKey(c.toString(), states = KeyState.Virtual.state or KeyState.Alt.state)
                }
                val candidates = fcitx.getCandidates(0, 20).map { it.text }
                val index = candidates.indexOf(word)
                assertTrue("Missing shortcut $word: $candidates", index in 0..19)
                val committed = async(start = CoroutineStart.UNDISPATCHED) {
                    withTimeout(5000) {
                        fcitx.eventFlow.filterIsInstance<FcitxEvent.CommitStringEvent>().first()
                    }
                }
                assertTrue("Shortcut selection failed: $word", fcitx.select(index))
                assertEquals(word, committed.await().data.text)
                Log.i("T9Corpus", "shortcut commit word=$word rank=${index + 1}")
            }

            // Explicitly exercise real candidate selection, commit and local learning.
            // This only trains the disposable emulator dictionary.
            suspend fun feedLearningWord(): List<String> {
                fcitx.reset()
                for (c in digits("xiexie")) {
                    fcitx.sendKey(c.toString(), states = KeyState.Virtual.state or KeyState.Alt.state)
                }
                return fcitx.getCandidates(0, 20).map { it.text }
            }
            val before = feedLearningWord().indexOf("谢谢") + 1
            repeat(3) {
                val candidates = feedLearningWord()
                val index = candidates.indexOf("谢谢")
                assertTrue("Learning test word missing", index >= 0)
                val committed = async(start = CoroutineStart.UNDISPATCHED) {
                    withTimeout(5000) {
                        fcitx.eventFlow.filterIsInstance<FcitxEvent.CommitStringEvent>().first()
                    }
                }
                assertTrue(fcitx.select(index))
                assertEquals("谢谢", committed.await().data.text)
            }
            val after = feedLearningWord().indexOf("谢谢") + 1
            Log.i("T9Corpus", "learning word=谢谢 before=$before after=$after selections=3")
            assertTrue("Learning must not worsen ranking: $before -> $after", before > 0 && after in 1..before)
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
