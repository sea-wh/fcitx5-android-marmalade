package org.fcitx.fcitx5.android.input.handwriting

import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.CapabilityFlag
import org.fcitx.fcitx5.android.core.CapabilityFlags
import org.fcitx.fcitx5.android.core.FcitxKeyMapping
import org.fcitx.fcitx5.android.core.KeyStates
import org.fcitx.fcitx5.android.core.KeySym
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcastReceiver
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.input.dependency.theme
import org.fcitx.fcitx5.android.input.keyboard.KeyboardWindow
import org.fcitx.fcitx5.android.input.wm.EssentialWindow
import org.fcitx.fcitx5.android.input.wm.InputWindow
import org.fcitx.fcitx5.android.input.wm.InputWindowManager
import org.mechdancer.dependency.manager.must

/** Handwriting remains in the IME, with explicit candidate selection and no auto-commit. */
class HandwritingWindow : InputWindow.ExtendedInputWindow<HandwritingWindow>(),
    EssentialWindow, InputBroadcastReceiver {
    companion object : EssentialWindow.Key
    override val key: EssentialWindow.Key get() = HandwritingWindow
    override val title: String get() = context.getString(R.string.layout_handwriting)
    private val service by manager.inputMethodService()
    private val theme by manager.theme()
    private val windowManager: InputWindowManager by manager.must()
    private lateinit var canvas: HandwritingCanvas
    private lateinit var candidates: LinearLayout
    private var job: Job? = null
    private var active = false
    private var generation = 0L

    private fun dp(n: Int) = (context.resources.displayMetrics.density * n + 0.5f).toInt()

    private fun label(value: String, size: Float = 18f) = TextView(context).apply {
        text = value
        textSize = size
        gravity = Gravity.CENTER
        setTextColor(theme.keyTextColor)
        setPadding(dp(10), 0, dp(10), 0)
    }

    private fun showStatus(res: Int) {
        candidates.removeAllViews()
        candidates.addView(label(context.getString(res), 14f), LinearLayout.LayoutParams(-2, -1))
    }

    private fun updateRecognition(ready: Boolean) {
        job?.cancel()
        val id = ++generation
        if (!active) return
        showStatus(R.string.handwriting_hint)
        if (!ready) return
        val points = canvas.snapshot()
        if (points.isEmpty()) return
        job = service.lifecycleScope.launch {
            delay(350)
            showStatus(R.string.handwriting_recognizing)
            try {
                val results = withContext(Dispatchers.Default) {
                    HandwritingRecognizer.recognize(context.applicationContext, points)
                }
                if (!active || id != generation) return@launch
                if (results.isEmpty()) {
                    showStatus(R.string.handwriting_no_candidates)
                } else {
                    candidates.removeAllViews()
                    for (result in results) {
                        val item = label(result, 22f).apply {
                            minWidth = dp(42)
                            isClickable = true
                            setOnClickListener {
                                if (active && id == generation) {
                                    service.commitText(result)
                                    canvas.clearInk()
                                }
                            }
                        }
                        candidates.addView(item, LinearLayout.LayoutParams(-2, -1))
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                if (active && id == generation) showStatus(R.string.handwriting_error)
            } catch (_: LinkageError) {
                if (active && id == generation) showStatus(R.string.handwriting_error)
            }
        }
    }

    override fun onCreateView(): View {
        candidates = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val strip = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(candidates, android.widget.FrameLayout.LayoutParams(-2, -1))
        }
        val guideColor = (theme.keyTextColor and 0x00ffffff) or 0x33000000
        canvas = HandwritingCanvas(context, theme.keyTextColor, guideColor, ::updateRecognition)
        canvas.contentDescription = context.getString(R.string.handwriting_hint)
        val controls = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            fun control(text: String, action: () -> Unit) {
                addView(label(text, 14f).apply { setOnClickListener { if (active) action() } },
                    LinearLayout.LayoutParams(0, -1, 1f))
            }
            control(context.getString(R.string.handwriting_undo)) { canvas.undoStroke() }
            control(context.getString(R.string.handwriting_clear)) { canvas.clearInk() }
            control(context.getString(R.string.handwriting_space)) { service.commitText(" "); canvas.clearInk() }
            control(context.getString(R.string.handwriting_delete)) {
                service.postFcitxJob {
                    sendKey(KeySym(FcitxKeyMapping.FcitxKey_BackSpace), KeyStates.Virtual)
                }
            }
            control(context.getString(R.string.handwriting_return)) {
                windowManager.attachWindow(KeyboardWindow)
            }
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(theme.keyboardColor)
            addView(strip, LinearLayout.LayoutParams(-1, dp(44)))
            addView(canvas, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(controls, LinearLayout.LayoutParams(-1, dp(44)))
        }
    }

    override fun onAttached() {
        active = true
        canvas.clearInk()
        showStatus(R.string.handwriting_hint)
    }

    override fun onDetached() {
        active = false
        ++generation
        job?.cancel()
        job = null
        if (::canvas.isInitialized) canvas.clearInk()
    }

    override fun onStartInput(info: EditorInfo, capFlags: CapabilityFlags) {
        if (active) {
            canvas.clearInk()
            if (capFlags.has(CapabilityFlag.PasswordOrSensitive)) {
                windowManager.attachWindow(KeyboardWindow)
            }
        }
    }
}
