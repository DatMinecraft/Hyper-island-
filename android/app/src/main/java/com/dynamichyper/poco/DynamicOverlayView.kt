package com.dynamichyper.poco

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View

class DynamicOverlayView(context: Context) : View(context), Choreographer.FrameCallback {

    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(45, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF5E3A")
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 34f
        isFakeBoldText = true
    }

    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#A1A1AA")
        textSize = 26f
    }

    private val rect1 = RectF()
    private val rect2 = RectF()

    var primaryMode = RustEngine.MODE_IDLE
    var secondaryMode = RustEngine.MODE_IDLE
    var expanded = false
    var splitAroundCamera = false
    var autoHidePortraitIdle = false
    var statusLabel = "Mi Music • HyperOS"

    private var lastFrameNanos = 0L

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastFrameNanos = System.nanoTime()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        val dt = ((frameTimeNanos - lastFrameNanos) / 1_000_000_000.0f).coerceIn(0.001f, 0.033f)
        lastFrameNanos = frameTimeNanos

        val frameData = RustEngine.nativeStep(dt)
        if (frameData.size >= 12) {
            val x1 = frameData[0]
            val y1 = frameData[1]
            val w1 = frameData[2]
            val h1 = frameData[3]
            val a1 = frameData[4]

            val x2 = frameData[5]
            val y2 = frameData[6]
            val w2 = frameData[7]
            val h2 = frameData[8]
            val a2 = frameData[9]

            rect1.set(x1 - w1 * 0.5f, y1, x1 + w1 * 0.5f, y1 + h1)
            rect2.set(x2 - w2 * 0.5f, y2, x2 + w2 * 0.5f, y2 + h2)

            pillPaint.alpha = (a1.coerceIn(0f, 1f) * 255).toInt()
            invalidate()
        }
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (rect1.width() > 4f && pillPaint.alpha > 5) {
            val r1 = (rect1.height() * 0.5f).coerceAtMost(72f)
            canvas.drawRoundRect(rect1, r1, r1, pillPaint)
            canvas.drawRoundRect(rect1, r1, r1, borderPaint)

            if (rect1.width() > 140f) {
                accentPaint.color = when (primaryMode) {
                    RustEngine.MODE_SCREEN_REC -> Color.parseColor("#FF3B30")
                    RustEngine.MODE_CHARGING_67W -> Color.parseColor("#30D158")
                    RustEngine.MODE_QUICK_REPLY -> Color.parseColor("#0A84FF")
                    RustEngine.MODE_GAME_TURBO -> Color.parseColor("#38BDF8")
                    else -> Color.parseColor("#FF5E3A")
                }
                val dotR = 14f
                canvas.drawCircle(rect1.left + 38f, rect1.top + 46f, dotR, accentPaint)
                canvas.drawText(statusLabel, rect1.left + 68f, rect1.top + 56f, textPaint)

                if (expanded) {
                    canvas.drawText(
                        "Chạm để thu gọn • Hỗ trợ trả lời nhanh & Game Xoay Ngang",
                        rect1.left + 36f,
                        rect1.top + 118f,
                        subTextPaint
                    )
                }
            }
        }

        if (rect2.width() > 12f) {
            val r2 = rect2.height() * 0.5f
            canvas.drawRoundRect(rect2, r2, r2, pillPaint)
            canvas.drawRoundRect(rect2, r2, r2, borderPaint)
            accentPaint.color = Color.parseColor("#FF3B30")
            canvas.drawCircle(rect2.centerX(), rect2.centerY(), 12f, accentPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (rect1.contains(event.x, event.y) && primaryMode != RustEngine.MODE_IDLE) {
                expanded = !expanded
                syncState()
                return true
            }
        }
        return false
    }

    fun syncState() {
        RustEngine.nativeSetState(
            primaryMode,
            secondaryMode,
            expanded,
            splitAroundCamera,
            autoHidePortraitIdle
        )
    }
}
