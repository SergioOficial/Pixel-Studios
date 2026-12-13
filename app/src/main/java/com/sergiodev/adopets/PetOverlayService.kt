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
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.SoundPool
import android.media.AudioAttributes
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

class PetOverlayService : Service() {
    companion object {
        const val ACTION_SETTINGS = "com.sergiodev.adopets.OVERLAY_SETTINGS"
        const val ACTION_CONTROL = "com.sergiodev.adopets.OVERLAY_CONTROL"
        const val ACTION_APP_VISIBILITY = "com.sergiodev.adopets.APP_VISIBILITY"
    }
    private var windowManager: WindowManager? = null
    private var root: FrameLayout? = null
    private var petView: PixelPetView? = null
    private var bubble: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var bubbleVisible = false
    private var requestIndex = 0
    private var currentRequest = 0
    private var visitReceiverRegistered = false
    private var petMood = "idle"
    private var overlayWidth = 0
    private var overlayHeight = 0
    private var targetX = 0f
    private var targetY = 0f
    private var moving = false
    private var energy = 78
    private var nextDecisionAt = 0L
    private var sleepUntil = 0L
    private var lastTouchAt = 0L
    private var verticalVelocity = 0f
    private var grounded = false
    private var sound: ToneGenerator? = null
    private var soundPool: SoundPool? = null
    private var catMeowSoundId = 0
    private var catMeowLoaded = false
    private var lastLandingSoundAt = 0L
    private var houseLabel: TextView? = null
    private var scheduledSleep = false
    private var appVisible = false
    private var petName = "Michi"
    private var lastCareTick = 0L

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
            if (!bubbleVisible && root != null && petMood != "sleep" && !appVisible) showThought()
            handler.postDelayed(this, 90_000L + Random.nextLong(0, 60_000L))
        }
    }

    private val brainLoop = object : Runnable {
        override fun run() {
            val now = android.os.SystemClock.uptimeMillis()
            val prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
            if (now - lastCareTick >= 60_000L) {
                val hunger = (prefs.getInt("hunger", 62) - 1).coerceAtLeast(0)
                val funLevel = (prefs.getInt("fun", 55) - 1).coerceAtLeast(0)
                val clean = (prefs.getInt("clean", 85) - 1).coerceAtLeast(0)
                prefs.edit().putInt("hunger", hunger).putInt("fun", funLevel).putInt("clean", clean).putInt("energy", energy).apply()
                lastCareTick = now
            }
            val manualSleep = prefs.getBoolean("manual_sleep", false)
            val scheduledNow = prefs.getBoolean("sleep_schedule_enabled", true) && isWithinSleepWindow()
            if (manualSleep || scheduledNow) {
                if (petMood != "sleep") startSleeping(Long.MAX_VALUE, scheduled = true)
            } else if (petMood == "sleep" && scheduledSleep) {
                wakePet()
            } else if (petMood == "sleep" && now >= sleepUntil) {
                wakePet()
            } else if (petMood != "sleep" && !bubbleVisible && !appVisible && now >= nextDecisionAt) {
                makeAutonomousDecision(now)
            }
            if (moving && petMood != "sleep" && !bubbleVisible && !appVisible) moveTowardTarget()
            applyGravity()
            handler.postDelayed(this, 32L)
        }
    }

    private val hideBubble = Runnable {
        bubble?.visibility = View.GONE
        bubbleVisible = false
    }

    private val visitReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == ACTION_APP_VISIBILITY) {
                appVisible = intent.getBooleanExtra("visible", false)
                root?.visibility = if (appVisible) View.GONE else View.VISIBLE
                if (!appVisible && petMood != "sleep") chooseDestination()
                return
            }
            if (intent.action == ACTION_SETTINGS) {
                applySettings()
                return
            }
            if (intent.action == ACTION_CONTROL) {
                when (intent.getStringExtra("command")) {
                    "SLEEP" -> startSleeping(Long.MAX_VALUE, scheduled = true)
                    "WAKE" -> { getSharedPreferences("adopets_settings", MODE_PRIVATE).edit().putBoolean("manual_sleep", false).apply(); wakePet() }
                    "PLAY" -> { petMood = "play"; energy = (energy - 8).coerceAtLeast(0); petView?.mood = petMood; if (grounded && gravityEnabled()) jump() }
                    "PET" -> { petMood = "happy"; petView?.mood = petMood; playPetSound() }
                }
                return
            }
            val state = intent.getStringExtra(PetVisitManager.EXTRA_STATE) ?: return
            when (state) {
                "PLAY" -> { petMood = "play"; energy = (energy - 8).coerceAtLeast(0); bubble?.text = "¡Estamos jugando juntos! 🎾💜" }
                "SLEEP" -> { startSleeping(25_000L); bubble?.text = "Shhh… ¡hora de dormir! 😴" }
                "GREET" -> { petMood = "happy"; bubble?.text = "¡Hola, nuevo amiguito! 💕" }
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
                .setContentText("Tu mascota explora, juega y descansa por sí misma.")
                .setSmallIcon(android.R.drawable.ic_menu_compass).build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this).setContentTitle("ADO Pets está activo")
                .setSmallIcon(android.R.drawable.ic_menu_compass).build()
        }
        startForeground(42, notification)
        val filter = IntentFilter().apply {
            addAction(PetVisitManager.ACTION_STATE)
            addAction(ACTION_SETTINGS)
            addAction(ACTION_CONTROL)
            addAction(ACTION_APP_VISIBILITY)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(visitReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(visitReceiver, filter)
        visitReceiverRegistered = true
        sound = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 38) }.getOrNull()
        soundPool = runCatching {
            SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            ).build().apply {
                setOnLoadCompleteListener { _, sampleId, status ->
                    if (sampleId == catMeowSoundId && status == 0) catMeowLoaded = true
                }
                catMeowSoundId = load(assets.openFd("audio/cat.wav"), 1)
            }
        }.getOrNull()
        showPet()
        handler.postDelayed(thinkLoop, 90_000L)
        handler.postDelayed(brainLoop, 500L)
        nextDecisionAt = android.os.SystemClock.uptimeMillis() + 2_000L
    }

    private fun showPet() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        val pet = prefs.getString("pet", "cat") ?: "cat"
        val size = prefs.getInt("size", 1).coerceIn(0, 2)
        val speed = prefs.getInt("speed", 1).coerceIn(0, 2)
        energy = prefs.getInt("energy", 78).coerceIn(0, 100)
        petName = prefs.getString("pet_name", "Michi") ?: "Michi"
        val density = resources.displayMetrics.density
        val dimension = (listOf(88, 116, 148)[size] * density).toInt()
        val bubbleHeight = (58 * density).toInt()
        overlayWidth = dimension
        overlayHeight = dimension + bubbleHeight + (34 * density).toInt()

        val container = FrameLayout(this)
        val sprite = PixelPetView(this).apply {
            petType = pet
            skin = prefs.getString("pet_skin", "natural") ?: "natural"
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
        val house = TextView(this).apply {
            text = "🏠  $petName está durmiendo"
            textSize = 11f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding((8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt())
            background = GradientDrawable().apply {
                setColor(0xEE51406B.toInt())
                cornerRadius = 14 * density
            }
            visibility = View.GONE
        }
        container.addView(house, FrameLayout.LayoutParams(-1, (30 * density).toInt(), Gravity.TOP or Gravity.CENTER_HORIZONTAL))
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
        houseLabel = house
    }

    private fun showThought() {
        currentRequest = requestIndex++ % requests.size
        bubble?.text = "💭 $petName: " + requests[currentRequest].text + "\nTócame para cumplirlo"
        showBubbleFor(10_000L)
    }

    private fun fulfilRequest() {
        val request = requests[currentRequest]
        when (request.mood) {
            "sleep" -> startSleeping(25_000L)
            "walk" -> { petMood = "walk"; chooseDestination() }
            "play" -> { petMood = "play"; energy = (energy - 10).coerceAtLeast(0) }
            else -> { petMood = "happy"; energy = (energy + 5).coerceAtMost(100) }
        }
        petView?.mood = petMood
        bubble?.text = request.completed
        showBubbleFor(4_500L)
        nextDecisionAt = android.os.SystemClock.uptimeMillis() + 5_000L
    }

    private fun makeAutonomousDecision(now: Long) {
        energy = (energy - Random.nextInt(1, 4)).coerceAtLeast(0)
        when {
            energy <= 18 -> startSleeping(Random.nextLong(28_000L, 46_000L))
            Random.nextInt(100) < 22 -> {
                petMood = "groom"
                moving = false
                petView?.mood = "groom"
                nextDecisionAt = now + Random.nextLong(3_000L, 6_000L)
            }
            Random.nextInt(100) < 16 -> {
                petMood = "climb"
                petView?.mood = "climb"
                val maxX = (resources.displayMetrics.widthPixels - overlayWidth).coerceAtLeast(0)
                targetX = if (Random.nextBoolean()) 0f else maxX.toFloat()
                targetY = Random.nextInt((24 * resources.displayMetrics.density).toInt(), (safeBottom() - overlayHeight).coerceAtLeast(1)).toFloat()
                moving = true
                nextDecisionAt = now + Random.nextLong(4_000L, 7_000L)
            }
            Random.nextInt(100) < 28 -> {
                petMood = "play"
                moving = false
                petView?.mood = "play"
                energy = (energy - 8).coerceAtLeast(0)
                if (grounded && Random.nextBoolean()) jump(520f)
                nextDecisionAt = now + Random.nextLong(3_000L, 6_000L)
            }
            else -> {
                petMood = "walk"
                petView?.mood = "walk"
                chooseDestination()
                nextDecisionAt = now + Random.nextLong(7_000L, 13_000L)
            }
        }
    }

    private fun startSleeping(duration: Long, scheduled: Boolean = false) {
        petMood = "sleep"
        scheduledSleep = scheduled
        moving = false
        verticalVelocity = 0f
        handler.removeCallbacks(hideBubble)
        bubble?.visibility = View.GONE
        bubbleVisible = false
        if (!scheduled) playPetSleepSound()
        sleepUntil = if (duration == Long.MAX_VALUE) Long.MAX_VALUE else android.os.SystemClock.uptimeMillis() + duration
        petView?.mood = "sleep"
        houseLabel?.visibility = View.VISIBLE
        nextDecisionAt = sleepUntil
    }

    private fun wakePet() {
        petMood = "wake"
        scheduledSleep = false
        houseLabel?.visibility = View.GONE
        petView?.mood = "wake"
        energy = (energy + 28).coerceAtMost(100)
        getSharedPreferences("adopets_settings", MODE_PRIVATE).edit().putInt("energy", energy).putBoolean("manual_sleep", false).apply()
        playPetWakeSound()
        chooseDestination()
        nextDecisionAt = android.os.SystemClock.uptimeMillis() + 5_000L
    }

    private fun isWithinSleepWindow(): Boolean {
        val prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        return try {
            val now = java.time.LocalTime.now()
            val start = java.time.LocalTime.parse(prefs.getString("sleep_start", "22:00") ?: "22:00")
            val end = java.time.LocalTime.parse(prefs.getString("sleep_end", "07:00") ?: "07:00")
            if (start == end) false else if (start.isBefore(end)) !now.isBefore(start) && now.isBefore(end)
            else !now.isBefore(start) || now.isBefore(end)
        } catch (_: Exception) { false }
    }

    private fun chooseDestination() {
        if (appVisible || petMood == "sleep") return
        val maxX = (resources.displayMetrics.widthPixels - overlayWidth).coerceAtLeast(0)
        val safeTop = (24 * resources.displayMetrics.density).toInt()
        val safeBottom = safeBottom()
        val maxY = (safeBottom - overlayHeight).coerceAtLeast(safeTop)
        targetX = Random.nextInt(0, maxX + 1).toFloat()
        targetY = Random.nextInt(safeTop, maxY + 1).toFloat()
        moving = true
    }

    private fun safeBottom(): Int = (resources.displayMetrics.heightPixels * 0.64f).toInt()

    private fun gravityEnabled(): Boolean =
        getSharedPreferences("adopets_settings", MODE_PRIVATE).getBoolean("gravity_enabled", false)

    private fun applySettings() {
        val prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        petName = prefs.getString("pet_name", "Michi") ?: "Michi"
        val pet = prefs.getString("pet", "cat") ?: "cat"
        petView?.petType = pet
        petView?.skin = prefs.getString("pet_skin", "natural") ?: "natural"
        petView?.speed = prefs.getInt("speed", 1).coerceIn(0, 2)
        houseLabel?.text = "🏠  $petName está durmiendo"
        if (!gravityEnabled()) {
            verticalVelocity = 0f
            grounded = false
            if (petMood != "sleep") chooseDestination()
        }
        if (!prefs.getBoolean("sound_enabled", true)) runCatching { sound?.stopTone() }
    }

    private fun moveTowardTarget() {
        val view = root ?: return
        val params = view.layoutParams as? WindowManager.LayoutParams ?: return
        val dx = targetX - params.x
        val dy = if (gravityEnabled()) 0f else targetY - params.y
        val distance = hypot(dx, dy)
        if (distance < 7f) {
            moving = false
            petMood = "idle"
            petView?.mood = "idle"
            return
        }
        val density = resources.displayMetrics.density
        val baseSpeed = when (getSharedPreferences("adopets_settings", MODE_PRIVATE).getInt("speed", 1)) {
            0 -> 3.8f
            2 -> 8.5f
            else -> 6f
        } * density
        val step = baseSpeed.coerceAtMost(distance)
        if (abs(dx) > 1f) petView?.scaleX = if (dx > 0) 1f else -1f
        params.x = (params.x + dx / distance * step).toInt()
        if (!gravityEnabled()) params.y = (params.y + dy / distance * step).toInt().coerceIn((24 * density).toInt(), (safeBottom() - overlayHeight).coerceAtLeast(0))
        windowManager?.updateViewLayout(view, params)
    }

    private fun applyGravity() {
        val view = root ?: return
        val params = view.layoutParams as? WindowManager.LayoutParams ?: return
        if (!gravityEnabled()) return
        val floor = (safeBottom() - overlayHeight).coerceAtLeast(0)
        if (petMood == "sleep") {
            if (params.y != floor) {
                params.y = floor
                windowManager?.updateViewLayout(view, params)
            }
            verticalVelocity = 0f
            grounded = true
            return
        }
        val density = resources.displayMetrics.density
        val dt = 0.032f
        verticalVelocity += 1_650f * density * dt
        params.y = (params.y + verticalVelocity * dt).toInt()
        if (params.y >= floor) {
            params.y = floor
            if (!grounded && verticalVelocity > 260f * density) {
                verticalVelocity = -verticalVelocity * 0.22f
                val now = android.os.SystemClock.uptimeMillis()
                if (now - lastLandingSoundAt > 1_000L) {
                    playSound(ToneGenerator.TONE_PROP_ACK, 75)
                    lastLandingSoundAt = now
                }
            } else {
                verticalVelocity = 0f
                grounded = true
            }
        } else {
            grounded = false
        }
        windowManager?.updateViewLayout(view, params)
    }

    private fun jump(strength: Float = 570f) {
        verticalVelocity = -strength * resources.displayMetrics.density
        grounded = false
        playSound(ToneGenerator.TONE_PROP_BEEP, 95)
    }

    private fun playSound(tone: Int, duration: Int = 120) {
        if (petMood == "sleep" || !getSharedPreferences("adopets_settings", MODE_PRIVATE).getBoolean("sound_enabled", true)) return
        runCatching { sound?.startTone(tone, duration) }
    }

    private fun playPetSound() {
        if (petMood == "sleep" || !getSharedPreferences("adopets_settings", MODE_PRIVATE).getBoolean("sound_enabled", true)) return
        when (getSharedPreferences("adopets_settings", MODE_PRIVATE).getString("pet", "cat")) {
            "cat" -> if (catMeowLoaded) runCatching { soundPool?.play(catMeowSoundId, .9f, .9f, 1, 0, 1f) }
                    else playSound(ToneGenerator.TONE_PROP_BEEP, 150)
            "fox" -> playSound(ToneGenerator.TONE_PROP_ACK, 110)
            else -> playSound(ToneGenerator.TONE_PROP_PROMPT, 90)
        }
    }
    private fun playPetSleepSound() { if (petMood != "sleep") playPetSound() }
    private fun playPetWakeSound() { if (petMood != "sleep") playPetSound() }

    private fun showBubbleFor(duration: Long) {
        bubble?.visibility = View.VISIBLE
        bubbleVisible = true
        handler.removeCallbacks(hideBubble)
        handler.postDelayed(hideBubble, duration)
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
                    downX = params.x
                    downY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    dragged = false
                    moving = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (abs(dx) > 7 || abs(dy) > 7) dragged = true
                    params.x = downX + dx.toInt()
                    params.y = (downY + dy.toInt()).coerceIn((24 * resources.displayMetrics.density).toInt(), (safeBottom() - overlayHeight).coerceAtLeast(0))
                    verticalVelocity = 0f
                    grounded = params.y >= resources.displayMetrics.heightPixels - overlayHeight - 2
                    windowManager?.updateViewLayout(overlay, params)
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragged) {
                        lastTouchAt = android.os.SystemClock.uptimeMillis()
                        playPetSound()
                        if (grounded) jump(430f)
                        petMood = "happy"
                        energy = (energy + 4).coerceAtMost(100)
                        petView?.mood = "happy"
                        bubble?.text = "$petName: ¡me encanta que me acaricies! 💜"
                        showBubbleFor(3_500L)
                        nextDecisionAt = lastTouchAt + 5_000L
                    }
                    return true
                }
            }
            return true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getBooleanExtra("app_visible", false) == true) {
            appVisible = true
            root?.visibility = View.GONE
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (visitReceiverRegistered) runCatching { unregisterReceiver(visitReceiver) }
        root?.let { runCatching { windowManager?.removeView(it) } }
        runCatching { sound?.release() }
        sound = null
        runCatching { soundPool?.release() }
        soundPool = null
        root = null
        petView = null
        bubble = null
        houseLabel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
