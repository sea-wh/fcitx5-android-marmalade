package org.fcitx.fcitx5.android.input.voice

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme

/** One compact, theme-aware control row in place of the full keyboard. */
internal class CompactVoiceBar(
    context: Context,
    private val theme: Theme,
    onPinyin: () -> Unit,
    onKeyboard: () -> Unit,
    onDelete: () -> Unit,
    onMic: () -> Unit,
) : LinearLayout(context) {

    private fun dp(value: Int): Int = (resources.displayMetrics.density * value + 0.5f).toInt()

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun buttonBackground(color: Int) = RippleDrawable(
        ColorStateList.valueOf(theme.keyPressHighlightColor),
        rounded(color, 24),
        rounded(0xffffffff.toInt(), 24)
    )

    private val panelColor = if (theme.isDark) theme.keyBackgroundColor else 0xfff6f7fc.toInt()
    private val actionColor = if (theme.isDark) theme.altKeyBackgroundColor else 0xffd8e6fa.toInt()
    private val actionForeground = if (theme.isDark) theme.keyTextColor else 0xff243d58.toInt()

    private fun icon(drawable: Int, label: Int, color: Int = theme.keyTextColor, action: () -> Unit) =
        ImageView(context).apply {
            setImageResource(drawable)
            imageTintList = ColorStateList.valueOf(color)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(9), dp(9), dp(9), dp(9))
            contentDescription = resources.getString(label)
            isFocusable = true
            background = buttonBackground(panelColor)
            setOnClickListener { action() }
        }

    private val pinyin = TextView(context).apply {
        text = "拼"
        textSize = 21f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(theme.keyTextColor)
        background = buttonBackground(theme.altKeyBackgroundColor)
        contentDescription = resources.getString(R.string.voice_return_pinyin)
        isFocusable = true
        setOnClickListener { onPinyin() }
    }

    private val keyboard = icon(R.drawable.ic_baseline_keyboard_24, R.string.back_to_keyboard, action = onKeyboard)
    private val delete = icon(R.drawable.ic_baseline_backspace_24, R.string.backspace, action = onDelete)
    private val mic = icon(R.drawable.ic_baseline_keyboard_voice_24, R.string.stop_voice_input, actionForeground, onMic).apply {
        background = buttonBackground(actionColor)
    }
    private val status = TextView(context).apply {
        textSize = 16f
        gravity = Gravity.CENTER
        maxLines = 1
        setTextColor(theme.keyTextColor)
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(theme.keyboardColor)
        val pill = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(panelColor, 36)
            setPadding(dp(6), dp(4), dp(6), dp(4))
            elevation = dp(2).toFloat()
            val button = dp(44)
            addView(pinyin, LayoutParams(button, button))
            addView(keyboard, LayoutParams(button, button))
            addView(status, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
            addView(delete, LayoutParams(button, button))
            addView(mic, LayoutParams(button, button))
        }
        addView(pill, LayoutParams(LayoutParams.MATCH_PARENT, dp(60)).apply {
            setMargins(dp(10), dp(6), dp(10), dp(6))
        })
        render(CompactVoicePhase.Hidden)
    }

    fun render(phase: CompactVoicePhase) {
        visibility = if (phase.visible) VISIBLE else GONE
        if (!phase.visible) return
        status.setText(when (phase.expand()) {
            CompactVoicePhase.Starting -> R.string.voice_panel_starting
            CompactVoicePhase.Listening -> R.string.voice_panel_listening
            CompactVoicePhase.Processing -> R.string.voice_panel_processing
            else -> R.string.voice_panel_starting
        })
        val finishing = phase.processing
        mic.isEnabled = !finishing
        mic.alpha = if (finishing) 0.5f else 1f
    }
}
