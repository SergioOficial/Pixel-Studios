package com.sergiodev.adopets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import kotlin.math.abs
import kotlin.math.sin

/**
 * Personaje completo 2.5D dibujado por capas.
 * El volumen se construye con sombras de contacto, degradados, luces y piezas
 * independientes: orejas, cabeza, torso, cuatro patas y cola.
 */
class PixelPetView(context: Context) : View(context) {
    var petType: String = "cat"
        set(value) { field = value; invalidate() }
    var speed: Int = 1
        set(value) { field = value.coerceIn(0, 2); invalidate() }
    var mood: String = "idle"
        set(value) { field = value; invalidate() }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private var frame = 0
    private val outline = 0xFF76515A.toInt()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        frame++
        val unit = (width.coerceAtMost(height) / 23f).coerceAtLeast(1f)
        val sleeping = mood == "sleep"
        val walk = if (mood == "walk") sin(frame / 2.7f) else 0f
        val bounce = when (mood) {
            "sleep" -> sin(frame / 17f) * unit * .16f
            "play", "happy" -> abs(sin(frame / 3.3f)) * unit * .85f
            "walk" -> abs(sin(frame / 2.7f)) * unit * .28f
            else -> sin(frame / 10f) * unit * .12f
        }
        val scale = if (sleeping) 1.04f else 1f
        val ox = (width - 20f * unit * scale) / 2f
        val oy = (height - 21f * unit * scale) / 2f + bounce
        canvas.save()
        canvas.translate(ox, oy)
        canvas.scale(scale, scale, 10f * unit, 10f * unit)

