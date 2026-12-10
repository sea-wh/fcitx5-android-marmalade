package org.fcitx.fcitx5.android

import android.graphics.Rect
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.recyclerview.widget.RecyclerView
import androidx.test.platform.app.InstrumentationRegistry
import org.fcitx.fcitx5.android.core.CandidateWord
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.keyboard.*
import org.fcitx.fcitx5.android.input.candidates.horizontal.HorizontalCandidateViewAdapter
import org.junit.Assert.*
import org.junit.Test

class T9TouchInteractionTest {
    @Test fun entireSpacebarTapAndHoldRelease() {
        val inst = InstrumentationRegistry.getInstrumentation()
        lateinit var kb: T9Keyboard
        lateinit var registry: LifecycleRegistry
        var x = 0f
        var y = 0f
        val actions = mutableListOf<KeyAction>()
        val finishes = mutableListOf<Pair<Long, Boolean>>()
        var starts = 0
        inst.runOnMainSync {
            val owner = object : LifecycleOwner {
                override val lifecycle: Lifecycle get() = registry
            }
            registry = LifecycleRegistry(owner)
            registry.currentState = Lifecycle.State.RESUMED
            kb = T9Keyboard(inst.targetContext, ThemeManager.activeTheme)
            kb.setViewTreeLifecycleOwner(owner)
            kb.keyActionListener = KeyActionListener { action, _ -> actions.add(action) }
            kb.configureSpaceVoiceHold({ (++starts).toLong() }, { id, cancelled -> finishes.add(id to cancelled) })
            kb.measure(View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(480, View.MeasureSpec.EXACTLY))
            kb.layout(0, 0, 720, 480)
            val space = kb.findViewById<View>(R.id.button_space)
            val rect = Rect(0, 0, space.width, space.height)
            kb.offsetDescendantRectToMyCoords(space, rect)
            assertTrue(rect.width() > 0)
            x = kb.width * 0.5f
            y = kb.height * 0.875f
            assertTrue("Microphone overlay must sit inside the spacebar: $rect", rect.contains(x.toInt(), y.toInt()))
        }
        var down = 0L
        fun send(action: Int, dx: Float = 0f) {
            inst.runOnMainSync {
                val now = SystemClock.uptimeMillis()
                if (action == MotionEvent.ACTION_DOWN) down = now
                val e = MotionEvent.obtain(down, now, action, x + dx, y, 0)
                try { assertTrue(kb.dispatchTouchEvent(e)) } finally { e.recycle() }
            }
        }
        try {
            send(MotionEvent.ACTION_DOWN)
            send(MotionEvent.ACTION_UP)
            SystemClock.sleep(400)
            inst.runOnMainSync {
                assertEquals(listOf(KeyAction.T9SpaceAction), actions)
                assertEquals(0, starts)
                assertTrue(finishes.isEmpty())
            }
            send(MotionEvent.ACTION_DOWN)
            send(MotionEvent.ACTION_MOVE, 12f)
            SystemClock.sleep(500)
            inst.runOnMainSync {
                assertEquals(1, starts)
                assertTrue(finishes.isEmpty())
            }
            send(MotionEvent.ACTION_UP, 12f)
            inst.runOnMainSync {
                assertEquals(listOf(1L to false), finishes)
                assertEquals(listOf(KeyAction.T9SpaceAction), actions)
            }
            send(MotionEvent.ACTION_DOWN)
            SystemClock.sleep(500)
            send(MotionEvent.ACTION_CANCEL)
            inst.runOnMainSync {
                assertEquals(listOf(1L to false, 2L to true), finishes)
                assertEquals(1, actions.size)
            }
        } finally {
            inst.runOnMainSync {
                kb.configureSpaceVoiceHold(null, null)
                registry.currentState = Lifecycle.State.DESTROYED
            }
        }
    }

    @Test fun horizontalCandidatesOnlyNotifyChangedSlots() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val adapter = HorizontalCandidateViewAdapter(ThemeManager.activeTheme)
            val ops = mutableListOf<String>()
            adapter.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
                override fun onChanged() { ops.add("all") }
                override fun onItemRangeChanged(positionStart: Int, itemCount: Int) {
                    ops.add("change:$positionStart:$itemCount")
                }
                override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
                    ops.add("insert:$positionStart:$itemCount")
                }
                override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
                    ops.add("remove:$positionStart:$itemCount")
                }
            })
            fun word(text: String) = CandidateWord("", text, "")
            adapter.updateCandidates(arrayOf(word("你"), word("好"), word("吗")), 3)
            assertEquals(listOf("insert:0:3"), ops)
            ops.clear()
            adapter.updateCandidates(arrayOf(word("你"), word("好"), word("吗")), 3)
            assertTrue(ops.isEmpty())
            adapter.updateCandidates(arrayOf(word("你"), word("好"), word("们")), 3)
            assertEquals(listOf("change:2:1"), ops)
            ops.clear()
            adapter.updateCandidates(arrayOf(word("你"), word("好")), 2)
            assertEquals(listOf("remove:2:1"), ops)
        }
    }
}
