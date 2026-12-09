package org.fcitx.fcitx5.android.input.voice

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme

internal class VoiceRecordingToolbar(
    context: Context,
    private val theme: Theme,
    onStop: () -> Unit,
    onMinimize: () -> Unit
) : LinearLayout(context) {
    private fun dp(n: Int) = (resources.displayMetrics.density * n + 0.5f).toInt()

    private fun button(icon: Int, label: Int, action: () -> Unit) = ImageView(context).apply {
        setImageResource(icon)
        imageTintList = ColorStateList.valueOf(theme.keyTextColor)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setPadding(dp(8), dp(8), dp(8), dp(8))
        contentDescription = resources.getString(label)
        isFocusable = true
        background = RippleDrawable(
            ColorStateList.valueOf(theme.keyPressHighlightColor),
            ColorDrawable(theme.barColor),
            ColorDrawable(0xffffffff.toInt())
        )
        setOnClickListener { action() }
    }

    private val status = TextView(context).apply {
        gravity = Gravity.CENTER
        textSize = 15f
        maxLines = 1
        setTextColor(theme.keyTextColor)
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val stop = button(R.drawable.ic_baseline_stop_24, R.string.stop_voice_input, onStop)
    private val minimize = button(R.drawable.ic_baseline_keyboard_arrow_down_24, R.string.voice_minimize, onMinimize)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundColor(theme.barColor)
        addView(status, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        addView(stop, LayoutParams(dp(44), LayoutParams.MATCH_PARENT))
        addView(minimize, LayoutParams(dp(44), LayoutParams.MATCH_PARENT))
        visibility = GONE
    }

    fun render(phase: CompactVoicePhase) {
        visibility = if (phase.active && !phase.visible) VISIBLE else GONE
        if (visibility != VISIBLE) return
        status.setText(when (phase) {
            CompactVoicePhase.Starting -> R.string.voice_panel_starting
            CompactVoicePhase.Listening -> R.string.voice_panel_listening
            else -> R.string.voice_panel_processing
        })
        stop.isEnabled = !phase.processing
        stop.alpha = if (phase.processing) 0.5f else 1f
    }
}
