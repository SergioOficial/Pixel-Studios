package com.sergiodev.adopets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import kotlin.math.abs
import kotlin.math.sin

/**
 * Mascota dibujada por capas: sombras, luces especulares y formas redondeadas
 * para conseguir un aspecto de peluche 2.5D sin depender de recursos externos.
 */
class PixelPetView(context: Context) : View(context) {
    var petType: String = "cat"
        set(value) { field = value; invalidate() }
    var speed: Int = 1
        set(value) { field = value.coerceIn(0, 2); invalidate() }
    var skin: String = "natural"
        set(value) { field = value; invalidate() }
    var mood: String = "idle"
        set(value) { field = value; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var frame = 0
    private val outline = Color.rgb(91, 62, 76)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        frame++
        val u = (width.coerceAtMost(height) / 20f).coerceAtLeast(1f)
        val sleeping = mood == "sleep"
        val bounce = when (mood) {
            "sleep" -> sin(frame / 18f) * u * .25f
            "play" -> abs(sin(frame / 3.2f)) * u * 1.3f
            "walk", "climb" -> abs(sin(frame / 2.8f)) * u * .65f
            else -> sin(frame / 9f) * u * .25f
        }
        val originX = (width - 18f * u) / 2f
        val originY = (height - 18f * u) / 2f + bounce
        canvas.save()
        canvas.translate(originX, originY)

        // Sombra de contacto, más ancha cuando se acurruca.
        paint.shader = RadialGradient(9f*u, 16.7f*u, 6.4f*u,
            intArrayOf(0x66301D35, 0x22301D35, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        canvas.drawOval(RectF(2f*u, 15.5f*u, 16f*u, 18f*u), paint)
        paint.shader = null

        drawTail(canvas, u, sleeping)
        drawBackLegs(canvas, u, sleeping)
        drawBody(canvas, u, sleeping)
        drawFrontLegs(canvas, u, sleeping)
        drawEars(canvas, u, sleeping)
        drawHead(canvas, u, sleeping)
        drawFace(canvas, u, sleeping)
        drawDetails(canvas, u)
        canvas.restore()

        postInvalidateDelayed(when (speed) { 0 -> 100L; 2 -> 32L; else -> 55L })
    }

    private fun coat(): Int = when {
        petType == "fox" -> 0xFFE9853D.toInt()
        petType == "bunny" && skin == "gray" -> 0xFFAAA6B7.toInt()
        petType == "bunny" -> 0xFFF3EAF5.toInt()
        skin == "black" -> 0xFF3B3545.toInt()
        skin == "cream" -> 0xFFE9CFAF.toInt()
        else -> 0xFFD9A77F.toInt()
    }
    private fun lightCoat(): Int = when {
        petType == "fox" -> 0xFFFFC078.toInt()
        petType == "bunny" && skin == "gray" -> 0xFFD6D2DF.toInt()
        petType == "bunny" -> 0xFFFFFFFF.toInt()
        skin == "black" -> 0xFF777083.toInt()
        skin == "cream" -> 0xFFFFE9CB.toInt()
        else -> 0xFFFFDDB7.toInt()
    }
    private fun belly(): Int = if (petType == "fox") 0xFFFFD9AF.toInt() else 0xFFFFF0DF.toInt()

    private fun drawTail(c: Canvas, u: Float, sleeping: Boolean) {
        val wag = if (sleeping) 0f else sin(frame / 5f) * .65f*u
        val fox = petType == "fox"
        paint.shader = LinearGradient(12*u, 10*u, 18*u, 14*u,
            if (fox) 0xFFFFB15E.toInt() else lightCoat(), coat(), Shader.TileMode.CLAMP)
        c.save()
        c.rotate(if (sleeping) 22f else sin(frame/7f)*8f, 13*u, 12*u)
        c.drawOval(RectF(11.8f*u, 10.2f*u+wag, 18f*u, 14.3f*u+wag), paint)
        paint.shader = null
        paint.color = if (fox) 0xFFFFF0D8.toInt() else 0xFFFFF8EF.toInt()
        c.drawOval(RectF(15.1f*u, 10.8f*u+wag, 18*u, 13.8f*u+wag), paint)
        c.restore()
    }

    private fun drawBackLegs(c: Canvas, u: Float, sleeping: Boolean) {
        val stride = if (!sleeping && (mood == "walk" || mood == "climb")) sin(frame / 2.8f) * .95f * u else 0f
        paint.color = if (petType == "fox") 0xFFC66A32.toInt() else if (skin == "black") 0xFF292532.toInt() else 0xFFB88D75.toInt()
        c.save()
        c.rotate(if (sleeping) -22f else 0f, 5.8f*u, 14.5f*u)
        c.drawRoundRect(RectF(4.0f*u, 12.8f*u, 6.7f*u, 17.1f*u + stride), 1.1f*u, 1.1f*u, paint)
        c.restore()
        c.save()
        c.rotate(if (sleeping) 22f else 0f, 12.8f*u, 14.5f*u)
        c.drawRoundRect(RectF(11.3f*u, 12.8f*u, 14.0f*u, 17.1f*u - stride), 1.1f*u, 1.1f*u, paint)
        c.restore()
    }

    private fun drawBody(c: Canvas, u: Float, sleeping: Boolean) {
        val top = if (sleeping) 9.2f else 7.2f
        val bottom = if (sleeping) 16.5f else 16.8f
        paint.shader = LinearGradient(4*u, top*u, 14*u, bottom*u,
            lightCoat(), coat(), Shader.TileMode.CLAMP)
        c.drawOval(RectF(3.2f*u, top*u, 15.2f*u, bottom*u), paint)
        paint.shader = null
        paint.color = outline
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = .10f*u
        c.drawOval(RectF(3.2f*u, top*u, 15.2f*u, bottom*u), paint)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(6*u, 10*u, 12*u, 16*u,
            0xFFFFF8EC.toInt(), belly(), Shader.TileMode.CLAMP)
        if (sleeping) c.drawOval(RectF(5.8f*u, 11.2f*u, 13.1f*u, 16.1f*u), paint)
        else c.drawOval(RectF(6.2f*u, 10.3f*u, 12.4f*u, 15.5f*u), paint)
        paint.shader = null
    }

    private fun drawFrontLegs(c: Canvas, u: Float, sleeping: Boolean) {
        val phase = if ((mood == "walk" || mood == "climb") && !sleeping) sin(frame / 2.8f) * 1.05f*u else 0f
        paint.shader = LinearGradient(5*u, 13*u, 11*u, 17*u, lightCoat(), coat(), Shader.TileMode.CLAMP)
        if (sleeping) {
            c.drawRoundRect(RectF(5.2f*u, 13.7f*u, 8.3f*u, 16.8f*u), 1.25f*u, 1.25f*u, paint)
            c.drawRoundRect(RectF(9.7f*u, 13.7f*u, 12.8f*u, 16.8f*u), 1.25f*u, 1.25f*u, paint)
        } else {
            c.drawRoundRect(RectF(6.0f*u, 12.7f*u + phase, 8.7f*u, 17.1f*u + phase), 1.15f*u, 1.15f*u, paint)
            c.drawRoundRect(RectF(9.4f*u, 12.7f*u - phase, 12.1f*u, 17.1f*u - phase), 1.15f*u, 1.15f*u, paint)
        }
        paint.shader = null
        paint.color = 0xFFFFEBDD.toInt()
        if (sleeping) {
            c.drawOval(RectF(5.5f*u, 15.1f*u, 8.2f*u, 16.8f*u), paint)
            c.drawOval(RectF(9.8f*u, 15.1f*u, 12.5f*u, 16.8f*u), paint)
        } else {
            c.drawOval(RectF(5.8f*u, 15.9f*u + phase, 8.8f*u, 17.3f*u + phase), paint)
            c.drawOval(RectF(9.3f*u, 15.9f*u - phase, 12.3f*u, 17.3f*u - phase), paint)
        }
    }

    private fun drawEars(c: Canvas, u: Float, sleeping: Boolean) {
        if (petType == "bunny") {
            val droop = if (sleeping) 13f else sin(frame/13f)*5f
            c.save()
            c.rotate(-droop, 6*u, 5*u)
            paint.shader = LinearGradient(4*u, 0f, 8*u, 8*u, lightCoat(), coat(), Shader.TileMode.CLAMP)
            c.drawRoundRect(RectF(4.2f*u, .2f*u, 7.6f*u, 8.1f*u), 1.7f*u, 1.7f*u, paint)
            paint.shader = null
            paint.color = 0xFFF1AFC8.toInt()
            c.drawRoundRect(RectF(5.1f*u, 1.1f*u, 6.8f*u, 7.2f*u), .8f*u, .8f*u, paint)
            c.restore()
            c.save()
            c.rotate(droop, 12*u, 5*u)
            paint.color = lightCoat()
            c.drawRoundRect(RectF(10.4f*u, .2f*u, 13.8f*u, 8.1f*u), 1.7f*u, 1.7f*u, paint)
            paint.color = 0xFFF1AFC8.toInt()
            c.drawRoundRect(RectF(11.2f*u, 1.1f*u, 12.9f*u, 7.2f*u), .8f*u, .8f*u, paint)
            c.restore()
        } else {
            val ear = coat()
            paint.shader = LinearGradient(4*u, 1*u, 8*u, 8*u, lightCoat(), ear, Shader.TileMode.CLAMP)
            c.drawRoundRect(RectF(3.4f*u, 1.1f*u, 8.1f*u, 8.1f*u), 1.5f*u, 1.5f*u, paint)
            c.drawRoundRect(RectF(10f*u, 1.1f*u, 14.7f*u, 8.1f*u), 1.5f*u, 1.5f*u, paint)
            paint.shader = null
            paint.color = if (petType == "fox") 0xFFFFD2A0.toInt() else 0xFFEFAFC0.toInt()
            c.drawOval(RectF(4.7f*u, 2.6f*u, 6.9f*u, 7.1f*u), paint)
            c.drawOval(RectF(11.2f*u, 2.6f*u, 13.4f*u, 7.1f*u), paint)
        }
    }

    private fun drawHead(c: Canvas, u: Float, sleeping: Boolean) {
        val tilt = if (sleeping) 5f else sin(frame/17f)*2.5f
        c.save()
        c.rotate(tilt, 9*u, 8*u)
        paint.shader = LinearGradient(3*u, 3*u, 14*u, 12*u,
            lightCoat(), coat(), Shader.TileMode.CLAMP)
        c.drawOval(RectF(2.6f*u, 3.2f*u, 15.4f*u, 12.5f*u), paint)
        paint.shader = null
        paint.color = outline
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = .10f*u
        c.drawOval(RectF(2.6f*u, 3.2f*u, 15.4f*u, 12.5f*u), paint)
        paint.style = Paint.Style.FILL
        // Luz suave en la frente.
        paint.color = 0x55FFFFFF
        c.drawOval(RectF(4*u, 4*u, 8.5f*u, 5.4f*u), paint)
        c.restore()
    }

    private fun drawFace(c: Canvas, u: Float, sleeping: Boolean) {
        val closed = sleeping || frame % 115 in 0..4
        paint.color = 0xFFFFB6C7.toInt()
        c.drawOval(RectF(3.4f*u, 9*u, 6.2f*u, 10.4f*u), paint)
        c.drawOval(RectF(11.8f*u, 9*u, 14.6f*u, 10.4f*u), paint)
        paint.color = 0xFF493343.toInt()
        if (closed) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = .25f*u
            c.drawArc(RectF(5*u, 7.1f*u, 7.8f*u, 9.1f*u), 5f, 165f, false, paint)
            c.drawArc(RectF(10.2f*u, 7.1f*u, 13*u, 9.1f*u), 5f, 165f, false, paint)
            paint.style = Paint.Style.FILL
        } else {
            c.drawOval(RectF(5.2f*u, 7.1f*u, 7.5f*u, 9.6f*u), paint)
            c.drawOval(RectF(10.5f*u, 7.1f*u, 12.8f*u, 9.6f*u), paint)
            paint.color = Color.WHITE
            c.drawCircle(6*u, 7.7f*u, .52f*u, paint)
            c.drawCircle(11.3f*u, 7.7f*u, .52f*u, paint)
        }
        paint.color = if (petType == "fox") 0xFF9C5261.toInt() else 0xFFDB8B9D.toInt()
        c.drawOval(RectF(8.2f*u, 9.4f*u, 9.8f*u, 10.5f*u), paint)
        paint.color = 0xFF79505D.toInt()
        paint.strokeWidth = .16f*u
        paint.style = Paint.Style.STROKE
        c.drawArc(RectF(8.1f*u, 10*u, 9*u, 10.9f*u), 0f, 90f, false, paint)
        c.drawArc(RectF(9*u, 10*u, 9.9f*u, 10.9f*u), 90f, 90f, false, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawDetails(c: Canvas, u: Float) {
        if (petType == "cat") {
            paint.color = 0xFFB47ACB.toInt()
            c.drawCircle(9*u, 4.1f*u, .75f*u, paint)
            paint.color = 0xFFFFDDF3.toInt()
            c.drawCircle(9*u, 4.1f*u, .38f*u, paint)
            // Bigotes finos.
            paint.color = 0x887A5C62.toInt()
            paint.strokeWidth = .10f*u
            c.drawLine(3.4f*u, 10.1f*u, 1.6f*u, 9.7f*u, paint)
            c.drawLine(3.5f*u, 10.6f*u, 1.6f*u, 10.8f*u, paint)
            c.drawLine(14.6f*u, 10.1f*u, 16.4f*u, 9.7f*u, paint)
            c.drawLine(14.5f*u, 10.6f*u, 16.4f*u, 10.8f*u, paint)
        }
        if (mood == "play") {
            paint.color = 0xFFFFD45E.toInt()
            c.drawCircle(16.2f*u, 3.2f*u, .8f*u, paint)
            paint.color = Color.WHITE
            c.drawCircle(15.9f*u, 2.9f*u, .25f*u, paint)
        }
    }
}
