package com.sergiodev.adopets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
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
 * Mascota dibujada como un pequeño modelo 2.5D en perspectiva de tres cuartos:
 * volumen corporal, cuello, hocico, orejas, cola y cuatro extremidades separadas.
 */
class PixelPetView(context: Context) : View(context) {
    var petType: String = "cat"
        set(value) { field = value; invalidate() }
    var variant: Int = 0
        set(value) { field = value.coerceIn(0, 2); invalidate() }
    var speed: Int = 1
        set(value) { field = value.coerceIn(0, 2); invalidate() }
    var mood: String = "idle"
        set(value) { field = value; invalidate() }
    var facing: Float = 1f
        set(value) { field = if (value < 0f) -1f else 1f; invalidate() }
    var depth: Float = 1f
        set(value) { field = value.coerceIn(.78f, 1.12f); invalidate() }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = false }
    private val catSetBitmap: Bitmap by lazy { context.assets.open("catset.png").use { BitmapFactory.decodeStream(it) } }
    private val dragonSheetBitmap: Bitmap by lazy {
        val decoded = context.assets.open("images/dragon-sheet.jpg").use {
            BitmapFactory.decodeStream(it)
        }
        val keyed = decoded.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(keyed.width * keyed.height)
        keyed.getPixels(pixels, 0, keyed.width, 0, 0, keyed.width, keyed.height)
        for (i in pixels.indices) {
            val color = pixels[i]
            if (Color.red(color) >= 247 && Color.green(color) >= 247 && Color.blue(color) >= 247) {
                pixels[i] = Color.TRANSPARENT
            }
        }
        keyed.setPixels(pixels, 0, keyed.width, 0, 0, keyed.width, keyed.height)
        keyed
    }
    private var frame = 0
    private val outline = 0xFF624653.toInt()

    private fun base(): Int = when (petType) {
        "fox" -> intArrayOf(0xFFE9853D.toInt(), 0xFFCC6A35.toInt(), 0xFFE6A15A.toInt())[variant]
        "bunny" -> intArrayOf(0xFFF1E8E0.toInt(), 0xFFD9C8E9.toInt(), 0xFFB9C5D7.toInt())[variant]
        "dog" -> intArrayOf(0xFFC98F5B.toInt(), 0xFF8A6049.toInt(), 0xFFE0B77F.toInt())[variant]
        "panda" -> intArrayOf(0xFFEDEBE8.toInt(), 0xFFD7DCE5.toInt(), 0xFFF5E5D7.toInt())[variant]
        "raccoon" -> intArrayOf(0xFF8B929D.toInt(), 0xFF656D7B.toInt(), 0xFFB5A69A.toInt())[variant]
        "dragon" -> intArrayOf(0xFF68B88C.toInt(), 0xFF6E9BD1.toInt(), 0xFFB77ACB.toInt())[variant]
        else -> intArrayOf(0xFFD5A47E.toInt(), 0xFF707887.toInt(), 0xFF3E3B48.toInt())[variant]
    }
    private fun light(): Int = when (petType) {
        "fox" -> 0xFFFFC27D.toInt()
        "bunny" -> 0xFFFFF8F1.toInt()
        "dog" -> 0xFFFFD9A8.toInt()
        "panda" -> 0xFFFFFFFF.toInt()
        "raccoon" -> 0xFFD8DCE2.toInt()
        "dragon" -> 0xFFB9F0C9.toInt()
        else -> if (variant == 2) 0xFFAAA5B7.toInt() else 0xFFFFDDBB.toInt()
    }
    private fun belly(): Int = when (petType) {
        "fox" -> 0xFFFFD8AC.toInt()
        "bunny" -> 0xFFFFF4E9.toInt()
        "dog" -> 0xFFFFE6C8.toInt()
        "panda" -> 0xFFFFFFFF.toInt()
        "raccoon" -> 0xFFE9E7E2.toInt()
        "dragon" -> 0xFFD8F4D9.toInt()
        else -> 0xFFF5E8DB.toInt()
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        frame++
        val u = (width.coerceAtMost(height) / 20f).coerceAtLeast(1f)
        val sleeping = mood == "sleep"
        val airborne = mood == "jump" || mood == "fly"
        val walking = mood == "walk" || mood == "play" || mood == "run"
        val gait = if (walking || airborne) sin(frame / (if (mood == "run") 1.8f else 2.7f)) else 0f
        val bob = when (mood) {
            "sleep" -> sin(frame / 17f) * .10f * u
            "play", "jump" -> abs(sin(frame / 3f)) * 1.05f * u
            "fly" -> sin(frame / 2.2f) * .7f * u
            "walk" -> abs(gait) * .22f * u
            "run" -> abs(gait) * .42f * u
            else -> sin(frame / 11f) * .08f * u
        }
        val ox = (width - 18f * u) / 2f
        val oy = (height - 18f * u) / 2f + bob
        c.save()
        c.scale(facing * depth, depth, width / 2f, height / 2f)
        c.translate(ox, oy)
        if (petType == "cat") {
            drawCatSet(c, u)
            c.restore()
            postInvalidateDelayed(when (speed) { 0 -> 90L; 2 -> 30L; else -> 48L })
            return
        }
        if (petType == "dragon") {
            drawDragonSprite(c, u)
            c.restore()
            postInvalidateDelayed(when (speed) { 0 -> 90L; 2 -> 30L; else -> 48L })
            return
        }
        drawGroundShadow(c, u, sleeping || airborne)
        if (sleeping) drawSleepHut(c, u)
        drawWings(c, u)
        drawTail(c, u, sleeping)
        drawFarLegs(c, u, gait, sleeping)
        drawBody(c, u, sleeping)
        drawNeckAndChest(c, u)
        drawNearLegs(c, u, gait, sleeping)
        drawHead(c, u, sleeping)
        drawEars(c, u, sleeping)
        drawMuzzle(c, u, sleeping)
        drawFace(c, u, sleeping)
        drawCoatDetails(c, u)
        c.restore()
        postInvalidateDelayed(when (speed) { 0 -> 90L; 2 -> 30L; else -> 48L })
    }


    /**
     * Gato CATSET original: hoja de ocho poses extraídas de la imagen proporcionada.
     * Cada celda representa una pose real del mismo gato; se escala con nearest-neighbour
     * para conservar los píxeles y no se vuelve a dibujar con el modelo genérico.
     */
    private fun drawCatSet(c: Canvas, u: Float) {
        val index = when (mood) {
            "sleep" -> if (frame % 100 < 78) 6 else 0
            "jump" -> if (sin(frame / 2.6f) > 0f) 2 else 3
            "fly" -> if (sin(frame / 2.4f) > 0f) 2 else 3
            "walk" -> when ((frame / 7) % 3) { 0 -> 1; 1 -> 4; else -> 5 }
            "run" -> if ((frame / 3) % 2 == 0) 4 else 5
            "play" -> if ((frame / 6) % 2 == 0) 2 else 4
            "groom" -> if ((frame / 12) % 2 == 0) 0 else 6
            "land" -> 3
            "wake" -> 4
            else -> if (frame % 150 < 130) 1 else 7
        }
        val source = Rect((index % 4) * 48, (index / 4) * 48,
            (index % 4 + 1) * 48, (index / 4 + 1) * 48)
        val destination = RectF(0f, 0f, 18f * u, 18f * u)
        p.alpha = 255
        p.shader = null
        p.style = Paint.Style.FILL
        c.drawBitmap(catSetBitmap, source, destination, p)
    }


    /**
     * Dragón original del sprite sheet subido al repositorio.
     * La hoja 4x4 conserva sus poses y se elimina únicamente el fondo blanco del JPG.
     */
    private fun drawDragonSprite(c: Canvas, u: Float) {
        val sequence = when (mood) {
            "fly" -> intArrayOf(8, 9, 10, 11, 12, 13, 14, 15)
            "jump" -> intArrayOf(4, 5, 6, 7)
            "walk" -> intArrayOf(0, 1, 2, 3)
            "run", "play" -> intArrayOf(4, 5, 6, 7)
            "sleep" -> intArrayOf(12, 12, 13, 13)
            "land" -> intArrayOf(7, 6, 5, 4)
            else -> intArrayOf(0, 1, 2, 3, 8, 9, 10, 11)
        }
        val frameDelay = if (mood == "fly" || mood == "run") 4 else 7
        val index = sequence[(frame / frameDelay) % sequence.size]
        val cell = 64
        val source = Rect((index % 4) * cell, (index / 4) * cell,
            (index % 4 + 1) * cell, (index / 4 + 1) * cell)
        val destination = RectF(-1f * u, -1f * u, 19f * u, 19f * u)
        p.alpha = 255
        p.color = Color.WHITE
        p.shader = null
        p.style = Paint.Style.FILL
        c.drawBitmap(dragonSheetBitmap, source, destination, p)
    }

    private fun drawGroundShadow(c: Canvas, u: Float, sleeping: Boolean) {
        p.shader = RadialGradient(9*u, 16.8f*u, 7*u,
            intArrayOf(0x66301D35, 0x22301D35, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        c.drawOval(RectF(1*u, 15.5f*u, 17*u, 18*u), p)
        p.shader = null
    }

    private fun drawSleepHut(c: Canvas, u: Float) {
        p.color = 0xFF80629A.toInt()
        val roof = Path().apply { moveTo(1.5f*u, 11.5f*u); lineTo(9*u, 5.8f*u); lineTo(16.5f*u, 11.5f*u); close() }
        c.drawPath(roof, p)
        p.color = 0xFFB58ACB.toInt()
        c.drawRoundRect(RectF(2.5f*u, 10.5f*u, 15.5f*u, 17.2f*u), 1.1f*u, 1.1f*u, p)
        p.color = 0xFF48324F.toInt()
        c.drawRoundRect(RectF(6.1f*u, 12.5f*u, 12.1f*u, 17.3f*u), 2.7f*u, 2.7f*u, p)
        p.color = 0xFFFFE6A8.toInt()
        c.drawCircle(13.7f*u, 12.1f*u, .45f*u, p)
    }

    private fun drawWings(c: Canvas, u: Float) {
        if (petType != "dragon") return
        val flap = if (mood == "fly") sin(frame / 1.65f) * 2.2f else sin(frame / 8f) * .35f
        p.color = 0xFF4D9B82.toInt()
        val farWing = Path().apply {
            moveTo(8.8f*u, 8.2f*u)
            cubicTo(5.2f*u, (7f-flap)*u, (2.3f-flap)*u, (1.2f+flap)*u, 3.2f*u, (9.8f-flap)*u)
            lineTo(8.8f*u, 11.2f*u)
            close()
        }
        val nearWing = Path().apply {
            moveTo(10.8f*u, 8.4f*u)
            cubicTo(14.2f*u, (6.4f+flap)*u, 17.8f*u, (1.1f+flap)*u, 17.1f*u, (10.1f+flap)*u)
            lineTo(11.4f*u, 11.2f*u)
            close()
        }
        c.drawPath(farWing, p)
        p.color = 0xFF78C9A3.toInt()
        c.drawPath(nearWing, p)
        p.color = 0xFFB9F0C9.toInt()
        p.style = Paint.Style.STROKE
        p.strokeWidth = .12f*u
        c.drawLine(10.8f*u, 8.5f*u, 16.7f*u, (2.2f+flap)*u, p)
        p.style = Paint.Style.FILL
    }

    private fun drawTail(c: Canvas, u: Float, sleeping: Boolean) {
        val wag = if (sleeping) 0f else sin(frame / 4.7f) * .35f
        when (petType) {
            "panda" -> {
                p.color = base()
                c.drawCircle(15.2f*u, 13.2f*u, 1.15f*u, p)
            }
            "dragon" -> {
                val tail = Path().apply {
                    moveTo(12*u, 12.5f*u)
                    cubicTo(17*u, 13*u, (18f+wag)*u, 8*u, (16f+wag)*u, 7*u)
                    lineTo((18f+wag)*u, 5.7f*u)
                    lineTo((15.8f+wag)*u, 6.2f*u)
                    close()
                }
                p.color = base()
                c.drawPath(tail, p)
                p.color = 0xFFFFD36D.toInt()
                c.drawCircle((17f+wag)*u, 6.2f*u, .35f*u, p)
            }
            else -> {
                val path = Path().apply {
                    moveTo(12.3f*u, 12.4f*u)
                    cubicTo((17f+wag)*u, 13*u, (18f+wag)*u, 7*u, (15.2f+wag)*u, 7.1f*u)
                }
                p.color = base()
                p.style = Paint.Style.STROKE
                p.strokeWidth = if (petType == "dog") 1.7f*u else 2.15f*u
                p.strokeCap = Paint.Cap.ROUND
                c.drawPath(path, p)
                p.color = light()
                p.strokeWidth = .8f*u
                c.drawLine(16.5f*u, 8.1f*u, 15.2f*u, 7.6f*u, p)
                p.style = Paint.Style.FILL
                if (petType == "fox") {
                    p.color = 0xFFFFF1D8.toInt()
                    c.drawCircle((15.2f+wag)*u, 7.1f*u, 1.05f*u, p)
                } else if (petType == "raccoon") {
                    p.color = 0xFF353B49.toInt()
                    c.drawCircle((16.2f+wag)*u, 7.65f*u, .52f*u, p)
                    c.drawCircle((15.2f+wag)*u, 7.1f*u, .42f*u, p)
                }
            }
        }
    }

    private fun drawFarLegs(c: Canvas, u: Float, gait: Float, sleeping: Boolean) {
        val swing = if (sleeping) 0f else gait * (if (mood == "fly" || mood == "jump") .28f else 1.05f)
        val tucked = mood == "fly" || mood == "jump"
        drawLeg(c, u, 5.2f, 12.1f, -swing, shade(base(), .68f), false, tucked)
        drawLeg(c, u, 12.1f, 11.9f, swing, shade(base(), .68f), false, tucked)
    }

    private fun drawLeg(c: Canvas, u: Float, hipX: Float, hipY: Float, phase: Float, color: Int, near: Boolean, tucked: Boolean) {
        val lift = if (tucked) -1.5f else maxOf(0f, -phase) * .72f
        val reach = if (tucked) phase * .25f else phase
        val kneeX = hipX + reach * .72f
        val kneeY = hipY + (if (tucked) 1.7f else 2.35f + lift)
        val pawX = kneeX + reach * .48f
        val pawY = if (tucked) kneeY + 1.05f else 16.8f + lift
        p.color = color
        c.drawRoundRect(RectF((hipX - .72f)*u, hipY*u, (kneeX + .72f)*u, kneeY*u), .72f*u, .72f*u, p)
        p.color = if (near) base() else shade(base(), .78f)
        c.drawRoundRect(RectF((kneeX - .62f)*u, (kneeY - .1f)*u, (pawX + .62f)*u, pawY*u), .58f*u, .58f*u, p)
        p.color = if (near) belly() else shade(belly(), .82f)
        c.drawOval(RectF((pawX - .85f)*u, (pawY - .45f)*u, (pawX + .9f)*u, (pawY + .28f)*u), p)
    }

    private fun drawBody(c: Canvas, u: Float, sleeping: Boolean) {
        val rect = if (sleeping) RectF(3*u, 8.8f*u, 15.1f*u, 16.1f*u)
                   else RectF(2.8f*u, 7.5f*u, 15.4f*u, 15.7f*u)
        p.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(light(), base(), shade(base(), .68f)), null, Shader.TileMode.CLAMP)
        c.drawOval(rect, p)
        p.shader = null
        p.color = outline
        p.style = Paint.Style.STROKE
        p.strokeWidth = .11f*u
        c.drawOval(rect, p)
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(5*u, 10*u, 12*u, 16*u, 0xFFFFF8EF.toInt(), belly(), Shader.TileMode.CLAMP)
        c.drawOval(RectF(5.8f*u, 10.1f*u, 12.2f*u, 15.2f*u), p)
        p.shader = null
        p.color = 0x44FFFFFF
        c.drawOval(RectF(4.4f*u, 8.3f*u, 9.4f*u, 9.7f*u), p)
    }

    private fun drawNeckAndChest(c: Canvas, u: Float) {
        p.shader = LinearGradient(8*u, 7*u, 13*u, 13*u, light(), base(), Shader.TileMode.CLAMP)
        c.drawOval(RectF(8*u, 6.6f*u, 14.7f*u, 13.1f*u), p)
        p.shader = null
        p.color = belly()
        c.drawOval(RectF(9*u, 9.3f*u, 13.7f*u, 14.2f*u), p)
    }

    private fun drawNearLegs(c: Canvas, u: Float, gait: Float, sleeping: Boolean) {
        if (sleeping) {
            p.color = base()
            c.drawRoundRect(RectF(4.1f*u, 14.1f*u, 8.3f*u, 16.2f*u), 1*u, 1*u, p)
            c.drawRoundRect(RectF(10.1f*u, 14.1f*u, 14.2f*u, 16.2f*u), 1*u, 1*u, p)
            return
        }
        val swing = if (mood == "fly" || mood == "jump") .24f else gait
        val tucked = mood == "fly" || mood == "jump"
        drawLeg(c, u, 4.9f, 12.2f, swing, base(), true, tucked)
        drawLeg(c, u, 11.7f, 12.0f, -swing, base(), true, tucked)
    }

    private fun drawHead(c: Canvas, u: Float, sleeping: Boolean) {
        val tilt = if (sleeping) 8f else sin(frame / 15f) * 2f
        c.save()
        c.rotate(tilt, 11*u, 7*u)
        p.shader = LinearGradient(7*u, 2*u, 15*u, 11*u, light(), base(), Shader.TileMode.CLAMP)
        c.drawOval(RectF(6.5f*u, 2.4f*u, 16.3f*u, 11.1f*u), p)
        p.shader = null
        p.color = outline
        p.style = Paint.Style.STROKE
        p.strokeWidth = .10f*u
        c.drawOval(RectF(6.5f*u, 2.4f*u, 16.3f*u, 11.1f*u), p)
        p.style = Paint.Style.FILL
        p.color = 0x55FFFFFF
        c.drawOval(RectF(8*u, 3.2f*u, 12.8f*u, 4.5f*u), p)
        c.restore()
    }

    private fun drawEars(c: Canvas, u: Float, sleeping: Boolean) {
        when (petType) {
            "bunny" -> {
                val flap = if (sleeping) 20f else sin(frame/10f)*6f
                c.save()
                c.rotate(-flap, 9*u, 4*u)
                p.shader = LinearGradient(8*u, 0f, 11*u, 7*u, light(), base(), Shader.TileMode.CLAMP)
                c.drawRoundRect(RectF(7.7f*u, .2f*u, 10.2f*u, 7.1f*u), 1.2f*u, 1.2f*u, p)
                p.shader = null
                p.color = 0xFFEFAFC8.toInt()
                c.drawRoundRect(RectF(8.3f*u, 1*u, 9.6f*u, 6.3f*u), .6f*u, .6f*u, p)
                c.restore()
                c.save()
                c.rotate(flap, 13*u, 4*u)
                p.color = light()
                c.drawRoundRect(RectF(12*u, .1f*u, 14.5f*u, 7*u), 1.2f*u, 1.2f*u, p)
                p.color = 0xFFEFAFC8.toInt()
                c.drawRoundRect(RectF(12.6f*u, 1*u, 13.9f*u, 6.2f*u), .6f*u, .6f*u, p)
                c.restore()
            }
            "dog" -> {
                p.color = base()
                c.drawOval(RectF(5.2f*u, 2.5f*u, 8.8f*u, 8.1f*u), p)
                c.drawOval(RectF(13.8f*u, 2.5f*u, 17.1f*u, 8.1f*u), p)
                p.color = 0xFF9B6655.toInt()
                c.drawOval(RectF(5.9f*u, 4*u, 8*u, 7.5f*u), p)
                c.drawOval(RectF(14.5f*u, 4*u, 16.4f*u, 7.5f*u), p)
            }
            "panda" -> {
                p.color = 0xFF292D36.toInt()
                c.drawCircle(7.9f*u, 3.7f*u, 2.2f*u, p)
                c.drawCircle(14.8f*u, 3.7f*u, 2.2f*u, p)
                p.color = 0xFFFFF8F1.toInt()
                c.drawCircle(7.9f*u, 3.7f*u, .85f*u, p)
                c.drawCircle(14.8f*u, 3.7f*u, .85f*u, p)
            }
            "dragon" -> {
                val left = Path().apply { moveTo(7*u, 5*u); lineTo(7.2f*u, .4f*u); lineTo(10.4f*u, 4.3f*u); close() }
                val right = Path().apply { moveTo(12.2f*u, 4.3f*u); lineTo(15.3f*u, .4f*u); lineTo(15.5f*u, 5*u); close() }
                p.color = 0xFFFFD36D.toInt()
                c.drawPath(left, p)
                c.drawPath(right, p)
            }
            else -> {
                val left = Path().apply { moveTo(7.2f*u, 5*u); lineTo(7.7f*u, .5f*u); lineTo(10.5f*u, 4.1f*u); close() }
                val right = Path().apply { moveTo(12.2f*u, 4.3f*u); lineTo(14.8f*u, .7f*u); lineTo(15.5f*u, 5.1f*u); close() }
                p.color = base()
                c.drawPath(left, p)
                c.drawPath(right, p)
                p.color = if (petType == "fox") 0xFFFFD0A0.toInt() else 0xFFEFAFC0.toInt()
                c.drawOval(RectF(8.1f*u, 2.1f*u, 9.3f*u, 4.1f*u), p)
                c.drawOval(RectF(13.7f*u, 2.1f*u, 14.7f*u, 4.1f*u), p)
            }
        }
    }

    private fun drawMuzzle(c: Canvas, u: Float, sleeping: Boolean) {
        p.shader = LinearGradient(12*u, 7*u, 16*u, 10*u, 0xFFFFF8EE.toInt(), belly(), Shader.TileMode.CLAMP)
        c.drawOval(RectF(11.4f*u, 7.1f*u, 16.4f*u, 10.5f*u), p)
        p.shader = null
        p.color = if (petType == "fox") 0xFF7C3940.toInt() else 0xFFDB8B9D.toInt()
        c.drawOval(RectF(14.1f*u, 8*u, 15.5f*u, 9*u), p)
        p.color = 0xFF76505C.toInt()
        p.strokeWidth = .14f*u
        p.style = Paint.Style.STROKE
        c.drawArc(RectF(13.9f*u, 8.7f*u, 14.9f*u, 9.8f*u), 0f, 90f, false, p)
        p.style = Paint.Style.FILL
    }

    private fun drawFace(c: Canvas, u: Float, sleeping: Boolean) {
        val closed = sleeping || frame % 120 in 0..4
        if (petType == "panda") {
            p.color = 0xFF292D36.toInt()
            c.drawOval(RectF(8.5f*u, 5.1f*u, 11.2f*u, 8.2f*u), p)
            c.drawOval(RectF(12.4f*u, 5.1f*u, 15.1f*u, 8.2f*u), p)
        } else if (petType == "raccoon") {
            p.color = 0xFF3C4654.toInt()
            c.drawOval(RectF(8.2f*u, 5.2f*u, 11.6f*u, 8.1f*u), p)
            c.drawOval(RectF(12.1f*u, 5.2f*u, 15.4f*u, 8.1f*u), p)
        }
        p.color = 0xFF493343.toInt()
        if (closed) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = .22f*u
            c.drawArc(RectF(9.2f*u, 5.5f*u, 11.2f*u, 7.5f*u), 5f, 165f, false, p)
            p.style = Paint.Style.FILL
        } else {
            c.drawOval(RectF(9.4f*u, 5.5f*u, 10.7f*u, 7.6f*u), p)
            p.color = Color.WHITE
            c.drawCircle(9.8f*u, 6.1f*u, .28f*u, p)
        }
        p.color = 0x66E98EAA
        c.drawOval(RectF(8.2f*u, 7.3f*u, 9.4f*u, 8.1f*u), p)
        if (petType == "cat") {
            p.color = 0x887A5C62.toInt()
            p.strokeWidth = .08f*u
            c.drawLine(8.5f*u, 8.2f*u, 6.8f*u, 7.9f*u, p)
            c.drawLine(8.4f*u, 8.6f*u, 6.7f*u, 8.8f*u, p)
        }
    }

    private fun drawCoatDetails(c: Canvas, u: Float) {
        if (petType == "fox") {
            p.color = 0xFFFFF0D8.toInt()
            c.drawOval(RectF(13.2f*u, 8.2f*u, 16.2f*u, 10.2f*u), p)
        } else if (petType == "dog") {
            p.color = 0xFF8B5A45.toInt()
            c.drawOval(RectF(7.2f*u, 8.4f*u, 8.2f*u, 9.2f*u), p)
        } else if (petType == "dragon") {
            p.color = 0xFFFFD36D.toInt()
            c.drawOval(RectF(7.4f*u, 10.2f*u, 8.2f*u, 10.8f*u), p)
            c.drawOval(RectF(13.6f*u, 10.2f*u, 14.4f*u, 10.8f*u), p)
        } else if (petType == "cat" && variant == 1) {
            p.color = 0xFF424653.toInt()
            c.drawOval(RectF(10.3f*u, 3*u, 11.1f*u, 4.7f*u), p)
        } else if (petType == "bunny") {
            p.color = 0x66D7A3B7
            c.drawCircle(11.8f*u, 10.8f*u, .32f*u, p)
        }
        if (mood == "play") {
            p.color = 0xFFFFD45E.toInt()
            c.drawCircle(16.7f*u, 2.3f*u, .55f*u, p)
        }
    }

    private fun shade(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0,255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0,255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0,255)
        return Color.rgb(r,g,b)
    }
}
