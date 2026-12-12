package com.ultron.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.sin
import kotlin.math.cos

class UltronCoreView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    var isActive = false
        set(value) {
            field = value
            invalidate()
        }

    var voiceLevel = 0.3f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    private var rotation = 0f

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val cx = width / 2f
        val cy = height / 2f
        val size = minOf(width, height) * 0.42f

        canvas.drawColor(Color.rgb(5, 5, 8))

        rotation += if (isActive) 2.5f else 0.7f

        val pulse = 1f + sin(rotation * 0.04).toFloat() *
                if (isActive) 0.09f else 0.025f

        val coreSize = size * 0.48f * pulse *
                (1f + voiceLevel * 0.15f)

        // Outer holographic rings
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.rgb(180, 75, 15)

        canvas.drawCircle(cx, cy, size, paint)

        paint.color = Color.rgb(255, 145, 35)
        canvas.drawCircle(cx, cy, size * 0.88f, paint)

        // Rotating digital rings
        val oval = RectF(
            cx - size * 0.8f,
            cy - size * 0.8f,
            cx + size * 0.8f,
            cy + size * 0.8f
        )

        paint.strokeWidth = 5f
        paint.color = Color.rgb(255, 125, 25)

        canvas.save()
        canvas.rotate(rotation, cx, cy)
        canvas.drawArc(oval, 0f, 95f, false, paint)
        canvas.drawArc(oval, 180f, 75f, false, paint)
        canvas.restore()

        // Digital radial lines
        paint.strokeWidth = 3f
        paint.color = Color.rgb(255, 175, 65)

        for (i in 0 until 48) {
            val angle = Math.toRadians(
                (i * 7.5 + rotation).toDouble()
            )

            val inner = size * 0.9f
            val outer = if (i % 4 == 0) size * 1.12f
                        else size * 1.02f

            canvas.drawLine(
                cx + cos(angle).toFloat() * inner,
                cy + sin(angle).toFloat() * inner,
                cx + cos(angle).toFloat() * outer,
                cy + sin(angle).toFloat() * outer,
                paint
            )
        }

        // Central glowing core
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(255, 110, 15)
        paint.alpha = 45

        canvas.drawCircle(cx, cy, coreSize * 1.8f, paint)

        paint.color = Color.rgb(255, 160, 35)
        paint.alpha = 100
        canvas.drawCircle(cx, cy, coreSize * 1.25f, paint)

        paint.color = Color.rgb(255, 205, 105)
        paint.alpha = 230
        canvas.drawCircle(cx, cy, coreSize * 0.72f, paint)

        paint.color = Color.WHITE
        paint.alpha = 255
        canvas.drawCircle(cx, cy, coreSize * 0.25f, paint)

        // Animation
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.rgb(255, 180, 75)

        canvas.drawCircle(cx, cy, coreSize * 1.45f, paint)

        postInvalidateDelayed(30)
    }
}
