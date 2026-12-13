package com.sergiodev.adopets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * Usa las poses originales tal como fueron dibujadas.
 * Las secuencias cortas avanzan una sola vez y conservan su pose final.
 */
class PixelPetView(context: Context) : View(context) {
    var petType: String = "cat"
        set(value) { if (field != value) { field = value; stateFrame = 0; invalidate() } }
    var speed: Int = 1
        set(value) { field = value.coerceIn(0, 2); invalidate() }
    var mood: String = "idle"
        set(value) { if (field != value) { field = value; stateFrame = 0; invalidate() } }
    var facing: Float = 1f
        set(value) { field = if (value < 0f) -1f else 1f; invalidate() }
    var depth: Float = 1f
        set(value) { field = value.coerceIn(.78f, 1.12f); invalidate() }

    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }
    private val images = HashMap<String, Bitmap>()
    private var frame = 0
    private var stateFrame = 0

    private fun image(name: String): Bitmap = images.getOrPut(name) {
        context.assets.open("pets/$name").use { BitmapFactory.decodeStream(it) }
            ?: error("No se pudo cargar pets/$name")
    }

    private fun frameRect(bitmap: Bitmap, index: Int, count: Int): Rect {
        val frameWidth = bitmap.width / count
        val left = index.coerceIn(0, count - 1) * frameWidth
        val right = if (index == count - 1) bitmap.width else left + frameWidth
        return Rect(left, 0, right, bitmap.height)
    }

    private fun drawFrame(canvas: Canvas, bitmap: Bitmap, source: Rect, unit: Float) {
        val scale = min(18f * unit / source.width(), 16f * unit / source.height())
        val drawWidth = source.width() * scale
        val drawHeight = source.height() * scale
        val destination = RectF(
            (18f * unit - drawWidth) / 2f,
            (18f * unit - drawHeight) / 2f + .5f * unit,
            (18f * unit + drawWidth) / 2f,
            (18f * unit + drawHeight) / 2f + .5f * unit
        )
        canvas.drawBitmap(bitmap, source, destination, paint)
    }

    private fun still(canvas: Canvas, name: String, unit: Float, index: Int = 0, count: Int = 1) {
        val bitmap = image(name)
        drawFrame(canvas, bitmap, frameRect(bitmap, index, count), unit)
    }

    private fun looping(canvas: Canvas, name: String, count: Int, divisor: Int, unit: Float, reverse: Boolean = false) {
        val bitmap = image(name)
        var index = (stateFrame / divisor) % count
        if (reverse) index = count - 1 - index
        drawFrame(canvas, bitmap, frameRect(bitmap, index, count), unit)
    }

    private fun once(canvas: Canvas, name: String, count: Int, divisor: Int, unit: Float, reverse: Boolean = false) {
        val bitmap = image(name)
        var index = (stateFrame / divisor).coerceAtMost(count - 1)
        if (reverse) index = count - 1 - index
        drawFrame(canvas, bitmap, frameRect(bitmap, index, count), unit)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        frame++
        stateFrame++
        val unit = (width.coerceAtMost(height) / 20f).coerceAtLeast(1f)
        val bob = when (mood) {
            "sleep" -> sin(frame / 19f) * .035f * unit
            "jump" -> abs(sin(stateFrame / 8f)) * .30f * unit
            "play" -> abs(sin(frame / 4f)) * .22f * unit
            "fly" -> sin(frame / 4f) * .42f * unit
            "walk" -> abs(sin(frame / 4f)) * .12f * unit
            "run" -> abs(sin(frame / 2.8f)) * .24f * unit
            else -> sin(frame / 23f) * .035f * unit
        }
        canvas.save()
        val horizontalScale = if (petType == "dragon") depth else facing * depth
        canvas.scale(horizontalScale, depth, width / 2f, height / 2f)
        canvas.translate((width - 18f * unit) / 2f, (height - 18f * unit) / 2f + bob)
        when (petType) {
            "dog" -> drawDog(canvas, unit)
            "dragon" -> drawDragon(canvas, unit)
            else -> drawCat(canvas, unit)
        }
        canvas.restore()
        postInvalidateDelayed(when (speed) { 0 -> 90L; 2 -> 30L; else -> 48L })
    }

    private fun drawCat(canvas: Canvas, unit: Float) {
        when (mood) {
            "jump" -> once(canvas, "cat/gato-saltando-y-callendo.png", 2, 8, unit)
            "sleep" -> {
                if (stateFrame < 20) once(canvas, "cat/gato-cansandose-y-acostandose.png", 2, 10, unit)
                else still(canvas, "cat/gato-acostado-ojos-cerrados.png", unit)
            }
            "rest" -> still(canvas, "cat/acostado-modo-relajarse-en-espera.png", unit)
            "wake" -> still(canvas, "cat/gato-acostado.png", unit)
            "walk", "run" -> {
                // No hay una lámina de pasos del gato: se conserva su pose de pie
                // y el desplazamiento real lo realiza el servicio, sin fingir una caída.
                still(canvas, "cat/gato-parado-mirando-alfrente-1.png", unit)
            }
            "play" -> {
                if (stateFrame < 16) once(canvas, "cat/gato-saltando-y-callendo.png", 2, 8, unit)
                else still(canvas, "cat/gato-parado-mirando-alfrente-1.png", unit)
            }
            else -> {
                // La segunda imagen es un parpadeo ocasional, no un ciclo constante.
                val blink = frame % 190 in 0..5
                still(canvas, if (blink) "cat/gato-parado-mirando-alfrente-2.png"
                    else "cat/gato-parado-mirando-alfrente-1.png", unit)
            }
        }
    }

    private fun drawDog(canvas: Canvas, unit: Float) {
        when (mood) {
            "walk" -> looping(canvas, "dog/perro1-corriendo-lateral.png", 4, 9, unit)
            "run" -> looping(canvas, "dog/perro1-corriendo-lateral.png", 4, 5, unit)
            "play" -> {
                if (stateFrame < 28) once(canvas, "dog/perro1-corriendo-lateral.png", 4, 6, unit)
                else still(canvas, "dog/perro1-quieto-sentado.png", unit)
            }
            "jump" -> once(canvas, "dog/perro1-corriendo-lateral.png", 4, 7, unit)
            "sleep", "rest" -> still(canvas, "dog/perro1-quieto-sentado-tradicional.png", unit)
            "groom" -> still(canvas, "dog/perro1-frontal-sentado.png", unit, 1, 3)
            else -> still(canvas, "dog/perro1-quieto-sentado.png", unit)
        }
    }

    private fun drawDragon(canvas: Canvas, unit: Float) {
        when (mood) {
            "walk", "run", "fly" -> looping(
                canvas,
                if (facing < 0f) "dragon/dragon-lateral-izquierda.png" else "dragon/dragon-lateral-derecha.png",
                4, when (mood) { "fly" -> 5; "run" -> 5; else -> 9 }, unit
            )
            "jump" -> once(canvas, "dragon/dragon-frontal-animaciones.png", 3, 9, unit)
            "play" -> {
                if (stateFrame < 28) once(canvas, "dragon/dragon-lateral-derecha.png", 4, 7, unit)
                else still(canvas, "dragon/dragon-frontal-animaciones.png", unit, 0, 3)
            }
            "sleep", "rest" -> still(canvas, "dragon/dragon-frontal-animaciones.png", unit, 1, 3)
            "groom" -> still(canvas, "dragon/dragon-lateral-izquierda.png", unit, 1, 4)
            else -> still(canvas, "dragon/dragon-frontal-animaciones.png", unit, 0, 3)
        }
    }
}
