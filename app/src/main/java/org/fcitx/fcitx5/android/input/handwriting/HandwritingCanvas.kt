package org.fcitx.fcitx5.android.input.handwriting

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

/** Stores only the current character in normalized stroke coordinates. */
internal class HandwritingCanvas(
    context: Context,
    private val inkColor: Int,
    private val guideColor: Int,
    private val onChanged: (Boolean) -> Unit
) : View(context) {
    private val strokes = mutableListOf<MutableList<PointF>>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val side get() = min(width, height).toFloat().coerceAtLeast(1f)
    private val left get() = (width - side) / 2f
    private val top get() = (height - side) / 2f
    private var drawing = false
    private var count = 0

    init { isClickable = true; isFocusable = false }

    fun clearInk() {
        strokes.clear()
        count = 0
        drawing = false
        invalidate()
        onChanged(false)
    }

    fun undoStroke() {
        if (strokes.isNotEmpty()) count -= strokes.removeAt(strokes.lastIndex).size
        drawing = false
        invalidate()
        onChanged(strokes.isNotEmpty())
    }

    fun snapshot(): IntArray {
        val result = IntArray(count * 3)
        var pos = 0
        strokes.forEachIndexed { id, stroke ->
            stroke.forEach { point ->
                result[pos++] = id
                result[pos++] = point.x.toInt()
                result[pos++] = point.y.toInt()
            }
        }
        return result
    }

    private fun addPoint(x: Float, y: Float) {
        if (!drawing || count >= 4096) return
        val point = PointF(((x - left) * 1000 / side).coerceIn(0f, 1000f),
            ((y - top) * 1000 / side).coerceIn(0f, 1000f))
        val stroke = strokes.last()
        val last = stroke.lastOrNull()
        if (last != null && last.x == point.x && last.y == point.y) return
        stroke.add(point)
        count++
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (strokes.size >= 128 || count >= 4096) return true
                parent?.requestDisallowInterceptTouchEvent(true)
                drawing = true
                strokes.add(mutableListOf())
                addPoint(event.x, event.y)
                onChanged(false)
            }
            MotionEvent.ACTION_MOVE -> if (drawing) {
                for (i in 0 until event.historySize)
                    addPoint(event.getHistoricalX(i), event.getHistoricalY(i))
                addPoint(event.x, event.y)
            }
            MotionEvent.ACTION_UP -> if (drawing) {
                addPoint(event.x, event.y)
                drawing = false
                parent?.requestDisallowInterceptTouchEvent(false)
                onChanged(true)
                performClick()
            }
            MotionEvent.ACTION_CANCEL -> if (drawing) {
                parent?.requestDisallowInterceptTouchEvent(false)
                undoStroke()
            }
            MotionEvent.ACTION_POINTER_DOWN -> return true
        }
        invalidate()
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = side
        val l = left
        val t = top
        paint.color = guideColor
        paint.strokeWidth = resources.displayMetrics.density
        canvas.drawRect(l, t, l + s, t + s, paint)
        canvas.drawLine(l + s / 2, t, l + s / 2, t + s, paint)
        canvas.drawLine(l, t + s / 2, l + s, t + s / 2, paint)
        paint.color = inkColor
        paint.strokeWidth = 4 * resources.displayMetrics.density
        strokes.forEach { stroke ->
            if (stroke.isEmpty()) return@forEach
            fun x(p: PointF) = l + p.x / 1000 * s
            fun y(p: PointF) = t + p.y / 1000 * s
            if (stroke.size == 1) {
                canvas.drawPoint(x(stroke[0]), y(stroke[0]), paint)
            } else {
                val path = Path().apply {
                    moveTo(x(stroke[0]), y(stroke[0]))
                    stroke.drop(1).forEach { lineTo(x(it), y(it)) }
                }
                canvas.drawPath(path, paint)
            }
        }
    }
}
