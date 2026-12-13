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
 * Reproduce las poses originales. Las animaciones de acción son finitas;
 * las de desplazamiento usan únicamente láminas de movimiento.
 */
class PixelPetView(context: Context) : View(context) {
    var petType: String = "cat"
        set(value) { if (field != value) { field = value; stateFrame = 0; invalidate() } }
    var speed: Int = 1
        set(value) { field = value.coerceIn(0, 2); invalidate() }
    var mood: String = "idle"
        set(value) { if (field != value) { field = value; stateFrame = 0; invalidate() } }
    var dragonSkin: String = context.getSharedPreferences("adopets_settings", Context.MODE_PRIVATE).getString("dragon_skin", "classic") ?: "classic"
        set(value) { if (field != value) { field = value; stateFrame = 0; invalidate() } }
    var facing: Float = 1f
        set(value) { field = if (value < 0f) -1f else 1f; invalidate() }
    var depth: Float = 1f
        set(value) { field = value.coerceIn(.78f, 1.12f); invalidate() }
    var motionVertical: Boolean = false
        set(value) { if (field != value) { field = value; stateFrame = 0; invalidate() } }
    // La lámina trasera solo mira hacia arriba; al bajar se gira 180° para orientar la cabeza al destino.
    var motionDownward: Boolean = false
        set(value) { if (field != value) { field = value; invalidate() } }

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

    private fun looping(canvas: Canvas, name: String, count: Int, divisor: Int, unit: Float) {
        val bitmap = image(name)
        val index = (stateFrame / divisor) % count
        drawFrame(canvas, bitmap, frameRect(bitmap, index, count), unit)
    }

