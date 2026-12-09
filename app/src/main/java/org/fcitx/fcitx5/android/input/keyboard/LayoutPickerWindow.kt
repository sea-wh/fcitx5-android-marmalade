/* SPDX-License-Identifier: LGPL-2.1-or-later */
package org.fcitx.fcitx5.android.input.keyboard

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.input.dependency.theme
import org.fcitx.fcitx5.android.input.wm.InputWindow

/** In-keyboard mode picker. Drawn with original vector shapes, not proprietary assets. */
internal class LayoutPickerWindow(
    private val selected: Int,
    private val onSelected: (Int) -> Unit
) : InputWindow.ExtendedInputWindow<LayoutPickerWindow>() {
    private val theme by manager.theme()
    private val chineseContext: Context
        get() = context.createConfigurationContext(android.content.res.Configuration(context.resources.configuration).apply {
            setLocale(java.util.Locale.SIMPLIFIED_CHINESE)
        })
    override val title: String get() = chineseContext.getString(R.string.choose_keyboard_layout)
    private var accepting = false
    private fun dp(value: Int) = (context.resources.displayMetrics.density * value + .5f).toInt()

    override fun onCreateView(): View {
        val labels = chineseContext
        val modes = intArrayOf(
            R.string.layout_pinyin_nine, R.string.layout_pinyin_full, R.string.layout_handwriting,
            R.string.layout_english_full, R.string.layout_number_nine, R.string.input_methods
        )
        val ids = intArrayOf(0, 1, 4, 2, 3, 5)
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(10))
            setBackgroundColor(theme.keyboardColor)
            repeat(2) { rowIndex ->
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                repeat(3) { col ->
                    val index = rowIndex * 3 + col
                    val id = ids[index]
                    val checked = id == selected
                    val label = labels.getString(modes[index])
                    val accent = theme.accentKeyBackgroundColor
                    val bg = if (checked) theme.genericActiveBackgroundColor else theme.keyBackgroundColor
                    val fg = if (checked) theme.genericActiveForegroundColor else theme.keyTextColor
                    val shape = GradientDrawable().apply {
                        setColor(bg)
                        cornerRadius = dp(12).toFloat()
                        setStroke(dp(if (checked) 2 else 1), if (checked) accent else theme.dividerColor)
                    }
                    val cell = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(dp(3), dp(4), dp(3), dp(4))
                        background = RippleDrawable(ColorStateList.valueOf(theme.keyPressHighlightColor), shape, null)
                        isClickable = true
                        isFocusable = true
                        isSelected = checked
                        contentDescription = label
                        addView(LayoutModeIcon(context, id, fg, checked), LinearLayout.LayoutParams(dp(62), dp(42)))
                        addView(TextView(context).apply {
                            text = label
                            textSize = 13f
                            gravity = Gravity.CENTER
                            maxLines = 2
                            ellipsize = android.text.TextUtils.TruncateAt.END
                            setTextColor(fg)
                            if (checked) setTypeface(typeface, Typeface.BOLD)
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
                        setOnClickListener {
                            if (accepting) {
                                accepting = false
                                onSelected(id)
                            }
                        }
                    }
                    row.addView(cell, LinearLayout.LayoutParams(0, -1, 1f).apply {
                        setMargins(dp(4), dp(4), dp(4), dp(4))
                    })
                }
                addView(row, LinearLayout.LayoutParams(-1, 0, 1f))
            }
        }
    }

    override fun onAttached() { accepting = true }
    override fun onDetached() { accepting = false }

    private class LayoutModeIcon(context: Context, private val mode: Int,
        private val color: Int, private val checked: Boolean) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val scale = minOf(width / 62f, height / 42f)
            canvas.save()
            canvas.translate((width - 62f * scale) / 2, (height - 42f * scale) / 2)
            canvas.scale(scale, scale)
            p.color = color
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.8f
            canvas.drawRoundRect(RectF(4f, 3f, 56f, 37f), 5f, 5f, p)
            p.style = Paint.Style.FILL
            when (mode) {
                0, 3 -> {
                    repeat(3) { y -> repeat(3) { x ->
                        val left = 14f + x * 12f
                        val top = 8f + y * 9f
                        canvas.drawRoundRect(left, top, left + 8f, top + 6f, 1.3f, 1.3f, p)
                    } }
                }
                1, 2 -> {
                    repeat(3) { y -> repeat(if (y == 0) 8 else 7) { x ->
                        val left = 9f + x * 5.4f + if (y == 0) 0f else 2.7f
                        val top = 8f + y * 6.7f
                        canvas.drawRoundRect(left, top, left + 3.9f, top + 4.7f, .8f, .8f, p)
                    } }
                    canvas.drawRoundRect(17f, 29f, 43f, 33f, 1f, 1f, p)
                }
                4 -> {
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 2.6f
                    val line = Path().apply {
                        moveTo(11f, 29f); cubicTo(19f, 9f, 24f, 11f, 22f, 22f)
                        cubicTo(19f, 35f, 31f, 26f, 38f, 16f)
                    }
                    canvas.drawPath(line, p)
                    canvas.drawLine(37f, 17f, 49f, 6f, p)
                    canvas.drawLine(37f, 17f, 35f, 21f, p)
                }
                else -> {
                    p.style = Paint.Style.STROKE
                    canvas.drawLine(12f, 14f, 46f, 14f, p)
                    canvas.drawLine(42f, 10f, 46f, 14f, p)
                    canvas.drawLine(42f, 18f, 46f, 14f, p)
                    canvas.drawLine(46f, 26f, 12f, 26f, p)
                    canvas.drawLine(16f, 22f, 12f, 26f, p)
                    canvas.drawLine(16f, 30f, 12f, 26f, p)
                }
            }
            if (checked) {
                p.style = Paint.Style.FILL
                canvas.drawCircle(54f, 6f, 6f, p)
                p.color = 0xffffffff.toInt()
                p.style = Paint.Style.STROKE
                p.strokeWidth = 1.5f
                canvas.drawLine(51f, 6f, 53f, 8f, p)
                canvas.drawLine(53f, 8f, 57f, 4f, p)
            }
            canvas.restore()
        }
    }
}
