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
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.PI
import kotlin.random.Random
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PetOverlayService : Service() {
    companion object {
        const val ACTION_SLEEP_NOW = "com.sergiodev.adopets.SLEEP_NOW"
        const val ACTION_WAKE_NOW = "com.sergiodev.adopets.WAKE_NOW"
        const val ACTION_DISABLE_SLEEP = "com.sergiodev.adopets.DISABLE_SLEEP"
        const val ACTION_REFRESH_SLEEP = "com.sergiodev.adopets.REFRESH_SLEEP"
        const val ACTION_CARE = "com.sergiodev.adopets.CARE"
        const val ACTION_HIDE_OVERLAY = "com.sergiodev.adopets.HIDE_OVERLAY"
        const val ACTION_SHOW_OVERLAY = "com.sergiodev.adopets.SHOW_OVERLAY"
        const val ACTION_REFRESH_SKIN = "com.sergiodev.adopets.REFRESH_SKIN"
    }

    private var windowManager: WindowManager? = null
    private var root: FrameLayout? = null
    private var petView: PixelPetView? = null
    private var bubble: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var bubbleVisible = false
    private var requestIndex = 0
    private var currentRequest = 0
    private var activeRequest = PetRequest("¿Jugamos un rato?", "¡Qué bien lo pasamos!", "play")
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
    private var scheduledSleep = false
    private var lastTouchAt = 0L
    private var verticalVelocity = 0f
    private var grounded = false
    private var dragging = false
    private var hamsterJumpStarted = false
    private var voiceTrack: AudioTrack? = null
    private var lastLandingSoundAt = 0L
    private var climbUntil = 0L
    private var flightUntil = 0L
    private var jumpFloorY = 0
    private var overlayHidden = false

    private data class PetRequest(val text: String, val completed: String, val mood: String)

    private fun requestForMoment(): PetRequest {
        val pet = getSharedPreferences("adopets_settings", MODE_PRIVATE).getString("pet", "cat") ?: "cat"
        val hour = LocalTime.now().hour
        return when {
            energy < 25 -> when (pet) {
                "dog" -> PetRequest("Estoy cansadito… ¿descansamos?", "Me quedaré dormido un ratito.", "sleep")
                "dragon" -> PetRequest("Mis alas necesitan descansar.", "A recargar energía.", "sleep")
                "hamster" -> PetRequest("Tengo sueñito… ¿me dejas dormir?", "Zzz… qué a gusto.", "sleep")
                else -> PetRequest("Tengo sueñito…", "Miau… a dormir.", "sleep")
            }
            pet == "hamster" && hour in 6..10 -> PetRequest("¿Me das una semilla de girasol?", "¡Ñam! ¡Qué rica semillita!", "eat_sunflower")
            pet == "hamster" && hour in 12..15 -> PetRequest("Tengo antojo de una galletita…", "¡Está deliciosa! Gracias 💛", "eat_cookie")
            hour in 6..10 -> when (pet) {
                "dog" -> PetRequest("¡Buenos días! ¿Salimos?", "¡Guau! ¡Qué buen día!", "walk")
                "dragon" -> PetRequest("El cielo está perfecto para volar.", "¡A volar!", "walk")
                else -> PetRequest("¡Buenos días! ¿Me acaricias?", "Miaaau… buenos días.", "idle")
            }
            hour in 12..15 -> PetRequest("¿Hacemos una pausa para jugar?", "¡Eso me ha gustado!", "play")
            hour >= 21 || hour < 6 -> when (pet) {
                "hamster" -> PetRequest("Tengo sueñito… ¿me dejas dormir?", "Zzz… qué a gusto.", "sleep")
                "dog" -> PetRequest("Ya es tarde… me entra sueño.", "Buenas noches.", "sleep")
                "dragon" -> PetRequest("Voy a plegar mis alas y descansar.", "Hasta mañana.", "sleep")
                else -> PetRequest("Es hora de acurrucarme.", "Dulces sueños.", "sleep")
            }
            pet == "hamster" -> PetRequest("¿Me das una galletita?", "¡Ñam ñam! ¡Me encantan!", "eat_cookie")
            else -> when (pet) {
                "dog" -> PetRequest("¿Me lanzas algo para buscar?", "¡Lo encontré! ¡Guau!", "play")
                "dragon" -> PetRequest("¿Quieres verme dar una vuelta por el aire?", "¡Mira cómo vuelo!", "play")
                else -> PetRequest("¿Me das un mimo?", "Mrr… así está mejor.", "idle")
            }
        }
    }

    private val thinkLoop = object : Runnable {
        override fun run() {
            if (!bubbleVisible && root != null && petMood != "sleep") showThought()
            handler.postDelayed(this, 90_000L + Random.nextLong(0, 60_000L))
        }
    }

    private val brainLoop = object : Runnable {
        override fun run() {
            val now = android.os.SystemClock.uptimeMillis()
            if (petMood == "fly" && now >= flightUntil) {
                val blueNeon = petTypeIsDragon() &&
                    getSharedPreferences("adopets_settings", MODE_PRIVATE).getString("dragon_skin", "classic") == "neon_blue"
                if (blueNeon) {
                    petMood = "dive"
                    petView?.mood = "dive"
                    moving = false
                    handler.postDelayed({
                        if (petMood == "dive") {
                            petMood = "land"
                            petView?.mood = "land"
                            targetY = safeFloor().toFloat()
                            targetX = (root?.layoutParams as? WindowManager.LayoutParams)?.x?.toFloat() ?: targetX
                            moving = true
                            nextDecisionAt = android.os.SystemClock.uptimeMillis() + 1_500L
                        }
                    }, 700L)
                } else {
                    petMood = "land"
                    petView?.mood = "land"
                    nextDecisionAt = now + 1_500L
                    targetY = safeFloor().toFloat()
                    targetX = (root?.layoutParams as? WindowManager.LayoutParams)?.x?.toFloat() ?: targetX
                    moving = true
                }
            }
            if (petMood == "fly" && !moving && now < flightUntil) chooseFlightDestination()
            if (petMood == "sleep") {
                if ((scheduledSleep && !isSleepScheduleEnabled()) || now >= sleepUntil) {
                    wakePet()
                }
            } else if (isSleepScheduleEnabled() && isInsideSleepWindow()) {
                if (!bubbleVisible) startScheduledSleep()
            } else if (!bubbleVisible && now >= nextDecisionAt && petMood != "land") {
                makeAutonomousDecision(now)
            }
            if (moving && petMood != "sleep" && petMood != "groom") moveTowardTarget()
            if (petMood == "climb" && now >= climbUntil) { petMood = "idle"; petView?.mood = petMood; nextDecisionAt = now + 3_000L }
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
        val filter = IntentFilter(PetVisitManager.ACTION_STATE)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(visitReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(visitReceiver, filter)
        visitReceiverRegistered = true
        voiceTrack = null
        overlayHidden = getSharedPreferences("adopets_settings", MODE_PRIVATE).getBoolean("app_foreground", false)
        if (!overlayHidden) showPet()
        handler.postDelayed(thinkLoop, if (petTypeIsHamster()) 12_000L else 90_000L)
        handler.postDelayed(brainLoop, 500L)
        nextDecisionAt = android.os.SystemClock.uptimeMillis() + 2_000L
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SLEEP_NOW -> { PetNeedsManager.act(this, "sleep"); startSleeping(Long.MAX_VALUE, scheduled = false) }
            ACTION_WAKE_NOW -> wakePet()
            ACTION_DISABLE_SLEEP -> {
                if (scheduledSleep) wakePet()
            }
            ACTION_REFRESH_SLEEP -> {
                nextDecisionAt = 0L
            }
            ACTION_CARE -> handleCare(intent?.getStringExtra("care") ?: "pet")
            ACTION_HIDE_OVERLAY -> hidePet()
            ACTION_SHOW_OVERLAY -> { overlayHidden = false; if (root == null) showPet() }
            ACTION_REFRESH_SKIN -> {
                petView?.dragonSkin = getSharedPreferences("adopets_settings", MODE_PRIVATE).getString("dragon_skin", "classic") ?: "classic"
            }
        }
        return START_STICKY
    }

    private fun isSleepScheduleEnabled(): Boolean =
        getSharedPreferences("adopets_settings", MODE_PRIVATE)
            .getBoolean("sleep_schedule_enabled", true)

    private fun sleepStart(): LocalTime = LocalTime.of(22, 0)

    private fun sleepEnd(): LocalTime = LocalTime.of(7, 0)

    private fun isInsideSleepWindow(): Boolean {
        val time = LocalTime.now()
        return if (sleepStart().isAfter(sleepEnd())) {
            !time.isBefore(sleepStart()) || time.isBefore(sleepEnd())
        } else {
            !time.isBefore(sleepStart()) && time.isBefore(sleepEnd())
        }
    }

    private fun startScheduledSleep() {
        val now = LocalDateTime.now()
        val endDate = if (!now.toLocalTime().isBefore(sleepStart())) LocalDate.now().plusDays(1) else LocalDate.now()
        val end = LocalDateTime.of(endDate, sleepEnd())
        val duration = Duration.between(now, end).toMillis().coerceAtLeast(1_000L)
        startSleeping(duration, scheduled = true)
    }

    private fun wakePet() {
        scheduledSleep = false
        petMood = "wake"
        petView?.mood = "wake"
        moving = false
        energy = (energy + 28).coerceAtMost(100)
        sleepUntil = 0L
        playSound(0, 120)
        chooseDestination()
        nextDecisionAt = android.os.SystemClock.uptimeMillis() + 5_000L
    }

    private fun hidePet() {
        overlayHidden = true
        root?.let { runCatching { windowManager?.removeView(it) } }
        root = null
        petView = null
        bubble = null
        bubbleVisible = false
    }

    private fun showPet() {
        if (overlayHidden) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        val pet = (prefs.getString("pet", "cat") ?: "cat")
            .takeIf { it in setOf("cat", "dog", "dragon", "hamster") } ?: "cat"
        val size = prefs.getInt("size", 1).coerceIn(0, 2)
        val speed = prefs.getInt("speed", 1).coerceIn(0, 2)
        val density = resources.displayMetrics.density
        val dimension = (listOf(88, 116, 148)[size] * density).toInt()
        val bubbleHeight = (48 * density).toInt()
        val bubbleWidth = maxOf(dimension, (listOf(148, 164, 180)[size] * density).toInt())
        overlayWidth = bubbleWidth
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
            textSize = listOf(10f, 11f, 12f)[size]
            maxWidth = bubbleWidth - (8 * density).toInt()
            setTextColor(Color.rgb(54, 39, 67))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding((8 * density).toInt(), (5 * density).toInt(), (8 * density).toInt(), (5 * density).toInt())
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
            y = (resources.displayMetrics.heightPixels * .24f).toInt()
        }
        windowManager?.addView(container, params)
        root = container
        petView = sprite
        bubble = thought
    }

    private fun showThought() {
        currentRequest = requestIndex++
        activeRequest = requestForMoment()
        bubble?.text = activeRequest.text + "\nTócame si quieres"
        showBubbleFor(10_000L)
    }

    private fun fulfilRequest() {
        val request = activeRequest
        PetNeedsManager.act(this, when (request.mood) { "eat_sunflower", "eat_cookie" -> "food"; "play" -> "play"; "sleep" -> "sleep"; else -> "pet" })
        when (request.mood) {
            "sleep" -> startSleeping(25_000L)
            "walk" -> { petMood = "walk"; chooseDestination() }
            "play" -> { petMood = "play"; energy = (energy - 10).coerceAtLeast(0) }
            "eat_sunflower", "eat_cookie" -> {
                petMood = request.mood
                energy = (energy + 18).coerceAtMost(100)
                moving = false
                DailyMissionManager.record(this, "feed")
            }
            else -> { petMood = "happy"; energy = (energy + 5).coerceAtMost(100) }
        }
        petView?.mood = petMood
        bubble?.text = request.completed
        showBubbleFor(4_500L)
        if (request.mood == "eat_sunflower" || request.mood == "eat_cookie") {
            handler.postDelayed({ if (petMood == request.mood) { petMood = "idle"; petView?.mood = "idle" } }, 3_800L)
        }
        nextDecisionAt = android.os.SystemClock.uptimeMillis() + 5_000L
    }

    private fun makeAutonomousDecision(now: Long) {
        energy = (energy - Random.nextInt(1, 4)).coerceAtLeast(0)
        when {
            energy <= 18 -> startSleeping(Random.nextLong(28_000L, 46_000L))
            petTypeIsHamster() -> {
                when (Random.nextInt(100)) {
                    in 0..18 -> {
                        if (grounded) jump(500f) else hamsterAction("run", 2_000L)
                        nextDecisionAt = now + 2_200L
                    }
                    in 19..29 -> hamsterAction("trip", 1_500L)
                    in 30..42 -> hamsterAction("box", 2_700L)
                    in 43..55 -> hamsterAction("gift", 2_500L)
                    in 56..70 -> hamsterAction("happy", 2_000L)
                    in 71..84 -> hamsterAction("groom", 2_600L)
                    else -> {
                        petMood = "walk"
                        petView?.mood = petMood
                        DailyMissionManager.record(this@PetOverlayService, "explore")
                        chooseDestination()
                        nextDecisionAt = now + Random.nextLong(5_000L, 9_000L)
                    }
                }
            }
            petTypeIsDragon() && (getSharedPreferences("adopets_settings", MODE_PRIVATE).getString("dragon_skin", "classic") == "neon_red") && Random.nextInt(100) < 16 -> {
                petMood = "sneeze"
                petView?.mood = "sneeze"
                moving = false
                handler.postDelayed({
                    if (petMood == "sneeze") { petMood = "idle"; petView?.mood = "idle" }
                }, 2_200L)
                nextDecisionAt = now + 2_500L
            }
            petTypeIsDragon() && Random.nextInt(100) < 48 -> {
                val neonSkin = getSharedPreferences("adopets_settings", MODE_PRIVATE).getString("dragon_skin", "classic")
                petMood = if (neonSkin == "neon_blue" || neonSkin == "neon_red") "climb" else "fly"
                petView?.mood = petMood
                energy = (energy - 12).coerceAtLeast(0)
                flightUntil = now + Random.nextLong(3_500L, 5_500L)
                chooseFlightDestination()
                if (petMood == "climb") {
                    handler.postDelayed({
                        if (petMood == "climb") { petMood = "fly"; petView?.mood = "fly" }
                    }, 650L)
                }
                nextDecisionAt = flightUntil
            }
            Random.nextInt(100) < 22 -> {
                petMood = "groom"
                moving = false
                petView?.mood = "groom"
                nextDecisionAt = now + Random.nextLong(3_000L, 6_000L)
            }
            Random.nextInt(100) < 28 -> {
                petMood = "play"
                DailyMissionManager.record(this@PetOverlayService, "play")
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

    private fun hamsterAction(action: String, duration: Long) {
        moving = false
        petMood = action
        petView?.mood = action
        // Correr es una animación en el mismo sitio. Solo "walk" cambia de posición.
        nextDecisionAt = android.os.SystemClock.uptimeMillis() + duration
        handler.postDelayed({
            if (petMood == action) {
                moving = false
                petMood = "idle"
                petView?.mood = "idle"
                nextDecisionAt = android.os.SystemClock.uptimeMillis() + Random.nextLong(2_000L, 4_000L)
            }
        }, duration)
    }

    private fun startSleeping(duration: Long, scheduled: Boolean = false) {
        petMood = "sleep"
        scheduledSleep = scheduled
        moving = false
        verticalVelocity = 0f
        // El sueño es silencioso: no se emiten tonos al acostarse.
        sleepUntil = if (duration == Long.MAX_VALUE) Long.MAX_VALUE else android.os.SystemClock.uptimeMillis() + duration
        petView?.mood = "sleep"
        nextDecisionAt = sleepUntil
    }

    private fun petTypeIsDragon(): Boolean =
        (getSharedPreferences("adopets_settings", MODE_PRIVATE).getString("pet", "cat") ?: "cat") == "dragon"

    private fun petTypeIsHamster(): Boolean =
        (getSharedPreferences("adopets_settings", MODE_PRIVATE).getString("pet", "cat") ?: "cat") == "hamster"

    private fun chooseFlightDestination() {
        root ?: return
        val maxX = (resources.displayMetrics.widthPixels - overlayWidth).coerceAtLeast(0)
        targetX = Random.nextInt(0, maxX + 1).toFloat()
        val top = (resources.displayMetrics.heightPixels * .07f).toInt()
        val bottom = (resources.displayMetrics.heightPixels * .48f).toInt().coerceAtMost(safeFloor())
        targetY = Random.nextInt(top.coerceAtMost(bottom), bottom + 1).toFloat()
        moving = true
    }

    private fun safeBottom(): Int = (240 * resources.displayMetrics.density).toInt()

    private fun safeFloor(): Int =
        (resources.displayMetrics.heightPixels - overlayHeight - safeBottom()).coerceAtLeast(0)

    private fun chooseDestination() {
        root ?: return
        val maxX = (resources.displayMetrics.widthPixels - overlayWidth).coerceAtLeast(0)
        val localTarget = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        val targetAvailable = localTarget.getBoolean("screen_target_valid", false) &&
            localTarget.getBoolean("screen_accessibility_enabled", false)
        if (targetAvailable) {
            targetX = (localTarget.getFloat("screen_target_x", 0f) - overlayWidth / 2f)
                .coerceIn(0f, maxX.toFloat())
            targetY = (localTarget.getFloat("screen_target_y", 0f) - overlayHeight * .72f)
                .coerceIn(0f, safeFloor().toFloat())
            moving = true
            return
        }
        targetX = Random.nextInt(0, maxX + 1).toFloat()
        targetY = if (getSharedPreferences("adopets_settings", MODE_PRIVATE).getBoolean("gravity_enabled", false)) {
            safeFloor().toFloat()
        } else {
            val top = (resources.displayMetrics.heightPixels * .08f).toInt()
            val bottom = (resources.displayMetrics.heightPixels * .78f).toInt().coerceAtMost(safeFloor())
            Random.nextInt(top.coerceAtMost(bottom), bottom + 1).toFloat()
        }
        moving = true
    }

    private fun moveTowardTarget() {
        val view = root ?: return
        val params = view.layoutParams as? WindowManager.LayoutParams ?: return
        val dx = targetX - params.x
        val dy = targetY - params.y
        val distance = hypot(dx, dy)
        if (distance < 7f) {
            moving = false
            // El dragón conserva el estado de vuelo mientras cambia de punto.
            if (petMood == "fly" || petMood == "climb") return
            if (petMood == "land") grounded = true
            petMood = "idle"
            petView?.mood = "idle"
            return
        }
        val density = resources.displayMetrics.density
        val baseSpeed = when (getSharedPreferences("adopets_settings", MODE_PRIVATE).getInt("speed", 1)) {
            0 -> 4.5f
            2 -> 10f
            else -> 7f
        } * density
        val step = baseSpeed.coerceAtMost(distance)
        params.x = (params.x + dx / distance * step).toInt().coerceIn(0, (resources.displayMetrics.widthPixels - overlayWidth).coerceAtLeast(0))
        val gravityEnabled = getSharedPreferences("adopets_settings", MODE_PRIVATE).getBoolean("gravity_enabled", false)
        if (!gravityEnabled || petMood == "fly" || petMood == "land") {
            val safeTop = (resources.displayMetrics.heightPixels * .06f).toInt()
            params.y = (params.y + dy / distance * step).toInt().coerceIn(safeTop, safeFloor())
        }
        if (abs(dx) > 1f) petView?.facing = if (dx < 0f) -1f else 1f
        petView?.motionVertical = abs(dy) > abs(dx) * 1.15f
        petView?.motionDownward = dy > 0f
        val depthRange = (resources.displayMetrics.heightPixels - overlayHeight).coerceAtLeast(1).toFloat()
        petView?.depth = .80f + .30f * (params.y / depthRange).coerceIn(0f, 1f)
        windowManager?.updateViewLayout(view, params)
    }

    private fun applyGravity() {
        if (dragging) return
        val view = root ?: return
        val params = view.layoutParams as? WindowManager.LayoutParams ?: return
        if (petTypeIsHamster() && petMood == "fall" && !hamsterJumpStarted) {
            petMood = "idle"
            petView?.mood = "idle"
            verticalVelocity = 0f
            grounded = true
            return
        }
        if (petMood == "fly" || petMood == "land") {
            grounded = false
            return
        }
        val gravityEnabled = getSharedPreferences("adopets_settings", MODE_PRIVATE).getBoolean("gravity_enabled", false)
        if (!gravityEnabled && petMood != "jump" && petMood != "fall") {
            grounded = true
            return
        }
        val floor = if (!gravityEnabled && (petMood == "jump" || petMood == "fall")) jumpFloorY else safeFloor()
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
            val wasAirborne = !grounded
            verticalVelocity = 0f
            grounded = true
            if (wasAirborne) {
                val now = android.os.SystemClock.uptimeMillis()
                if (now - lastLandingSoundAt > 1_000L) {
                    playSound(0, 75)
                    lastLandingSoundAt = now
                }
            }
            if (petMood == "jump" || petMood == "fall") {
                petMood = "idle"
                petView?.mood = "idle"
                hamsterJumpStarted = false
                nextDecisionAt = android.os.SystemClock.uptimeMillis() + 1_200L
            }
        } else {
            grounded = false
            // La caída del hámster solo es la segunda fase de un salto real:
            // primero despega, después alcanza el punto alto y finalmente cae.
            if (petTypeIsHamster() && hamsterJumpStarted && petMood == "jump" && verticalVelocity > 0f) {
                petMood = "fall"
                petView?.mood = "fall"
            }
        }
        windowManager?.updateViewLayout(view, params)
    }

    private fun jump(strength: Float = 570f) {
        if (!grounded || dragging || petMood == "fly" || petMood == "sleep") return
        moving = false
        val params = root?.layoutParams as? WindowManager.LayoutParams
        jumpFloorY = if (getSharedPreferences("adopets_settings", MODE_PRIVATE).getBoolean("gravity_enabled", false)) {
            safeFloor()
        } else {
            (params?.y ?: 0).coerceIn(0, safeFloor())
        }
        petMood = "jump"
        petView?.mood = "jump"
        if (petTypeIsHamster()) hamsterJumpStarted = true
        verticalVelocity = -strength * resources.displayMetrics.density
        grounded = false
        playSound(0, 95)
    }

    // No usar tonos sintetizados: las voces se activarán cuando estén integradas las grabaciones reales.
    @Suppress("UNUSED_PARAMETER")
    private fun playSound(tone: Int, duration: Int = 120) = Unit

    private fun handleCare(kind: String) {
        PetNeedsManager.act(this, kind)
        if (petMood == "sleep" && kind != "wake") wakePet()
        DailyMissionManager.record(this, "care")
        if (kind == "play") DailyMissionManager.record(this, "play")
        when (kind) {
            "food" -> { energy = (energy + 24).coerceAtMost(100); petMood = "happy"; bubble?.text = "¡Qué rico! Gracias por la comida 🥕" }
            "water" -> { energy = (energy + 12).coerceAtMost(100); petMood = "happy"; bubble?.text = "¡Agüita fresca! 💧" }
            "play" -> { energy = (energy - 12).coerceAtLeast(0); moving = false; petMood = "play"; bubble?.text = "¡A jugar! 🎾" }
            "groom" -> { petMood = "groom"; bubble?.text = "Mmm… ¡qué bien se siente estar limpio! 🫧" }
            else -> { energy = (energy + 4).coerceAtMost(100); petMood = "happy"; bubble?.text = "¡Me encantan tus caricias! 💜" }
        }
        petView?.mood = petMood
        showBubbleFor(3_500L)
        playSound(0, 100)
        nextDecisionAt = android.os.SystemClock.uptimeMillis() + 4_000L
    }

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
                    dragging = true
                    moving = false
                    hamsterJumpStarted = false
                    verticalVelocity = 0f
                    petMood = "idle"
                    petView?.mood = "idle"
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (abs(dx) > 7 || abs(dy) > 7) dragged = true
                    val maxX = (resources.displayMetrics.widthPixels - overlayWidth).coerceAtLeast(0)
                    params.x = (downX + dx.toInt()).coerceIn(0, maxX)
                    params.y = (downY + dy.toInt()).coerceIn(0, safeFloor())
                    if (abs(dx) > 2f) petView?.facing = if (dx < 0f) -1f else 1f
                    verticalVelocity = 0f
                    grounded = params.y >= safeFloor() - 2
                    windowManager?.updateViewLayout(overlay, params)
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragging = false
                    lastTouchAt = android.os.SystemClock.uptimeMillis()
                    if (dragged) {
                        // Al soltarla, la mascota se acomoda en ese lugar: sobre un icono,
                        // junto a una app o cerca del texto. No intenta adivinar el contenido.
                        moving = false
                        verticalVelocity = 0f
                        grounded = params.y >= safeFloor() - 2
                        jumpFloorY = params.y
                        petMood = "rest"
                        petView?.mood = "rest"
                        bubble?.visibility = View.GONE
                        bubbleVisible = false
                        handler.removeCallbacks(hideBubble)
                        nextDecisionAt = lastTouchAt + Random.nextLong(14_000L, 22_000L)
                    } else if (event.action == MotionEvent.ACTION_UP && petTypeIsHamster() && bubbleVisible && activeRequest.mood in setOf("eat_sunflower", "eat_cookie")) {
                        fulfilRequest()
                    } else {
                        if (petMood != "sleep") playSound(0, 100)
                        DailyMissionManager.record(this@PetOverlayService, "care")
                        energy = (energy + 4).coerceAtMost(100)
                        moving = false
                        petMood = "happy"
                        petView?.mood = "happy"
                        bubble?.text = "¡Prrrr! Me encanta que me acaricies 💜"
                        showBubbleFor(3_500L)
                        nextDecisionAt = lastTouchAt + 5_000L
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
        runCatching { voiceTrack?.stop(); voiceTrack?.release() }
        voiceTrack = null
        root = null
        petView = null
        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
