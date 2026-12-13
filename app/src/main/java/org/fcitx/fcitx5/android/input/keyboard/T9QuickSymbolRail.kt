/* SPDX-License-Identifier: LGPL-2.1-or-later */
package org.fcitx.fcitx5.android.input.keyboard

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import splitties.dimensions.dp
import kotlin.math.abs

internal object T9SymbolPages {
    val pages = listOf(
        listOf(",", ".", "?", "!"),
        listOf(":", ";", "(", ")"),
        listOf("\"", "'", "/", "-")
    )
    fun next(page: Int, direction: Int): Int =
        (page + direction).coerceIn(0, pages.lastIndex)
}

/** One rounded symbol rail, with a fixed four-cell viewport and vertical paging. */
internal class T9QuickSymbolRail(
    context: Context,
    theme: Theme,
    private val pages: List<List<String>> = T9SymbolPages.pages,
    private val showSeparators: Boolean = true,
    private val onSymbol: (String) -> Unit
) : FrameLayout(context) {
    private var page = 0
    private var pinyinChoices: List<T9LockProtocol.Choice>? = null
    private var onPinyinChoice: ((T9LockProtocol.Choice) -> Unit)? = null
    private val pageCount: Int
        get() = pinyinChoices?.let { maxOf(1, (it.size + 3) / 4) } ?: pages.size

    fun setPinyinChoices(
        choices: List<T9LockProtocol.Choice>?,
        onChoice: (T9LockProtocol.Choice) -> Unit
    ) {
        onPinyinChoice = onChoice
        if (pinyinChoices == choices) return
        // Keep the user's browsed page if its anchor still exists after
        // an asynchronous candidate refresh. New compositions start at page 0.
        val anchor = if (page > 0) pinyinChoices?.getOrNull(page * 4)?.id else null
        pinyinChoices = choices
        val anchorIndex = anchor?.let { id -> choices?.indexOfFirst { it.id == id } } ?: -1
        page = if (anchorIndex >= 0) anchorIndex / 4 else 0
        renderPage()
    }

    private var startX = 0f
    private var startY = 0f
    private var swiping = false
    private val threshold = maxOf(dp(22f), ViewConfiguration.get(context).scaledTouchSlop.toFloat())
    private val labels = mutableListOf<TextView>()
    private val panel = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            setColor(theme.altKeyBackgroundColor)
            cornerRadius = dp(ThemeManager.prefs.keyRadius.getValue().toFloat())
        }
        clipToOutline = true
        repeat(4) { index ->
            val label = TextView(context).apply {
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f)
                setTextColor(theme.keyTextColor)
                includeFontPadding = false
                background = RippleDrawable(
                    ColorStateList.valueOf(theme.keyPressHighlightColor),
                    null, ColorDrawable(Color.WHITE)
                )
                isFocusable = true
                setOnClickListener {
                    val choices = pinyinChoices
                    if (choices == null) onSymbol(pages[page][index])
                    else choices.getOrNull(page * 4 + index)?.let { onPinyinChoice?.invoke(it) }
                }
            }
            labels.add(label)
            addView(label, LinearLayout.LayoutParams(-1, 0, 1f))
            if (showSeparators && index < 3) {
                addView(View(context).apply {
                    setBackgroundColor(ColorUtils.blendARGB(
                        theme.altKeyBackgroundColor, theme.keyTextColor, 0.12f
                    ))
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }, LinearLayout.LayoutParams(-1, dp(0.5f).toInt().coerceAtLeast(1)).apply {
                    setMargins(dp(9), 0, dp(9), 0)
                })
            }
        }
    }

    init {
        val prefs = ThemeManager.prefs
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val horizontal = dp((if (landscape) prefs.keyHorizontalMarginLandscape else prefs.keyHorizontalMargin).getValue())
        val vertical = dp((if (landscape) prefs.keyVerticalMarginLandscape else prefs.keyVerticalMargin).getValue())
        setPadding(horizontal, vertical, horizontal, vertical)
        addView(panel, LayoutParams(-1, -1))
        renderPage()
    }

    private fun renderPage() {
        labels.forEachIndexed { index, label ->
            val choices = pinyinChoices
            val symbol = if (choices == null) pages[page][index]
                         else choices.getOrNull(page * 4 + index)?.label.orEmpty()
            if (label.text.toString() != symbol) {
                label.text = symbol
                label.contentDescription = symbol
            }
            val enabled = symbol.isNotEmpty()
            if (label.isEnabled != enabled) label.isEnabled = enabled
            val size = if (choices == null) 17f else 15f
            val px = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, size, resources.displayMetrics)
            if (abs(label.textSize - px) > 0.1f) {
                label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size)
            }
        }
    }

    private fun changePage(direction: Int): Boolean {
        val next = (page + direction).coerceIn(0, pageCount - 1)
        if (next == page) return false
        page = next
        renderPage()
        return true
    }

    fun resetPage() {
        page = 0
        renderPage()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                swiping = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dy = event.y - startY
                if (!swiping && abs(dy) >= threshold && abs(dy) > abs(event.x - startX)) {
                    // Cancel the original child click before paging.
                    val cancel = MotionEvent.obtain(event)
                    cancel.action = MotionEvent.ACTION_CANCEL
                    super.dispatchTouchEvent(cancel)
                    cancel.recycle()
                    swiping = true
                }
                if (swiping) return true
            }
            MotionEvent.ACTION_UP -> if (swiping) {
                val dy = event.y - startY
                if (abs(dy) >= threshold) changePage(if (dy < 0) 1 else -1)
                swiping = false
                return true
            }
            MotionEvent.ACTION_CANCEL -> if (swiping) {
                swiping = false
                return true
            }
        }
        return super.dispatchTouchEvent(event)
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isScrollable = pageCount > 1
        if (page < pageCount - 1)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
        if (page > 0)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
    }

    override fun performAccessibilityAction(action: Int, arguments: android.os.Bundle?): Boolean =
        when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> changePage(1)
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> changePage(-1)
            else -> super.performAccessibilityAction(action, arguments)
        }
}
