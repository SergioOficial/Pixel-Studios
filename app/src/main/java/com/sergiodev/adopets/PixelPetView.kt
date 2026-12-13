package com.sergiodev.adopets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * Renderiza exclusivamente las cuatro mascotas originales del repositorio:
 * CATSET, perro pixel art, perro salchicha y dragón original.
 */
class PixelPetView(context: Context) : View(context) {
    var petType: String = "cat"
        set(value) { field = value; invalidate() }
    var speed: Int = 1
        set(value) { field = value.coerceIn(0, 2); invalidate() }
    var mood: String = "idle"
        set(value) { field = value; invalidate() }
    var facing: Float = 1f
        set(value) { field = if (value < 0f) -1f else 1f; invalidate() }
    var depth: Float = 1f
        set(value) { field = value.coerceIn(.78f, 1.12f); invalidate() }

    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }
    private val catSheet by lazy { loadKeyed("images/cat-sheet.jpg", .08f, 42) }
    private val dogSheet by lazy { loadKeyed("images/dog-sheet.png", .60f, 35) }
    private val dachshundSheet by lazy { loadKeyed("images/dachshund-sheet.jpg", .04f, 42) }
    private val dragonSheet by lazy { loadDragon() }
    private var frame = 0

    private fun loadKeyed(path: String, backgroundY: Float, tolerance: Int): Bitmap {
        val decoded = context.assets.open(path).use { BitmapFactory.decodeStream(it) }
            ?: error("No se pudo abrir el sprite: $path")
        val bitmap = decoded.copy(Bitmap.Config.ARGB_8888, true)
        val sampleY = (bitmap.height * backgroundY).toInt().coerceIn(0, bitmap.height - 1)
        val background = bitmap.getPixel(2.coerceAtMost(bitmap.width - 1), sampleY)
        val br = Color.red(background)
        val bg = Color.green(background)
        val bb = Color.blue(background)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        for (i in pixels.indices) {
            val color = pixels[i]
            val distance = abs(Color.red(color) - br) +
                abs(Color.green(color) - bg) + abs(Color.blue(color) - bb)
            if (distance <= tolerance) pixels[i] = Color.TRANSPARENT
        }
        bitmap.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return bitmap
    }

    private fun loadDragon(): Bitmap {
        val decoded = context.assets.open("images/dragon-sheet.jpg").use {
            BitmapFactory.decodeStream(it)
        } ?: error("No se pudo abrir el dragón")
        val bitmap = decoded.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        for (i in pixels.indices) {
            val color = pixels[i]
            if (Color.red(color) >= 247 && Color.green(color) >= 247 && Color.blue(color) >= 247) {
                pixels[i] = Color.TRANSPARENT
            }
        }
        bitmap.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return bitmap
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        frame++
        val unit = (width.coerceAtMost(height) / 20f).coerceAtLeast(1f)
        val bob = when (mood) {
            "sleep" -> sin(frame / 17f) * .10f * unit
            "jump", "play" -> abs(sin(frame / 3f)) * .8f * unit
            "fly" -> sin(frame / 2.2f) * .65f * unit
            "walk" -> abs(sin(frame / 3f)) * .18f * unit
            "run" -> abs(sin(frame / 2f)) * .35f * unit
            else -> sin(frame / 11f) * .06f * unit
        }
        canvas.save()
        canvas.scale(facing * depth, depth, width / 2f, height / 2f)
        val left = (width - 18f * unit) / 2f
        val top = (height - 18f * unit) / 2f + bob
        canvas.translate(left, top)
        when (petType) {
            "cat" -> drawCat(canvas, unit)
            "dog" -> drawDog(canvas, unit)
            "dachshund" -> drawDachshund(canvas, unit)
            "dragon" -> drawDragon(canvas, unit)
            else -> drawCat(canvas, unit)
        }
        canvas.restore()
        postInvalidateDelayed(when (speed) { 0 -> 90L; 2 -> 30L; else -> 48L })
    }

    private fun rect(bitmap: Bitmap, x: Float, y: Float, w: Float, h: Float): Rect {
        return Rect(
            (x * bitmap.width).toInt().coerceIn(0, bitmap.width - 1),
            (y * bitmap.height).toInt().coerceIn(0, bitmap.height - 1),
            ((x + w) * bitmap.width).toInt().coerceIn(1, bitmap.width),
            ((y + h) * bitmap.height).toInt().coerceIn(1, bitmap.height)
        )
    }

    private fun drawFrame(canvas: Canvas, bitmap: Bitmap, source: Rect, unit: Float,
                          targetWidth: Float = 18f * unit, targetHeight: Float = 16f * unit) {
        val scale = min(targetWidth / source.width().toFloat(), targetHeight / source.height().toFloat())
        val drawWidth = source.width() * scale
        val drawHeight = source.height() * scale
        val destination = RectF(
            (18f * unit - drawWidth) / 2f,
            (18f * unit - drawHeight) / 2f + .5f * unit,
            (18f * unit + drawWidth) / 2f,
            (18f * unit + drawHeight) / 2f + .5f * unit
        )
        paint.alpha = 255
        paint.color = Color.WHITE
        canvas.drawBitmap(bitmap, source, destination, paint)
    }

    /** Hoja CATSET del usuario: cuatro poses por fila, sin redibujar el gato. */
    private fun drawCat(canvas: Canvas, unit: Float) {
        val row = if (mood == "run" || mood == "jump" || mood == "play") 1 else 0
        val pose = when (mood) {
            "sleep" -> 0
            "jump", "play" -> (frame / 5) % 4
            "run" -> (frame / 3) % 4
            "walk" -> (frame / 7) % 4
            else -> if (frame % 150 < 130) 0 else 3
        }
        val x = floatArrayOf(.10f, .34f, .55f, .76f)[pose]
        val y = if (row == 0) .34f else .69f
        drawFrame(canvas, catSheet, rect(catSheet, x, y, .18f, .19f), unit, 18f * unit, 15f * unit)
    }

    /** Perro pixel art negro y canela: poses frontales, marcha lateral y carrera. */
    private fun drawDog(canvas: Canvas, unit: Float) {
        val bitmap = dogSheet
        val pose = when (mood) {
            "walk" -> (frame / 6) % 4
            "run", "play", "jump" -> (frame / 3) % 4
            "sleep" -> 1
            else -> (frame / 18) % 4
        }
        val row = if (mood == "walk" || mood == "run" || mood == "play" || mood == "jump") .42f else .20f
        val source = rect(bitmap, pose * .25f + .015f, row, .22f, .16f)
        drawFrame(canvas, bitmap, source, unit, 18f * unit, 16f * unit)
    }

    /** Perro salchicha: filas originales de idle, walk, run, sniff y sleep. */
    private fun drawDachshund(canvas: Canvas, unit: Float) {
        val bitmap = dachshundSheet
        val (row, pose) = when (mood) {
            "walk" -> .39f to ((frame / 5) % 6)
            "run", "play" -> .51f to ((frame / 3) % 6)
            "jump" -> .88f to 3
            "sleep" -> .88f to 4
            "groom" -> .74f to ((frame / 8) % 5)
            else -> .28f to ((frame / 16) % 6)
        }
        val source = rect(bitmap, pose * (1f / 6f) + .015f, row, .155f, .095f)
        drawFrame(canvas, bitmap, source, unit, 18f * unit, 15f * unit)
    }

    /** Dragón original de 16 poses, conservado sin redibujarlo. */
    private fun drawDragon(canvas: Canvas, unit: Float) {
        val sequence = when (mood) {
            "fly" -> intArrayOf(8, 9, 10, 11, 12, 13, 14, 15)
            "jump" -> intArrayOf(4, 5, 6, 7)
            "walk" -> intArrayOf(0, 1, 2, 3)
            "run", "play" -> intArrayOf(4, 5, 6, 7)
            "sleep" -> intArrayOf(12, 12, 13, 13)
            "land" -> intArrayOf(7, 6, 5, 4)
            else -> intArrayOf(0, 1, 2, 3, 8, 9, 10, 11)
        }
        val index = sequence[(frame / if (mood == "fly" || mood == "run") 4 else 7) % sequence.size]
        val cell = 64
        val source = Rect((index % 4) * cell, (index / 4) * cell,
            (index % 4 + 1) * cell, (index / 4 + 1) * cell)
        drawFrame(canvas, dragonSheet, source, unit, 20f * unit, 18f * unit)
    }
}