        drawGroundShadow(canvas, unit, sleeping)
        drawTail(canvas, unit, sleeping)
        drawBackLegs(canvas, unit, sleeping, walk)
        drawBody(canvas, unit, sleeping)
        drawFrontLegs(canvas, unit, sleeping, walk)
        drawEars(canvas, unit, sleeping)
        drawHead(canvas, unit, sleeping)
        drawFace(canvas, unit, sleeping)
        drawFurDetails(canvas, unit)
        canvas.restore()
        postInvalidateDelayed(when (speed) { 0 -> 90L; 2 -> 35L; else -> 55L })
    }

    private fun coat() = when (petType) {
        "fox" -> 0xFFE9823D.toInt()
        "bunny" -> 0xFFF1E8F2.toInt()
        else -> 0xFFD7A27B.toInt()
    }
    private fun light() = when (petType) {
        "fox" -> 0xFFFFBD72.toInt()
        "bunny" -> Color.WHITE
        else -> 0xFFFFDDB8.toInt()
    }
    private fun dark() = when (petType) {
        "fox" -> 0xFFB9572F.toInt()
        "bunny" -> 0xFFC9B9CC.toInt()
        else -> 0xFF986B58.toInt()
    }
    private fun belly() = if (petType == "fox") 0xFFFFDDB8.toInt() else 0xFFFFF0E2.toInt()

    private fun fill(c: Canvas, color: Int, rect: RectF, radius: Float = 0f) {
        p.shader = null; p.color = color; p.style = Paint.Style.FILL
        if (radius > 0f) c.drawRoundRect(rect, radius, radius, p) else c.drawOval(rect, p)
    }

    private fun shaded(c: Canvas, rect: RectF, top: Int = light(), bottom: Int = coat()) {
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(top, coat(), bottom), floatArrayOf(0f, .58f, 1f), Shader.TileMode.CLAMP)
        c.drawOval(rect, p); p.shader = null
        p.color = outline; p.style = Paint.Style.STROKE; p.strokeWidth = rect.width() * .012f
        c.drawOval(rect, p); p.style = Paint.Style.FILL
    }

    private fun drawGroundShadow(c: Canvas, u: Float, sleeping: Boolean) {
        p.shader = RadialGradient(10*u, 19.2f*u, if (sleeping) 8*u else 6*u,
            intArrayOf(0x66351F3B, 0x22351F3B, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        c.drawOval(RectF(1*u, 17.2f*u, 19*u, 21*u), p); p.shader = null
    }

    private fun drawTail(c: Canvas, u: Float, sleeping: Boolean) {
        val wag = if (sleeping) 0f else sin(frame / 4.8f) * 1.1f
        val path = Path().apply {
            moveTo(13.7f*u, 13.4f*u)
            cubicTo((16f+wag)*u, 10.8f*u, (18.7f+wag)*u, 12f*u, (19f+wag)*u, 14.2f*u)
            cubicTo((19.2f+wag)*u, 16.6f*u, 16.6f*u, 17.2f*u, 14.1f*u, 15.8f*u)
            close()
        }
        p.color = dark(); c.drawPath(path, p)
        val tail = Path().apply {
            moveTo(14f*u, 13.8f*u)
            cubicTo((16.4f+wag)*u, 11.5f*u, (18.2f+wag)*u, 12.4f*u, (18.2f+wag)*u, 14.1f*u)
            cubicTo((18.1f+wag)*u, 15.8f*u, 16.3f*u, 16.2f*u, 14.3f*u, 15.1f*u)
            close()
        }
        p.shader = LinearGradient(14*u, 12*u, 18*u, 16*u, light(), coat(), Shader.TileMode.CLAMP)
        c.drawPath(tail, p); p.shader = null
        if (petType == "fox") { p.color = 0xFFFFF1D8.toInt(); c.drawCircle((18f+wag)*u, 14.2f*u, 1.05f*u, p) }
    }

    private fun drawBackLegs(c: Canvas, u: Float, sleeping: Boolean, stride: Float) {
        p.color = dark()
        if (sleeping) {
            c.drawOval(RectF(3.1f*u, 15.2f*u, 8.2f*u, 18.1f*u), p)
            c.drawOval(RectF(11.6f*u, 15.2f*u, 16.7f*u, 18.1f*u), p)
        } else {
            c.save(); c.rotate(stride*13f, 5.5f*u, 16.2f*u)
            shaded(c, RectF(3.5f*u, 14.1f*u, 7.2f*u, 18.4f*u))
            c.restore()
            c.save(); c.rotate(-stride*13f, 13.8f*u, 16.2f*u)
            shaded(c, RectF(12.4f*u, 14.1f*u, 16.1f*u, 18.4f*u))
            c.restore()
        }
        p.color = 0xFFFFE7D8.toInt()
        c.drawOval(RectF(3.6f*u, 17.1f*u, 7.2f*u, 18.4f*u), p)
        c.drawOval(RectF(12.4f*u, 17.1f*u, 16*u, 18.4f*u), p)
    }

    private fun drawBody(c: Canvas, u: Float, sleeping: Boolean) {
        val body = if (sleeping) RectF(2.8f*u, 9.2f*u, 17.2f*u, 18.1f*u)
                   else RectF(3.2f*u, 8.7f*u, 16.5f*u, 18.2f*u)
        shaded(c, body)
        // Volumen lateral y luz superior para evitar el aspecto de silueta plana.
        p.shader = RadialGradient(7*u, 10.5f*u, 7*u,
            intArrayOf(0x66FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
        c.drawOval(RectF(3.8f*u, 9.1f*u, 14.8f*u, 17.5f*u), p); p.shader = null
        p.shader = LinearGradient(8*u, 11*u, 12*u, 17*u, 0xFFFFF8EE.toInt(), belly(), Shader.TileMode.CLAMP)
        c.drawOval(if (sleeping) RectF(5.4f*u, 12*u, 14.1f*u, 17.5f*u)
                   else RectF(6.1f*u, 10.8f*u, 13.3f*u, 17.1f*u), p)
        p.shader = null
        p.color = 0x44FFFFFF
        c.drawOval(RectF(5.4f*u, 9.3f*u, 10.8f*u, 10.2f*u), p)
    }

    private fun drawFrontLegs(c: Canvas, u: Float, sleeping: Boolean, stride: Float) {
        if (sleeping) {
            p.color = coat()
            c.drawOval(RectF(5*u, 15.3f*u, 9.2f*u, 18.2f*u), p)
            c.drawOval(RectF(10.5f*u, 15.3f*u, 14.7f*u, 18.2f*u), p)
            p.color = 0xFFFFE9DC.toInt()
            c.drawOval(RectF(5.5f*u, 16.3f*u, 8.8f*u, 18*u, ), p)
            c.drawOval(RectF(10.9f*u, 16.3f*u, 14.2f*u, 18*u), p)
        } else {
            c.save(); c.rotate(-stride*18f, 7*u, 15.8f*u)
            shaded(c, RectF(5.1f*u, 13.3f*u, 8.5f*u, 18.4f*u)); c.restore()
            c.save(); c.rotate(stride*18f, 12.4f*u, 15.8f*u)
            shaded(c, RectF(11*u, 13.3f*u, 14.4f*u, 18.4f*u)); c.restore()
            p.color = 0xFFFFE7D8.toInt()
            c.drawOval(RectF(5*u, 17.2f*u, 8.6f*u, 18.5f*u), p)
            c.drawOval(RectF(10.9f*u, 17.2f*u, 14.5f*u, 18.5f*u), p)
        }
    }

    private fun drawEars(c: Canvas, u: Float, sleeping: Boolean) {
        if (petType == "bunny") {
            val flop = if (sleeping) 48f else sin(frame/12f)*7f
            c.save(); c.rotate(-flop, 6*u, 5*u)
            shaded(c, RectF(3.8f*u, .5f*u, 7.7f*u, 8.2f*u))
            p.color = 0xFFEFAFC9.toInt(); c.drawRoundRect(RectF(4.8f*u, 1.4f*u, 6.8f*u, 7.4f*u), 1*u, 1*u, p)
            c.restore()
            c.save(); c.rotate(flop, 13*u, 5*u)
            shaded(c, RectF(11.4f*u, .5f*u, 15.3f*u, 8.2f*u))
            p.color = 0xFFEFAFC9.toInt(); c.drawRoundRect(RectF(12.3f*u, 1.4f*u, 14.3f*u, 7.4f*u), 1*u, 1*u, p)
            c.restore()
        } else {
            val earPath = Path().apply {
                moveTo(3.2f*u, 7.1f*u); lineTo(3.9f*u, 1.1f*u)
                quadraticTo(4.2f*u, .1f*u, 5.2f*u, 1.2f*u); lineTo(8.1f*u, 7.1f*u); close()
            }
            p.shader = LinearGradient(3*u, 1*u, 8*u, 8*u, light(), coat(), Shader.TileMode.CLAMP)
            c.drawPath(earPath, p); p.shader = null
            c.save(); c.scale(-1f, 1f, 10*u, 0f); c.drawPath(earPath, p); c.restore()
            p.color = if (petType == "fox") 0xFFFFC49A.toInt() else 0xFFEBAFC0.toInt()
            c.drawOval(RectF(4.5f*u, 2.5f*u, 6.4f*u, 6.6f*u), p)
            c.drawOval(RectF(13.6f*u, 2.5f*u, 15.5f*u, 6.6f*u), p)
        }
    }

    private fun drawHead(c: Canvas, u: Float, sleeping: Boolean) {
        val tilt = if (sleeping) 7f else sin(frame/18f)*2.8f
        c.save(); c.rotate(tilt, 10*u, 8*u)
        shaded(c, RectF(2.2f*u, 3.1f*u, 17.8f*u, 13.5f*u))
        // Mejillas, frente y hocico con capas de profundidad.
        p.shader = RadialGradient(7*u, 5.4f*u, 6*u, intArrayOf(0x55FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
        c.drawOval(RectF(3*u, 3.7f*u, 16.8f*u, 12.8f*u), p); p.shader = null
        p.color = belly(); c.drawOval(RectF(7.1f*u, 9.3f*u, 12.9f*u, 12.7f*u), p)
        c.restore()
    }

    private fun drawFace(c: Canvas, u: Float, sleeping: Boolean) {
        val blink = sleeping || frame % 137 in 0..5
        p.color = 0xFFFFB3C5.toInt()
        c.drawOval(RectF(3.8f*u, 9.3f*u, 6.7f*u, 10.8f*u), p)
        c.drawOval(RectF(13.3f*u, 9.3f*u, 16.2f*u, 10.8f*u), p)
        p.color = 0xFF45313E.toInt()
        if (blink) {
            p.style = Paint.Style.STROKE; p.strokeWidth = .25f*u
            c.drawArc(RectF(6*u, 7.3f*u, 8.5f*u, 9.4f*u), 5f, 165f, false, p)
            c.drawArc(RectF(11.5f*u, 7.3f*u, 14*u, 9.4f*u), 5f, 165f, false, p)
            p.style = Paint.Style.FILL
        } else {
            c.drawOval(RectF(6.1f*u, 7.1f*u, 8.4f*u, 9.7f*u), p)
            c.drawOval(RectF(11.6f*u, 7.1f*u, 13.9f*u, 9.7f*u), p)
            p.color = Color.WHITE
            c.drawCircle(6.8f*u, 7.7f*u, .55f*u, p); c.drawCircle(12.3f*u, 7.7f*u, .55f*u, p)
        }
        p.color = if (petType == "fox") 0xFF9F5260.toInt() else 0xFFDB899C.toInt()
        c.drawOval(RectF(9.1f*u, 9.7f*u, 10.9f*u, 10.9f*u), p)
        p.color = 0xFF79505D.toInt(); p.style = Paint.Style.STROKE; p.strokeWidth = .16f*u
        c.drawArc(RectF(8.9f*u, 10.3f*u, 10*u, 11.5f*u), 0f, 90f, false, p)
        c.drawArc(RectF(10*u, 10.3f*u, 11.1f*u, 11.5f*u), 90f, 90f, false, p)
        p.style = Paint.Style.FILL
    }

    private fun drawFurDetails(c: Canvas, u: Float) {
        if (petType == "cat") {
            p.color = 0xFFB47ACB.toInt(); c.drawCircle(10*u, 4.3f*u, .85f*u, p)
            p.color = 0xFFFFDDF3.toInt(); c.drawCircle(10*u, 4.3f*u, .42f*u, p)
            p.color = 0x887A5C62.toInt(); p.strokeWidth = .11f*u
            c.drawLine(4*u, 10.3f*u, 1.8f*u, 9.8f*u, p); c.drawLine(4*u, 10.9f*u, 1.8f*u, 11.1f*u, p)
            c.drawLine(16*u, 10.3f*u, 18.2f*u, 9.8f*u, p); c.drawLine(16*u, 10.9f*u, 18.2f*u, 11.1f*u, p)
        } else if (petType == "fox") {
            p.color = 0xFFFFF0D8.toInt()
            c.drawOval(RectF(8.2f*u, 10.2f*u, 11.8f*u, 12.8f*u), p)
        } else {
            p.color = 0xFFFFB9D1.toInt()
            c.drawOval(RectF(9.1f*u, 10.1f*u, 10.9f*u, 11.2f*u), p)
        }
        if (mood == "play" || mood == "happy") {
            p.color = 0xFFFFD45E.toInt(); c.drawCircle(18.1f*u, 3.3f*u, .85f*u, p)
            p.color = Color.WHITE; c.drawCircle(17.8f*u, 3*u, .27f*u, p)
        }
    }
}
