package com.sergiodev.adopets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.sin

class PixelPetView(context: Context) : View(context) {
    var petType: String = "cat"
        set(value) { field = value; invalidate() }
    var speed: Int = 1
        set(value) { field = value.coerceIn(0, 2); invalidate() }

    private val paint = Paint().apply { isAntiAlias = false }
    private var frame = 0
    private val cat = arrayOf(
        "....KK....KK....",
        "...KCCK..KCCK...",
        "...KCCKKKKCCK...",
        "..KCCCCCCCCCCK..",
        ".KCCCCCCCCCCCCK.",
        ".KCCPCCCCCCPCCK.",
        "KCCCCCCCCCCCCCCK",
        "KCCCECCCCCECCCKK",
        "KCCCCCCCCCCCCCCK",
        "KCCCCCCMMCCCCCCK",
        ".KCCCCCCCCCCCCK.",
        "..KKCCCCCCCCKK..",
        "...KCCCCCCCCK...",
        "...KCCK..KCCK...",
        "...KKK....KKK...",
        "................"
    )
    private val fox = arrayOf(
        "....KK....KK....",
        "...KOKK..KKOK...",
        "..KOOOKKKKOOOK..",
        ".KOOOOOOOOOOOOK.",
        "KOOOOOOOOOOOOOOK",
        "KOOPOOOOOOOPOOOK",
        "KOOOOOOOOOOOOOOK",
        "KOOOEOKKKOEKOOOK",
        "KOOOOOWWWOOOOOOK",
        ".KOOOOOWWOOOOK..",
        "..KOOOOOOOOOK...",
        "...KKOOOOOKK....",
        "....KOOOOOK.....",
        "...KKO..OOKK....",
        "...KK....KK.....",
        "................"
    )
    private val bunny = arrayOf(
        "...KK......KK...",
        "..KCCK....KCCK..",
        "..KCCK....KCCK..",
        "..KCCK....KCCK..",
        "...KK......KK...",
        "....KCCCCCCK....",
        "...KCCCCCCCCK...",
        "..KCCPCCCCPCCK..",
        "..KCCCCCCCCCCK..",
        "..KCCCECCCECCK..",
        "..KCCCCMMCCCCK..",
        "...KCCCCCCCCK...",
        "....KKCCCCKK.....",
        ".....KCCCCK......",
        ".....KK..KK......",
        "................"
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        frame++
        val rows = when (petType) { "fox" -> fox; "bunny" -> bunny; else -> cat }
        val cell = (width.coerceAtMost(height) / 18f).coerceAtLeast(1f)
        val spriteWidth = cell * 16f
        val spriteHeight = cell * 16f
        val bob = sin(frame / when (speed) { 0 -> 18f; 2 -> 5f; else -> 9f }) * cell * 0.55f
        val left = (width - spriteWidth) / 2f
        val top = (height - spriteHeight) / 2f + bob
        canvas.save()
        canvas.translate(left, top)
        // Cola pixelada que se mueve detrás del gatito.
        val wag = (frame / when (speed) { 0 -> 8; 2 -> 2; else -> 4 }) % 3
        val tailX = if (wag == 1) 15f else 14f
        drawPixel(canvas, tailX, 10f, cell, if (petType == "fox") 0xFFE88B42.toInt() else 0xFFFFC5D7.toInt())
        drawPixel(canvas, tailX + 1f, 9f + (wag % 2), cell, if (petType == "fox") 0xFFE88B42.toInt() else 0xFFFFC5D7.toInt())
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, pixel ->
                val color = when (pixel) {
                    'K' -> 0xFF392B46.toInt()
                    'C' -> 0xFFFFE8C9.toInt()
                    'O' -> 0xFFE88B42.toInt()
                    'P' -> 0xFFFF91B8.toInt()
                    'E' -> if (frame % 42 in 0..2) 0xFFFFE8C9.toInt() else 0xFF30263B.toInt()
                    'M' -> 0xFF9B536B.toInt()
                    'W' -> 0xFFFFFFFF.toInt()
                    else -> android.graphics.Color.TRANSPARENT
                }
                if (pixel != '.') drawPixel(canvas, x.toFloat(), y.toFloat(), cell, color)
            }
        }
        canvas.restore()
        postInvalidateDelayed(when (speed) { 0 -> 180L; 2 -> 45L; else -> 90L })
    }

    private fun drawPixel(canvas: Canvas, x: Float, y: Float, cell: Float, color: Int) {
        paint.color = color
        canvas.drawRect(RectF(x * cell, y * cell, (x + 1f) * cell, (y + 1f) * cell), paint)
    }
}
