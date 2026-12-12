package com.sergiodev.adopets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.LinearGradient
import android.graphics.Shader
import android.view.View
import kotlin.math.sin
import kotlin.math.cos

class PixelPetView(context: Context) : View(context) {
    var petType: String = "cat"
        set(value) { field = value; invalidate() }
    var speed: Int = 1
        set(value) { field = value.coerceIn(0, 2); invalidate() }
    var mood: String = "idle"
        set(value) { field = value; invalidate() }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var frame = 0
    private val dark = Color.rgb(65, 45, 69)
    private fun color(hex: Long) = (0xFF000000L or hex).toInt()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        frame++
        val unit = (width.coerceAtMost(height) / 19f).coerceAtLeast(1f)
        val bob = when (mood) {
            "sleep" -> sin(frame / 18f) * unit * .8f
            "play" -> absSin(frame / 3.5f) * unit * 2.2f
            "walk" -> sin(frame / 3f) * unit * .6f
            else -> sin(frame / 10f) * unit * .45f
        }
        val x = (width - unit * 17f) / 2f
        val y = (height - unit * 17f) / 2f + bob
        canvas.save()
        canvas.translate(x, y)
        // Sombra suave para separar el personaje del fondo.
        p.color = 0x55301D43
        canvas.drawOval(RectF(3*unit, 15.1f*unit, 14.5f*unit, 16.4f*unit), p)
        drawTail(canvas, unit)
        drawBody(canvas, unit, bob)
        drawEars(canvas, unit)
        drawFace(canvas, unit)
        drawAccessories(canvas, unit)
        canvas.restore()
        postInvalidateDelayed(when (speed) { 0 -> 130L; 2 -> 35L; else -> 70L })
    }

    private fun drawBody(c: Canvas, u: Float, bob: Float) {
        val body = if (petType == "fox") 0xFFE58A42.toInt() else if (petType == "bunny") 0xFFF2E7F5.toInt() else 0xFFF3CDA9.toInt()
        val light = if (petType == "fox") 0xFFFFB76C.toInt() else if (petType == "bunny") 0xFFFFFFFF.toInt() else 0xFFFFE8C9.toInt()
        p.shader = LinearGradient(4*u, 5*u, 14*u, 15*u, light, body, Shader.TileMode.CLAMP)
        c.drawOval(RectF(3.7f*u, 7.1f*u, 14.1f*u, 15.8f*u), p)
        p.shader = null
        // Barriguita iluminada y patitas con volumen.
        p.color = if (petType == "fox") 0xFFFFD7A8.toInt() else 0xFFFFF3E2.toInt()
        c.drawOval(RectF(6.1f*u, 10.1f*u, 12.2f*u, 14.7f*u), p)
        val legShift = if (mood == "walk" || mood == "play") sin(frame/3f)*u*.8f else 0f
        p.color = body
        c.drawRoundRect(RectF(4.5f*u, 13.1f*u, 7.1f*u, 16.1f*u), .9f*u, .9f*u, p)
        c.drawRoundRect(RectF((10.5f+legShift/u)*u, 13.1f*u, (13.1f+legShift/u)*u, 16.1f*u), .9f*u, .9f*u, p)
        p.color = 0xFFFFE9D5.toInt()
        c.drawOval(RectF(4.4f*u, 15.1f*u, 7.2f*u, 16.1f*u), p)
        c.drawOval(RectF((10.4f+legShift/u)*u, 15.1f*u, (13.2f+legShift/u)*u, 16.1f*u), p)
    }

    private fun drawTail(c: Canvas, u: Float) {
        val fox = petType == "fox"
        val sway = sin(frame / 5f) * u * .9f
        p.color = if (fox) 0xFFE17B35.toInt() else if (petType == "bunny") 0xFFFDF7FF.toInt() else 0xFFE8BFA0.toInt()
        c.drawOval(RectF(12.2f*u, 9.2f*u+sway, 17.2f*u, 12.7f*u+sway), p)
        p.color = if (fox) 0xFFFFE8C8.toInt() else 0xFFFFF4EA.toInt()
        c.drawOval(RectF(14.3f*u, 9.7f*u+sway, 17.1f*u, 12.1f*u+sway), p)
    }

    private fun drawEars(c: Canvas, u: Float) {
        if (petType == "bunny") {
            p.color = 0xFFF5EAF7.toInt()
            val tilt = sin(frame/12f)*u*.35f
            c.save(); c.rotate(-7f, 6*u, 5*u)
            c.drawRoundRect(RectF(4.4f*u, .1f*u, 7.2f*u, 7.2f*u), 1.3f*u, 1.3f*u, p)
            p.color = 0xFFF2AFCB.toInt(); c.drawRoundRect(RectF(5.1f*u, 1*u, 6.5f*u, 6.2f*u), .7f*u, .7f*u, p); c.restore()
            p.color = 0xFFF5EAF7.toInt()
            c.save(); c.rotate(7f, 11*u, 5*u)
            c.drawRoundRect(RectF(9.8f*u, .1f*u, 12.6f*u, 7.2f*u), 1.3f*u, 1.3f*u, p)
            p.color = 0xFFF2AFCB.toInt(); c.drawRoundRect(RectF(10.5f*u, 1*u, 11.9f*u, 6.2f*u), .7f*u, .7f*u, p); c.restore()
        } else {
            val base = if (petType == "fox") 0xFFE58A42.toInt() else 0xFFF3CDA9.toInt()
            p.color = base
            c.drawRoundRect(RectF(3.8f*u, 1.5f*u, 7.9f*u, 8.2f*u), 1.2f*u, 1.2f*u, p)
            c.drawRoundRect(RectF(10.1f*u, 1.5f*u, 14.2f*u, 8.2f*u), 1.2f*u, 1.2f*u, p)
            p.color = if (petType == "fox") 0xFFFFD0A0.toInt() else 0xFFFFB7C8.toInt()
            c.drawRoundRect(RectF(4.8f*u, 3*u, 6.9f*u, 7.1f*u), .8f*u, .8f*u, p)
            c.drawRoundRect(RectF(11.1f*u, 3*u, 13.2f*u, 7.1f*u), .8f*u, .8f*u, p)
        }
    }

    private fun drawFace(c: Canvas, u: Float) {
        p.color = if (petType == "fox") 0xFFFFE1BF.toInt() else if (petType == "bunny") 0xFFFFFFFF.toInt() else 0xFFFFEAD4.toInt()
        c.drawOval(RectF(3.2f*u, 4.2f*u, 14.8f*u, 12.4f*u), p)
        // Mejillas rosadas, ojos brillantes y hocico.
        p.color = 0x66F28BAF
        c.drawOval(RectF(3.8f*u, 9*u, 6.2f*u, 10.2f*u), p)
        c.drawOval(RectF(11.8f*u, 9*u, 14.2f*u, 10.2f*u), p)
        val blink = frame % 90 in 0..3
        p.color = dark
        if (mood == "sleep" || blink) {
            p.strokeWidth = .22f*u; p.style = Paint.Style.STROKE
            c.drawArc(RectF(5.2f*u, 7.2f*u, 7.7f*u, 9.1f*u), 10f, 160f, false, p)
            c.drawArc(RectF(10.3f*u, 7.2f*u, 12.8f*u, 9.1f*u), 10f, 160f, false, p)
            p.style = Paint.Style.FILL
        } else {
            c.drawOval(RectF(5.5f*u, 7.1f*u, 7.5f*u, 9.5f*u), p)
            c.drawOval(RectF(10.5f*u, 7.1f*u, 12.5f*u, 9.5f*u), p)
            p.color = Color.WHITE
            c.drawCircle(6.2f*u, 7.6f*u, .45f*u, p); c.drawCircle(11.2f*u, 7.6f*u, .45f*u, p)
        }
        p.color = 0xFFB96C80.toInt()
        c.drawCircle(9*u, 10*u, .55f*u, p)
        p.color = 0xFF8A5365.toInt(); p.strokeWidth = .16f*u; p.style = Paint.Style.STROKE
        c.drawArc(RectF(8.1f*u, 10*u, 9*u, 10.9f*u), 0f, 90f, false, p)
        c.drawArc(RectF(9*u, 10*u, 9.9f*u, 10.9f*u), 90f, 90f, false, p)
        p.style = Paint.Style.FILL
    }

    private fun drawAccessories(c: Canvas, u: Float) {
        if (mood == "play") {
            p.color = 0xFFFFD45E.toInt()
            c.drawCircle(15.4f*u, 3.2f*u, .8f*u, p)
            p.color = Color.WHITE; c.drawCircle(15.1f*u, 2.9f*u, .25f*u, p)
        }
        if (petType == "cat") {
            p.color = 0xFFB67AD9.toInt()
            c.drawCircle(9*u, 5.1f*u, .7f*u, p)
            p.color = 0xFFFFD6EE.toInt(); c.drawCircle(9*u, 5.1f*u, .35f*u, p)
        }
    }

    private fun absSin(value: Float) = kotlin.math.abs(sin(value))
}
