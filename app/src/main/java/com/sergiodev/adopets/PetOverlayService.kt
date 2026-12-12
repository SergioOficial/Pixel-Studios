package com.sergiodev.adopets

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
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
import kotlin.random.Random

class PetOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var root: FrameLayout? = null
    private var petView: PixelPetView? = null
    private var bubble: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var bubbleVisible = false
    private var requestIndex = 0
    private var visitReceiverRegistered = false
    private val visitReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val state = intent.getStringExtra(PetVisitManager.EXTRA_STATE) ?: return
            val message = when (state) {
                "PLAY" -> "¡Estamos jugando juntos! 🎾💜"
                "SLEEP" -> "Shhh… las dos mascotas descansan 😴"
                "GREET" -> "¡Hola, nuevo amiguito! 💕"
                else -> "¡Ya estoy de vuelta en casa! 🏡"
            }
            bubble?.text = message
            bubble?.visibility = View.VISIBLE
            bubbleVisible = true
            handler.removeCallbacks(hideBubble)
            handler.postDelayed(hideBubble, 5_000L)
        }
    }

    private val requests = listOf(
        "Tengo hambre… ¿me das algo? 🍖" to "¡Ñam, ñam! ¡Gracias! 💖",
        "¿Jugamos un ratito? 🎾" to "¡Eso estuvo divertido! ✨",
        "Necesito una caricia 🥺" to "¡Qué bonito! Ronroneo feliz 💗",
        "Tengo un poquito de sueño… 😴" to "Zzz… qué descanso 💤",
        "¡Mírame! ¡Aprendí un truco! ⭐" to "¡Lo hice! ¿Viste? 😸",
        "¿Me haces compañía? 💕" to "Me encanta estar contigo 🥰",
        "Quiero salir a pasear 🚶" to "¡Qué paseo tan genial! 🌈"
    )

    private val thinkLoop = object : Runnable {
        override fun run() {
            if (!bubbleVisible && root != null) showThought()
            handler.postDelayed(this, 24_000L + Random.nextLong(0, 18_000L))
        }
    }

    override fun onCreate() {
        super.onCreate()
        val channelId = "adopets_overlay"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "ADO Pets", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification: Notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
                .setContentTitle("ADO Pets está activo")
                .setContentText("Tu mascota piensa y quiere pasar tiempo contigo.")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("ADO Pets está activo")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .build()
        }
        startForeground(42, notification)
        val filter = IntentFilter(PetVisitManager.ACTION_STATE)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(visitReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(visitReceiver, filter)
        visitReceiverRegistered = true
        showPet()
        handler.postDelayed(thinkLoop, 7_000L)
    }

    private fun showPet() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        val pet = prefs.getString("pet", "cat") ?: "cat"
        val size = prefs.getInt("size", 1).coerceIn(0, 2)
        val speed = prefs.getInt("speed", 1).coerceIn(0, 2)
        val dimensions = listOf(76, 104, 140)[size]
        val density = resources.displayMetrics.density

        val container = FrameLayout(this)
        val sprite = PixelPetView(this).apply {
            petType = pet
            this.speed = speed
        }
        val thought = TextView(this).apply {
            text = "¡Hola! 💭"
            textSize = 12f
            setTextColor(Color.rgb(54, 39, 67))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding((10 * density).toInt(), (7 * density).toInt(), (10 * density).toInt(), (7 * density).toInt())
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 18 * density
                setStroke((1.5f * density).toInt(), Color.rgb(205, 177, 239))
            }
            visibility = View.GONE
            elevation = 8 * density
            setOnClickListener { answerRequest() }
        }
        container.addView(sprite, FrameLayout.LayoutParams(-1, -1, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        val bubbleParams = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = (dimensions * density * 0.62f).toInt()
            topMargin = 0
        }
        container.addView(thought, bubbleParams)
        container.setOnTouchListener(DragTouchListener())
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                   else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            (dimensions * density).toInt(),
            (dimensions * density + 64 * density).toInt(),
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 60; y = 160 }
        windowManager?.addView(container, params)
        root = container
        petView = sprite
        bubble = thought
    }

    private fun showThought() {
        val item = requests[requestIndex++ % requests.size]
        bubble?.text = "💭 " + item.first
        bubble?.visibility = View.VISIBLE
        bubbleVisible = true
        handler.postDelayed({
            if (bubbleVisible) {
                bubble?.visibility = View.GONE
                bubbleVisible = false
            }
        }, 9_000L)
    }

    private fun answerRequest() {
        val index = (requestIndex - 1).coerceAtLeast(0) % requests.size
        bubble?.text = requests[index].second
        handler.removeCallbacks(hideBubble)
        handler.postDelayed(hideBubble, 4_000L)
    }

    private val hideBubble = Runnable {
        bubble?.visibility = View.GONE
        bubbleVisible = false
    }

    private inner class DragTouchListener : View.OnTouchListener {
        private var startX = 0
        private var startY = 0
        private var touchX = 0f
        private var touchY = 0f
        private var moved = false
        override fun onTouch(v: View, event: MotionEvent): Boolean {
            val params = v.layoutParams as? WindowManager.LayoutParams ?: return false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y
                    touchX = event.rawX; touchY = event.rawY
                    moved = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (kotlin.math.abs(dx) > 5 || kotlin.math.abs(dy) > 5) moved = true
                    params.x = startX + dx.toInt()
                    params.y = startY + dy.toInt()
                    windowManager?.updateViewLayout(v, params)
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) showThought()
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
