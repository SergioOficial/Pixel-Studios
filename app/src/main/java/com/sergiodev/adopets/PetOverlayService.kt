package com.sergiodev.adopets

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.random.Random

class PetOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var root: FrameLayout? = null
    private var petView: PixelPetView? = null
    private var bubble: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var bubbleVisible = false
    private var requestIndex = 0
    private var currentRequest = 0
    private var visitReceiverRegistered = false
    private var movingDirection = 1
    private var petMood = "idle"
    private var overlayWidth = 0
    private var overlayHeight = 0

    private data class PetRequest(val text: String, val completed: String, val mood: String)
    private val requests = listOf(
        PetRequest("Tengo hambre… ¿me das comida? 🍓", "¡Qué rico! Pancita feliz 💗", "idle"),
        PetRequest("¿Jugamos un ratito? 🎾", "¡Yupi! ¡Ganaste tú esta vez! ✨", "play"),
        PetRequest("Necesito una caricia 🥺", "Prrrr… ¡me encanta! 💞", "idle"),
        PetRequest("Tengo sueñito… ¿dormimos? 😴", "Zzz… dulces sueños 💤", "sleep"),
        PetRequest("¡Quiero enseñarte un truco! ⭐", "¡Ta-dá! ¡Lo conseguí! 🌟", "play"),
        PetRequest("¿Te quedas conmigo un ratito? 💕", "Me haces muy feliz 🥰", "idle"),
        PetRequest("¡Vamos a pasear por la pantalla! 🐾", "¡Qué paseo tan divertido! 🌈", "walk")
    )

    private val thinkLoop = object : Runnable {
        override fun run() {
            if (!bubbleVisible && root != null && petMood != "sleep") showThought()
            handler.postDelayed(this, 90_000L + Random.nextLong(0, 60_000L))
        }
    }

    private val wanderLoop = object : Runnable {
        override fun run() {
            wander()
            handler.postDelayed(this, 3_200L)
        }
    }

    private val hideBubble = Runnable {
        bubble?.visibility = View.GONE
        bubbleVisible = false
    }

    private val visitReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val state = intent.getStringExtra(PetVisitManager.EXTRA_STATE) ?: return
            when (state) {
                "PLAY" -> { petMood = "play"; bubble?.text = "¡Estamos jugando juntos! 🎾💜" }
                "SLEEP" -> { petMood = "sleep"; bubble?.text = "Shhh… ¡hora de dormir! 😴" }
                "GREET" -> { petMood = "idle"; bubble?.text = "¡Hola, nuevo amiguito! 💕" }
                else -> { petMood = "idle"; bubble?.text = "¡Ya estoy de vuelta en casa! 🏡" }
            }
            petView?.mood = petMood
            showBubbleFor(5_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val channelId = "adopets_overlay"
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channelId, "ADO Pets", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId).setContentTitle("ADO Pets está activo")
                .setContentText("Tu mascota pasea, juega y te pide mimos.")
                .setSmallIcon(android.R.drawable.ic_menu_compass).build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this).setContentTitle("ADO Pets está activo")
                .setSmallIcon(android.R.drawable.ic_menu_compass).build()
        }
        startForeground(42, notification)
        val filter = IntentFilter(PetVisitManager.ACTION_STATE)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(visitReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(visitReceiver, filter)
        visitReceiverRegistered = true
        showPet()
        handler.postDelayed(thinkLoop, 45_000L)
        handler.postDelayed(wanderLoop, 2_500L)
    }

    private fun showPet() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        val pet = prefs.getString("pet", "cat") ?: "cat"
        val size = prefs.getInt("size", 1).coerceIn(0, 2)
        val speed = prefs.getInt("speed", 1).coerceIn(0, 2)
        val density = resources.displayMetrics.density
        val dimension = (listOf(88, 116, 148)[size] * density).toInt()
        val bubbleHeight = (58 * density).toInt()
        overlayWidth = dimension
        overlayHeight = dimension + bubbleHeight

        val container = FrameLayout(this)
        val sprite = PixelPetView(this).apply {
            petType = pet
            this.speed = speed
            mood = petMood
            setOnTouchListener(PetTouchListener())
        }
        val thought = TextView(this).apply {
            text = "¡Hola! Toca aquí para atenderme 💭"
            textSize = 12f
            setTextColor(Color.rgb(54, 39, 67))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding((11 * density).toInt(), (7 * density).toInt(), (11 * density).toInt(), (7 * density).toInt())
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 18 * density
                setStroke((1.5f * density).toInt(), Color.rgb(205, 177, 239))
            }
            visibility = View.GONE
            elevation = 12 * density
            setOnClickListener { fulfilRequest() }
        }
        container.addView(sprite, FrameLayout.LayoutParams(dimension, dimension, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        val bubbleParams = FrameLayout.LayoutParams(-1, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            setMargins((2 * density).toInt(), 0, (2 * density).toInt(), 0)
        }
        container.addView(thought, bubbleParams)

        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                   else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            dimension, overlayHeight, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (resources.displayMetrics.widthPixels * .62f).toInt()
            y = (resources.displayMetrics.heightPixels * .55f).toInt()
        }
        windowManager?.addView(container, params)
        root = container
        petView = sprite
        bubble = thought
    }

    private fun showThought() {
        currentRequest = requestIndex++ % requests.size
        bubble?.text = "💭 " + requests[currentRequest].text + "\nTócame para cumplirlo"
        showBubbleFor(11_000L)
    }

    private fun fulfilRequest() {
        val request = requests[currentRequest]
        petMood = request.mood
        petView?.mood = petMood
        bubble?.text = request.completed
        bubbleVisible = true
        handler.removeCallbacks(hideBubble)
        when (request.mood) {
            "walk" -> { movingDirection = if (Random.nextBoolean()) 1 else -1; handler.post(walkBurst) }
            "sleep" -> handler.postDelayed({ if (petMood == "sleep") { petMood = "idle"; petView?.mood = "idle" } }, 12_000L)
            "play" -> handler.postDelayed({ if (petMood == "play") { petMood = "idle"; petView?.mood = "idle" } }, 7_000L)
            else -> handler.postDelayed({ petMood = "idle"; petView?.mood = "idle" }, 4_000L)
        }
        handler.postDelayed(hideBubble, 4_500L)
    }

    private val walkBurst = object : Runnable {
        private var steps = 0
        override fun run() {
            val view = root ?: return
            val params = view.layoutParams as? WindowManager.LayoutParams ?: return
            params.x += movingDirection * (18 * resources.displayMetrics.density).toInt()
            val maxX = (resources.displayMetrics.widthPixels - overlayWidth).coerceAtLeast(0)
            if (params.x < 0 || params.x > maxX) {
                movingDirection *= -1
                params.x = params.x.coerceIn(0, maxX)
            }
            windowManager?.updateViewLayout(view, params)
            steps++
            if (steps < 14) handler.postDelayed(this, 120L) else steps = 0
        }
    }

    private fun showBubbleFor(duration: Long) {
        bubble?.visibility = View.VISIBLE
        bubbleVisible = true
        handler.removeCallbacks(hideBubble)
        handler.postDelayed(hideBubble, duration)
    }

    private fun wander() {
        val view = root ?: return
        val params = view.layoutParams as? WindowManager.LayoutParams ?: return
        if (petMood == "sleep" || bubbleVisible) return
        val maxX = (resources.displayMetrics.widthPixels - overlayWidth).coerceAtLeast(0)
        val maxY = (resources.displayMetrics.heightPixels - overlayHeight).coerceAtLeast(0)
        val step = (12 * resources.displayMetrics.density).toInt()
        if (Random.nextInt(4) == 0) movingDirection *= -1
        params.x = (params.x + movingDirection * step).coerceIn(0, maxX)
        if (params.x == 0 || params.x == maxX) movingDirection *= -1
        if (Random.nextInt(5) == 0) params.y = (params.y + Random.nextInt(-step, step + 1)).coerceIn(0, maxY)
        petMood = "walk"
        petView?.mood = "walk"
        windowManager?.updateViewLayout(view, params)
        handler.postDelayed({ if (petMood == "walk") { petMood = "idle"; petView?.mood = "idle" } }, 1_000L)
    }

    private inner class PetTouchListener : View.OnTouchListener {
        private var downX = 0
        private var downY = 0
        private var touchX = 0f
        private var touchY = 0f
        private var dragged = false
        override fun onTouch(view: View, event: MotionEvent): Boolean {
            val overlay = root ?: return false
            val params = overlay.layoutParams as? WindowManager.LayoutParams ?: return false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = params.x; downY = params.y
                    touchX = event.rawX; touchY = event.rawY
                    dragged = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (abs(dx) > 7 || abs(dy) > 7) dragged = true
                    params.x = downX + dx.toInt()
                    params.y = downY + dy.toInt()
                    windowManager?.updateViewLayout(overlay, params)
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragged) {
                        petMood = "play"
                        petView?.mood = "play"
                        bubble?.text = "¡Jeje! ¿Qué hacemos ahora? 💜"
                        showBubbleFor(4_000L)
                        handler.postDelayed({ if (petMood == "play") { petMood = "idle"; petView?.mood = "idle" } }, 3_000L)
                    }
                    return true
                }
            }
            return true
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (visitReceiverRegistered) runCatching { unregisterReceiver(visitReceiver) }
        root?.let { runCatching { windowManager?.removeView(it) } }
        root = null
        petView = null
        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