    private fun once(canvas: Canvas, name: String, count: Int, divisor: Int, unit: Float) {
        val bitmap = image(name)
        val index = (stateFrame / divisor).coerceAtMost(count - 1)
        drawFrame(canvas, bitmap, frameRect(bitmap, index, count), unit)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        frame++
        stateFrame++
        val unit = (width.coerceAtMost(height) / 20f).coerceAtLeast(1f)
        val fixedRedDragonPose = petType == "dragon" && dragonSkin == "neon_red" &&
            mood in setOf("idle", "rest", "sleep")
        val bob = if (fixedRedDragonPose) 0f else when (mood) {
            "sleep" -> sin(frame / 19f) * .035f * unit
            "jump" -> abs(sin(stateFrame / 8f)) * .30f * unit
            "play" -> abs(sin(frame / 4f)) * .16f * unit
            "fly" -> sin(frame / 4f) * .34f * unit
            "walk" -> abs(sin(frame / 4f)) * .10f * unit
            "run" -> abs(sin(frame / 2.8f)) * .20f * unit
            else -> sin(frame / 23f) * .025f * unit
        }
        canvas.save()
        // Las láminas laterales del dragón ya tienen la cabeza orientada correctamente.
        // Si una especie solo tiene sprites laterales orientados a un lado,
        // facing refleja el mismo PNG para que también sirva al moverse al contrario.
        // El dragón clásico ya tiene láminas independientes izquierda/derecha.
        val horizontalScale = if (petType == "dragon" && dragonSkin == "classic") depth else facing * depth
        canvas.scale(horizontalScale, depth, width / 2f, height / 2f)
        canvas.translate((width - 18f * unit) / 2f, (height - 18f * unit) / 2f + bob)
        when (petType) {
            "dog" -> drawDog(canvas, unit)
            "dragon" -> drawDragon(canvas, unit)
            "hamster" -> drawHamster(canvas, unit)
            else -> drawCat(canvas, unit)
        }
        canvas.restore()
        postInvalidateDelayed(when (speed) { 0 -> 72L; 2 -> 28L; else -> 42L })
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
            "walk", "run" -> still(canvas, "cat/gato-parado-mirando-alfrente-1.png", unit)
            "play" -> {
                if (stateFrame < 16) once(canvas, "cat/gato-saltando-y-callendo.png", 2, 8, unit)
                else still(canvas, "cat/gato-parado-mirando-alfrente-1.png", unit)
            }
            else -> {
                val blink = frame % 190 in 0..5
                still(canvas, if (blink) "cat/gato-parado-mirando-alfrente-2.png"
                    else "cat/gato-parado-mirando-alfrente-1.png", unit)
            }
        }
    }

    private fun drawDog(canvas: Canvas, unit: Float) {
        // La pose quieta siempre es esta imagen individual (238x238), nunca la
        // lámina frontal de varias poses que puede mostrar dos perros a la vez.
        val traditionalSit = "dog/perro1-quieto-sentado-tradicional.png"
        when (mood) {
            "walk" -> {
                // Vista trasera para avanzar hacia arriba/abajo; lateral para desplazamiento horizontal.
                if (motionVertical) {
                    if (motionDownward) {
                        canvas.save()
                        canvas.rotate(180f, 9f * unit, 9f * unit)
                        looping(canvas, "dog/perro1-vista-trasera-caminando.png", 4, 8, unit)
                        canvas.restore()
                    } else {
                        looping(canvas, "dog/perro1-vista-trasera-caminando.png", 4, 8, unit)
                    }
                } else {
                    looping(canvas, "dog/perro1-corriendo-lateral.png", 4, 8, unit)
                }
            }
            "run" -> looping(canvas, "dog/perro1-corriendo-lateral.png", 4, 5, unit)
            "play" -> {
                if (stateFrame < 24) once(canvas, "dog/perro1-corriendo-lateral.png", 4, 6, unit)
                else still(canvas, traditionalSit, unit)
            }
            "jump" -> once(canvas, "dog/perro1-corriendo-lateral.png", 4, 6, unit)
            "sleep", "rest", "groom", "wake" -> still(canvas, traditionalSit, unit)
            // Una sola pose estable: no alternar entre el sentado frontal y el sentado tradicional.
            else -> still(canvas, traditionalSit, unit)
        }
    }

    private fun drawHamster(canvas: Canvas, unit: Float) {
        val runFrames = listOf("hamster/hamster-run-1.png", "hamster/hamster-run-2.png", "hamster/hamster-run-3.png")
        when (mood) {
            "eat_sunflower" -> still(canvas, "hamster/hamster-eat-sunflower.png", unit)
            "eat_cookie" -> still(canvas, "hamster/hamster-eat-cookie.png", unit)
            "sleep" -> still(canvas, "hamster/hamster-sleep.png", unit)
            "jump" -> still(canvas, "hamster/hamster-jump.png", unit)
            "fall" -> still(canvas, "hamster/hamster-fall.png", unit)
            "trip" -> still(canvas, "hamster/hamster-trip.png", unit)
            "walk" -> still(canvas, if (motionVertical) "hamster/hamster-back.png" else "hamster/hamster-side.png", unit)
            "run", "fly" -> still(canvas, runFrames[(stateFrame / 4) % runFrames.size], unit)
            "gift" -> still(canvas, "hamster/hamster-gives-sunflower.png", unit)
            "box" -> still(canvas, "hamster/hamster-box.png", unit)
            "groom" -> still(canvas, "hamster/hamster-coffee.png", unit)
            "sad" -> still(canvas, "hamster/hamster-sad.png", unit)
            "angry" -> still(canvas, "hamster/hamster-angry.png", unit)
            "happy" -> still(canvas, if (stateFrame / 10 % 2 == 0) "hamster/hamster-happy-1.png" else "hamster/hamster-happy-2.png", unit)
            "play" -> still(canvas, "hamster/hamster-happy-stars.png", unit)
            else -> {
                val pose = when {
                    frame % 220 < 6 -> "hamster/hamster-happy-2.png"
                    frame % 220 in 100..105 -> "hamster/hamster-happy-1.png"
                    else -> "hamster/hamster-idle.png"
                }
                still(canvas, pose, unit)
            }
        }
    }

    private fun drawDragon(canvas: Canvas, unit: Float) {
        if (dragonSkin == "neon_blue" || dragonSkin == "neon_red") {
            drawNeonDragon(canvas, unit, dragonSkin == "neon_blue")
            return
        }
        when (mood) {
            "walk", "run", "fly" -> {
                val directionalSheet = if (facing < 0f) {
                    "dragon/dragon-vuela-hacia-izquierda.png"
                } else {
                    "dragon/dragon-vuela-hacia-derecha.png"
                }
                looping(canvas, directionalSheet, 4, when (mood) {
                    "fly" -> 5
                    "run" -> 5
                    else -> 8
                }, unit)
            }
            "jump" -> once(canvas, "dragon/dragon-frontal-salto-animaciones.png", 2, 9, unit)
            "play" -> {
                if (stateFrame < 28) once(canvas, "dragon/dragon-vuela-hacia-derecha.png", 4, 7, unit)
                else still(canvas, "dragon/dragon-frontal-animaciones.png", unit)
            }
            "sleep", "rest" -> still(canvas, "dragon/dragon-frontal-animaciones.png", unit)
            "groom" -> still(canvas, "dragon/dragon-espalda-animaciones.png", unit, 0, 3)
            else -> still(canvas, "dragon/dragon-frontal-animaciones.png", unit)
        }
    }

    private fun drawNeonDragon(canvas: Canvas, unit: Float, blue: Boolean) {
        val base = "dragon/neon/"
        fun pose(file: String) = still(canvas, base + file, unit)
        if (blue) {
            when (mood) {
                "fly", "walk", "run" -> looping(canvas, base + "blue/dragon neón azul animación paseo tranquilo planeando en 4.png", 4, if (mood == "fly") 5 else 8, unit)
                "jump", "climb" -> once(canvas, base + "blue/dragón Neon azul animación de subida en 3.png", 3, 7, unit)
                "dive" -> {
                    if (stateFrame < 12) pose("blue/dragón neón azul prepararnos caída en picada 1.png")
                    else pose("blue/dragón neón azul caída en picada .png")
                }
                "fall" -> pose("blue/dragón neón azul caída en picada .png")
                "land" -> pose("blue/dragon neón azul levantado de la picada.png")
                "play", "happy" -> pose("blue/dragón neón azul vuelo feliz.png")
                "sleep", "rest", "groom" -> pose("blue/dragon neón azul animación simple 1.png")
                "sad" -> pose("blue/dragon neón azul animación simple 2.png")
                else -> pose(if (stateFrame / 30 % 2 == 0) "blue/dragon neón azul animación simple 1.png" else "blue/dragon neón azul animación simple 2.png")
            }
        } else {
            // Los PNG nuevos son poses individuales: alternamos solo las de movimiento.
            when (mood) {
                "fly", "walk", "run" -> {
                    val file = when ((stateFrame / if (mood == "fly") 6 else 9) % 3) {
                        0 -> "red/dragon-red-fly-1.png"
                        1 -> "red/dragon-red-fly-2.png"
                        else -> "red/dragon-red-fly-3.png"
                    }
                    pose(file)
                }
                "jump" -> pose("red/dragon-red-rise-1.png")
                "climb" -> pose(if (stateFrame / 7 % 2 == 0) "red/dragon-red-rise-1.png" else "red/dragon-red-rise-2.png")
                "fall", "dive" -> pose("red/dragon-red-glide-low.png")
                "sneeze", "play", "happy" -> pose("red/dragon-red-happy.png")
                // Pose neutra fija: no usa balanceo ni desplazamiento.
                "sleep", "rest", "idle" -> pose("red/dragon-red-happy-2.png")
                "groom" -> pose("red/dragon-red-glide-low.png")
                else -> pose("red/dragon-red-happy-2.png")
            }
        }
    }
}
