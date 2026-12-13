package com.sergiodev.adopets

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.nsd.NsdManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private var nsd: NsdManager? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private lateinit var status: TextView
    private lateinit var pageHost: LinearLayout
    private lateinit var prefs: SharedPreferences
    private var preview: PixelPetView? = null
    private var nameInput: EditText? = null
    private var selectedPet = "cat"
    private var selectedSize = 1
    private var selectedSpeed = 1
    private var soundEnabled = false
    private var gravityEnabled = false
    private var sleepScheduleEnabled = true
    private var pendingOverlayPermission = false
    private var currentPage = "home"

    private val purple = Color.rgb(174, 119, 255)
    private val pageBackground = Color.rgb(24, 20, 38)
    private val panel = Color.rgb(42, 34, 61)
    private val muted = 0xFFBDB3CA.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nsd = getSystemService(NSD_SERVICE) as NsdManager
        prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        selectedPet = (prefs.getString("pet", "cat") ?: "cat").takeIf { it in setOf("cat", "dog", "dragon", "hamster") } ?: "cat"
        selectedSize = prefs.getInt("size", 1).coerceIn(0, 2)
        selectedSpeed = prefs.getInt("speed", 1).coerceIn(0, 2)
        soundEnabled = prefs.getBoolean("sound_enabled", false)
        gravityEnabled = prefs.getBoolean("gravity_enabled", false)
        sleepScheduleEnabled = prefs.getBoolean("sleep_schedule_enabled", true)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
            setBackgroundColor(pageBackground)
        }
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(TextView(this).apply {
            text = "ADO Pets"
            textSize = 25f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(Color.WHITE)
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        topBar.addView(actionButton("⚙", "Ajustes") { showPage("settings") }, LinearLayout.LayoutParams(dp(48), dp(44)))
        topBar.addView(actionButton("🔔", "Notificaciones de GitHub") { showPage("notifications") }, LinearLayout.LayoutParams(dp(48), dp(44)))
        root.addView(topBar)

        status = TextView(this).apply {
            text = "Tu compañero está listo."
            textSize = 12f
            setTextColor(0xFFE0D7EA.toInt())
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setBackgroundColor(panel)
        }
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5); bottomMargin = dp(7) })

        pageHost = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(pageHost, LinearLayout.LayoutParams(-1, 0, 1f))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }
        listOf("Loopy" to "home", "Cuidados" to "care", "Mascotas" to "pets", "Eventos" to "events", "Visitas" to "visits", "Créditos" to "credits").forEach { (label, page) ->
            bottom.addView(actionButton(label, label) { showPage(page) }, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        root.addView(bottom)
        setContentView(root)

        showPage("home")
        PetVisitManager.start(this) { message -> runOnUiThread { status.text = message } }
        AppUpdater.check(this, status)
        requestNotificationPermissionOrPostNotice()
        handlePermissionIntent(intent)
    }

    private fun showPage(page: String) {
        currentPage = page
        pageHost.removeAllViews()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(2), dp(4), dp(2), dp(10))
        }
        when (page) {
            "care" -> buildCarePage(content)
            "pets" -> buildPetsPage(content)
            "events" -> buildEventsPage(content)
            "visits" -> buildVisitsPage(content)
            "credits" -> buildCreditsPage(content)
            "settings" -> buildSettingsPage(content)
            "notifications" -> buildGithubNotificationsPage(content)
            else -> buildHomePage(content)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        scroll.addView(content)
        pageHost.addView(scroll, LinearLayout.LayoutParams(-1, -1))
    }

    private fun buildHomePage(content: LinearLayout) {
        content.addView(TextView(this).apply {
            text = "Tu pequeño mundo"
            textSize = 21f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "Una mascota con personalidad y vida propia."
            textSize = 13f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }, matchWrap())
        preview = PixelPetView(this).apply {
            petType = selectedPet
            speed = selectedSpeed
            mood = "idle"
            dragonSkin = prefs.getString("dragon_skin", "classic") ?: "classic"
        }
        content.addView(preview, LinearLayout.LayoutParams(-1, dp(210)))
        val petName = prefs.getString("pet_name", defaultPetName()) ?: defaultPetName()
        content.addView(TextView(this).apply {
            text = petName
            textSize = 19f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }, matchWrap())
        val row1 = horizontalRow()
        row1.addView(actionButton("Mostrar mascota") { enablePetOverlay() }, weighted())
        row1.addView(actionButton("Ocultar mascota") {
            prefs.edit().putBoolean("overlay_enabled", false).apply()
            stopService(Intent(this, PetOverlayService::class.java))
            status.text = "Mascota flotante desactivada."
        }, weighted())
        content.addView(row1, matchWrap())
        content.addView(actionButton("Ver necesidades y cuidados") { showPage("care") }, matchWrap())
        addSection(content, "CUIDAR Y JUGAR")
        val care1 = horizontalRow()
        care1.addView(actionButton("Comida") { care("food") }, weighted())
        care1.addView(actionButton("Agua") { care("water") }, weighted())
        care1.addView(actionButton("Jugar") { care("play") }, weighted())
        content.addView(care1, matchWrap())
        val care2 = horizontalRow()
        care2.addView(actionButton("Acariciar") { care("pet") }, weighted())
        care2.addView(actionButton("Asear") { care("groom") }, weighted())
        care2.addView(actionButton("Dormir") { sendPetAction(PetOverlayService.ACTION_SLEEP_NOW) }, weighted())
        content.addView(care2, matchWrap())
        content.addView(actionButton("Despertar mascota") { sendPetAction(PetOverlayService.ACTION_WAKE_NOW) }, matchWrap())
    }

    private fun buildCarePage(content: LinearLayout) {
        val needs = PetNeedsManager.read(this)
        val name = prefs.getString("pet_name", defaultPetName()) ?: defaultPetName()
        addSection(content, "CUIDADOS DE $name".uppercase())
        content.addView(TextView(this).apply {
            text = "Cuida sus necesidades como en un juego de mascota virtual. Los indicadores bajan poco a poco incluso cuando no estás jugando."
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(8), dp(4), dp(8), dp(10))
        }, matchWrap())
        addNeedBar(content, "🍎 Alimentación", needs.food)
        addNeedBar(content, "💧 Agua", needs.water)
        addNeedBar(content, "🫧 Higiene", needs.clean)
        addNeedBar(content, "🎾 Diversión", needs.funLevel)
        addNeedBar(content, "⚡ Energía", needs.energy)
        val warning = when {
            needs.food < 20 -> "Tiene mucha hambre. Dale algo de comer."
            needs.water < 20 -> "Tiene sed. Recuerda darle agua."
            needs.clean < 20 -> "Necesita un baño o aseo."
            needs.energy < 20 -> "Está agotado. Déjalo dormir."
            needs.funLevel < 20 -> "Está aburrido. Juega un rato con él."
            else -> "¡Está bastante bien! Sigue cuidándolo."
        }
        content.addView(TextView(this).apply {
            text = warning
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (needs.food < 20 || needs.water < 20 || needs.clean < 20 || needs.energy < 20 || needs.funLevel < 20) 0xFFFFC36B.toInt() else 0xFF8BE0A0.toInt())
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(panel)
        }, matchWrap())
        addSection(content, "ATENDER")
        val row1 = horizontalRow()
        row1.addView(actionButton("Dar comida") { care("food"); showPage("care") }, weighted())
        row1.addView(actionButton("Dar agua") { care("water"); showPage("care") }, weighted())
        content.addView(row1, matchWrap())
        val row2 = horizontalRow()
        row2.addView(actionButton("Jugar") { care("play"); showPage("care") }, weighted())
        row2.addView(actionButton("Asear") { care("groom"); showPage("care") }, weighted())
        content.addView(row2, matchWrap())
        val row3 = horizontalRow()
        row3.addView(actionButton("Dormir") {
            if (prefs.getBoolean("overlay_enabled", false)) sendPetAction(PetOverlayService.ACTION_SLEEP_NOW) else PetNeedsManager.act(this, "sleep")
            showPage("care")
        }, weighted())
        row3.addView(actionButton("Acariciar") { care("pet"); showPage("care") }, weighted())
        content.addView(row3, matchWrap())
        content.addView(actionButton("Actualizar indicadores") { showPage("care") }, matchWrap())
    }

    private fun addNeedBar(content: LinearLayout, label: String, value: Int) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setBackgroundColor(panel)
        }
        row.addView(TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.WHITE)
        }, LinearLayout.LayoutParams(dp(112), -2))
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = value
            progressTintList = android.content.res.ColorStateList.valueOf(
                when {
                    value < 25 -> 0xFFE66D78.toInt()
                    value < 55 -> 0xFFFFC36B.toInt()
                    else -> 0xFF8BE0A0.toInt()
                }
            )
        }
        row.addView(bar, LinearLayout.LayoutParams(0, dp(10), 1f))
        row.addView(TextView(this).apply {
            text = "$value%"
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.END
        }, LinearLayout.LayoutParams(dp(42), -2))
        content.addView(row, matchWrap())
    }

    private fun buildPetsPage(content: LinearLayout) {
        addSection(content, "ELIGE TU MASCOTA")
        listOf("Gatito" to "cat", "Perrito" to "dog", "Dragón" to "dragon", "Hámster" to "hamster").forEach { (label, type) ->
            content.addView(actionButton(if (selectedPet == type) "✓ $label" else label) { choosePet(type) }, matchWrap())
        }
        if (selectedPet == "dragon") {
            addSection(content, "ASPECTOS DEL DRAGÓN")
            val skin = prefs.getString("dragon_skin", "classic") ?: "classic"
            content.addView(actionButton(if (skin == "classic") "✓ Dragón clásico" else "Dragón clásico") { selectDragonSkin("classic") }, matchWrap())
            val redUnlocked = DailyMissionManager.isUnlocked(this, "neon_red")
            content.addView(actionButton((if (skin == "neon_red") "✓ " else "") + "Neón rojo " + if (redUnlocked) "· Desbloqueado" else "· Completa misiones diarias") {
                if (redUnlocked) selectDragonSkin("neon_red") else { status.text = "Completa al menos 2 misiones diarias para desbloquear el neón rojo."; showPage("events") }
            }, matchWrap())
            val blueUnlocked = DailyMissionManager.isUnlocked(this, "neon_blue")
            content.addView(actionButton((if (skin == "neon_blue") "✓ " else "") + "Neón azul " + if (blueUnlocked) "· Recompensa del evento" else "· Exclusivo del evento") {
                if (blueUnlocked) selectDragonSkin("neon_blue") else { status.text = "El neón azul solo se consigue completando las misiones del evento neón."; showPage("events") }
            }, matchWrap())
        }
        addSection(content, "NOMBRE")
        val input = EditText(this).apply {
            setSingleLine(true)
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            hint = "Nombre de tu mascota"
            setText(prefs.getString("pet_name", defaultPetName()))
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundColor(panel)
        }
        nameInput = input
        content.addView(input, matchWrap())
        content.addView(actionButton("Guardar nombre") {
            val name = input.text.toString().trim().take(18).ifBlank { defaultPetName() }
            prefs.edit().putString("pet_name", name).apply()
            status.text = "Tu mascota ahora se llama $name."
        }, matchWrap())
        addSection(content, "TAMAÑO")
        val sizes = horizontalRow()
        listOf("Pequeño", "Mediano", "Grande").forEachIndexed { index, label ->
            sizes.addView(actionButton(if (selectedSize == index) "✓ $label" else label) {
                selectedSize = index; saveSettings(); status.text = "Tamaño: $label."
            }, weighted())
        }
        content.addView(sizes, matchWrap())
        addSection(content, "VELOCIDAD")
        val speeds = horizontalRow()
        listOf("Tranquila", "Normal", "Rápida").forEachIndexed { index, label ->
            speeds.addView(actionButton(if (selectedSpeed == index) "✓ $label" else label) {
                selectedSpeed = index; preview?.speed = index; saveSettings(); status.text = "Movimiento: $label."
            }, weighted())
        }
        content.addView(speeds, matchWrap())
        addSection(content, "PERSONALIDAD Y SONIDO")
        content.addView(actionButton("Voces naturales de mascotas: en preparación") {
            status.text = "Las voces sintéticas están desactivadas. Se activarán con grabaciones reales de maullido, ladrido y rugido."
        }, matchWrap())
        content.addView(actionButton(if (gravityEnabled) "Gravedad: ACTIVADA" else "Gravedad: DESACTIVADA") {
            gravityEnabled = !gravityEnabled
            saveSettings()
            status.text = if (gravityEnabled) "Gravedad activada." else "Gravedad desactivada."
            showPage("pets")
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "Los sonidos vienen apagados al instalar. Si los activas, cada especie tiene su propia voz."
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(8), dp(6), dp(8), dp(10))
        }, matchWrap())
    }

    private fun buildEventsPage(content: LinearLayout) {
        DailyMissionManager.refreshDay(this)
        val missions = DailyMissionManager.missions(this)
        addSection(content, "MISIONES DIARIAS")
        content.addView(TextView(this).apply {
            text = "Completa objetivos para conseguir aspectos del dragón. El progreso diario se reinicia cada día; los aspectos desbloqueados se conservan."
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(8), dp(3), dp(8), dp(8))
        }, matchWrap())
        missions.forEach { mission ->
            content.addView(TextView(this).apply {
                text = (if (mission.complete) "✓ " else "• ") + mission.title + "\n" + mission.current.coerceAtMost(mission.target) + "/" + mission.target
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (mission.complete) 0xFF8BE0A0.toInt() else Color.WHITE)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setBackgroundColor(panel)
            }, matchWrap())
        }
        DailyMissionManager.evaluateRewards(this)
        val red = DailyMissionManager.isUnlocked(this, "neon_red")
        val blue = DailyMissionManager.isUnlocked(this, "neon_blue")
        addSection(content, "RECOMPENSAS")
        content.addView(TextView(this).apply {
            text = (if (red) "✓" else "🔒") + " Dragón neón rojo — " + if (red) "Desbloqueado permanentemente" else "Completa 2 de las 3 misiones diarias."
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setBackgroundColor(panel)
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = (if (blue) "✓" else "🔒") + " Dragón neón azul — aspecto exclusivo del evento. " + if (blue) "¡Lo tienes!" else "Completa las 3 misiones diarias y alimenta al hámster durante el evento."
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setBackgroundColor(panel)
        }, matchWrap())
        content.addView(actionButton("Actualizar progreso") { showPage("events") }, matchWrap())
        content.addView(actionButton("Elegir aspecto del dragón") { selectedPet = "dragon"; saveSettings(); showPage("pets") }, matchWrap())
    }

    private fun selectDragonSkin(skin: String) {
        if (skin == "neon_red" && !DailyMissionManager.isUnlocked(this, skin)) return
        if (skin == "neon_blue" && !DailyMissionManager.isUnlocked(this, skin)) return
        prefs.edit().putString("dragon_skin", skin).apply()
        preview?.dragonSkin = skin
        if (prefs.getBoolean("overlay_enabled", false)) sendPetAction(PetOverlayService.ACTION_REFRESH_SKIN)
        status.text = when (skin) {
            "neon_blue" -> "Aspecto neón azul equipado."
            "neon_red" -> "Aspecto neón rojo equipado."
            else -> "Aspecto clásico equipado."
        }
        showPage("pets")
    }

    private fun buildVisitsPage(content: LinearLayout) {
        addSection(content, "MASCOTAS CERCA DE TI")
        content.addView(TextView(this).apply {
            text = "Busca otros dispositivos ADO Pets conectados a la misma red Wi-Fi. Puedes invitar a sus mascotas y jugar juntas."
            textSize = 13f
            setTextColor(muted)
            setPadding(dp(8), dp(4), dp(8), dp(10))
        }, matchWrap())
        content.addView(actionButton("Buscar mascotas cercanas") { discoverPets() }, matchWrap())
        content.addView(actionButton("Detener búsqueda") {
            discovery?.let { runCatching { nsd?.stopServiceDiscovery(it) } }
            discovery = null
            status.text = "Búsqueda detenida."
        }, matchWrap())
        addSection(content, "DURANTE UNA VISITA")
        content.addView(actionButton("Jugar juntos") { PetVisitManager.setAction("PLAY"); status.text = "Las mascotas están jugando." }, matchWrap())
        content.addView(actionButton("Descansar juntos") { PetVisitManager.setAction("SLEEP"); status.text = "Las mascotas están descansando." }, matchWrap())
        content.addView(actionButton("Saludarse") { PetVisitManager.setAction("GREET"); status.text = "Las mascotas se están saludando." }, matchWrap())
        content.addView(actionButton("Terminar visita") { PetVisitManager.endVisit(); status.text = "La visita terminó." }, matchWrap())
        addSection(content, "AMIGAS QUE TE HAN VISITADO")
        val friends = PetVisitManager.friends(this)
        if (friends.isEmpty()) {
            content.addView(TextView(this).apply {
                text = "Todavía no hay amistades guardadas. Cuando aceptes una visita, la mascota aparecerá aquí."
                textSize = 13f
                setTextColor(muted)
                setPadding(dp(8), dp(8), dp(8), dp(12))
            }, matchWrap())
        } else {
            friends.forEach { friend ->
                content.addView(TextView(this).apply {
                    text = "♥  $friend"
                    textSize = 14f
                    setTextColor(Color.WHITE)
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    setBackgroundColor(panel)
                }, matchWrap())
            }
        }
    }

    private fun buildCreditsPage(content: LinearLayout) {
        addSection(content, "CRÉDITOS")
        content.addView(TextView(this).apply {
            text = "ADO Pets"
            textSize = 27f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(8))
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "Una pequeña compañía que vive en tu pantalla."
            textSize = 14f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }, matchWrap())
        addCredit(content, "Creación y desarrollo", "𐔌Sergio-Dev")
        addCredit(content, "Concepto y diseño", "ADO Pets")
        addCredit(content, "Ilustraciones", "Arte original de las mascotas aportado para este proyecto")
        addCredit(content, "Tecnología", "Android · Kotlin")
        addCredit(content, "Código fuente", "SergioOficial / Pixel-Studios")
        content.addView(TextView(this).apply {
            text = "Gracias por cuidar, visitar y hacer amistad con las mascotas."
            textSize = 13f
            setTextColor(purple)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(22), dp(8), dp(16))
        }, matchWrap())
    }


    private fun buildGithubNotificationsPage(content: LinearLayout) {
        addSection(content, "MENSAJES ENVIADOS DESDE GITHUB")
        content.addView(TextView(this).apply {
            text = "Aquí aparecen los avisos que publiques en notifications.json dentro del repositorio Pixel-Studios."
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(8), dp(4), dp(8), dp(10))
        }, matchWrap())
        val loading = TextView(this).apply {
            text = "Consultando el repositorio…"
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(panel)
        }
        content.addView(loading, matchWrap())
        Thread {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("https://raw.githubusercontent.com/SergioOficial/Pixel-Studios/main/notifications.json").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000
                    readTimeout = 12000
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "ADO-Pets-Android")
                }
                if (connection.responseCode !in 200..299) throw Exception("GitHub HTTP ${connection.responseCode}")
                val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val notices = root.optJSONArray("notifications")
                runOnUiThread {
                    content.removeView(loading)
                    if (notices == null || notices.length() == 0) {
                        content.addView(TextView(this).apply {
                            text = "No hay avisos nuevos. Cuando publiques uno en GitHub aparecerá aquí."
                            textSize = 13f
                            setTextColor(muted)
                            setPadding(dp(12), dp(14), dp(12), dp(14))
                            setBackgroundColor(panel)
                        }, matchWrap())
                    } else {
                        for (i in notices.length() - 1 downTo 0) {
                            val item = notices.optJSONObject(i) ?: continue
                            val title = item.optString("title", "Aviso de GitHub")
                            val message = item.optString("message", "")
                            val date = item.optString("date", "")
                            val card = LinearLayout(this).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(dp(13), dp(10), dp(13), dp(10))
                                setBackgroundColor(panel)
                            }
                            card.addView(TextView(this).apply {
                                text = title
                                textSize = 15f
                                typeface = Typeface.DEFAULT_BOLD
                                setTextColor(Color.WHITE)
                            })
                            card.addView(TextView(this).apply {
                                text = message
                                textSize = 13f
                                setTextColor(0xFFE0D7EA.toInt())
                                setPadding(0, dp(5), 0, dp(4))
                            })
                            if (date.isNotBlank()) card.addView(TextView(this).apply {
                                text = date
                                textSize = 10f
                                setTextColor(muted)
                            })
                            content.addView(card, matchWrap())
                        }
                    }
                }
            } catch (error: Exception) {
                runOnUiThread {
                    loading.text = "No se pudieron cargar los avisos de GitHub. Comprueba tu conexión y vuelve a abrir esta sección."
                }
            } finally { connection?.disconnect() }
        }.start()
    }

    private fun buildSettingsPage(content: LinearLayout) {
        addSection(content, "AJUSTES DE ADO PETS")
        content.addView(actionButton(if (sleepScheduleEnabled) "Horario de sueño: 22:00–07:00 ACTIVADO" else "Horario de sueño: DESACTIVADO") {
            sleepScheduleEnabled = !sleepScheduleEnabled
            prefs.edit().putBoolean("sleep_schedule_enabled", sleepScheduleEnabled).apply()
            sendPetAction(if (sleepScheduleEnabled) PetOverlayService.ACTION_REFRESH_SLEEP else PetOverlayService.ACTION_DISABLE_SLEEP)
            status.text = if (sleepScheduleEnabled) "Horario de sueño activado." else "Horario de sueño desactivado."
            showPage("settings")
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "El horario viene activado. Puedes apagarlo cuando quieras."
            textSize = 12f
            setTextColor(muted)
        }, matchWrap())
        addSection(content, "PERMISOS DEL SISTEMA")
        content.addView(actionButton("Permitir mostrar sobre otras aplicaciones") { openOverlayPermission() }, matchWrap())
        content.addView(actionButton("Permitir instalar actualizaciones") { openInstallPermission() }, matchWrap())
        content.addView(actionButton("Ver avisos publicados en GitHub") { showPage("notifications") }, matchWrap())
        content.addView(actionButton("Ajustes de notificaciones del teléfono") { openNotificationSettings() }, matchWrap())
        content.addView(actionButton("Activar reconocimiento local de pantalla") { openPetAccessibilitySettings() }, matchWrap())
        content.addView(TextView(this).apply {
            text = "Opcional: permite que la mascota detecte etiquetas y campos accesibles de la pantalla. El análisis se realiza en el teléfono y no envía el contenido a GitHub."
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(8), dp(3), dp(8), dp(8))
        }, matchWrap())
        content.addView(actionButton("Comprobar permisos") {
            status.text = "Sobre otras apps: " + if (Settings.canDrawOverlays(this)) "permitido" else "pendiente"
            if (Build.VERSION.SDK_INT >= 26) status.append(" · Instalar APK: " + if (packageManager.canRequestPackageInstalls()) "permitido" else "pendiente")
        }, matchWrap())
        addSection(content, "MASCOTA FLOTANTE")
        content.addView(actionButton("Activar mascota flotante") { enablePetOverlay() }, matchWrap())
        content.addView(actionButton("Desactivar mascota flotante") {
            prefs.edit().putBoolean("overlay_enabled", false).apply()
            stopService(Intent(this, PetOverlayService::class.java))
            status.text = "Mascota flotante desactivada."
        }, matchWrap())
        addSection(content, "ACTUALIZACIONES")
        content.addView(actionButton("Buscar y descargar actualización") {
            AppUpdater.check(this, status, silentIfCurrent = false)
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "ADO Pets buscará el APK oficial y abrirá el instalador de Android cuando haya una versión nueva."
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(8), dp(5), dp(8), dp(12))
        }, matchWrap())
    }

    private fun addCredit(parent: LinearLayout, heading: String, detail: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackgroundColor(panel)
        }
        card.addView(TextView(this).apply { text = heading; textSize = 12f; setTextColor(purple) })
        card.addView(TextView(this).apply { text = detail; textSize = 14f; setTextColor(Color.WHITE) })
        parent.addView(card, matchWrap())
    }

    private fun requestNotificationPermissionOrPostNotice() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 401)
        } else {
            postFirstPermissionNotification()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 401 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) postFirstPermissionNotification()
    }

    private fun postFirstPermissionNotification() {
        if (prefs.getBoolean("permission_notice_shown", false)) return
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channel = "adopets_permissions"
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel(channel, "Configuración de ADO Pets", NotificationManager.IMPORTANCE_DEFAULT)
        )
        fun pending(intent: Intent, code: Int) = PendingIntent.getActivity(
            this, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val overlayIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
        val installIntent = if (Build.VERSION.SDK_INT >= 26)
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
        else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channel) else Notification.Builder(this)
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Termina de configurar ADO Pets")
            .setContentText("Activa los permisos para mostrar tu mascota e instalar sus actualizaciones.")
            .setAutoCancel(true)
            .addAction(android.R.drawable.ic_menu_view, "Ver sobre otras apps", pending(overlayIntent, 402))
            .addAction(android.R.drawable.stat_sys_download_done, "Instalar APK", pending(installIntent, 403))
            .build()
        manager.notify(404, notification)
        prefs.edit().putBoolean("permission_notice_shown", true).apply()
    }

    private fun handlePermissionIntent(intent: Intent?) {
        when (intent?.getStringExtra("open_permission")) {
            "overlay" -> openOverlayPermission()
            "install" -> openInstallPermission()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePermissionIntent(intent)
    }

    private fun openOverlayPermission() {
        if (Settings.canDrawOverlays(this)) {
            status.text = "El permiso para mostrar sobre otras aplicaciones ya está activado."
            return
        }
        pendingOverlayPermission = true
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun openInstallPermission() {
        if (Build.VERSION.SDK_INT >= 26 && packageManager.canRequestPackageInstalls()) {
            status.text = "El permiso para instalar actualizaciones ya está activado."
            return
        }
        if (Build.VERSION.SDK_INT >= 26) {
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
        } else {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
    }

    private fun openPetAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        runCatching { startActivity(intent) }.onFailure {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
    }

    override fun onResume() {
        super.onResume()
        prefs.edit().putBoolean("app_foreground", true).apply()
        if (pendingOverlayPermission && Settings.canDrawOverlays(this)) {
            pendingOverlayPermission = false
            prefs.edit().putBoolean("overlay_enabled", true).apply()
            status.text = "Permiso concedido. La mascota aparecerá al salir de ADO Pets."
        }
        if (prefs.getBoolean("overlay_enabled", false) && Settings.canDrawOverlays(this)) {
            val serviceIntent = Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_HIDE_OVERLAY)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent) else startService(serviceIntent)
        } else {
            stopService(Intent(this, PetOverlayService::class.java))
        }
    }

    override fun onPause() {
        super.onPause()
        prefs.edit().putBoolean("app_foreground", false).apply()
        if (prefs.getBoolean("overlay_enabled", false) && Settings.canDrawOverlays(this)) {
            val serviceIntent = Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_SHOW_OVERLAY)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent) else startService(serviceIntent)
        }
    }

    private fun choosePet(type: String) {
        selectedPet = type
        saveSettings()
        status.text = "Mascota seleccionada: " + mapOf("cat" to "Gatito", "dog" to "Perrito", "dragon" to "Dragón", "hamster" to "Hámster")[type].orEmpty()
        showPage("pets")
    }

    private fun defaultPetName() = when (selectedPet) {
        "dog" -> "Toby"
        "dragon" -> "Draco"
        "hamster" -> "Nuez"
        else -> "Michi"
    }

    private fun care(kind: String) {
        if (!prefs.getBoolean("overlay_enabled", false)) {
            PetNeedsManager.act(this, kind)
            status.text = "Necesidad actualizada. Activa la mascota flotante para ver su reacción."
            return
        }
        val serviceIntent = Intent(this, PetOverlayService::class.java)
            .setAction(PetOverlayService.ACTION_CARE).putExtra("care", kind)
        runCatching { if (Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent) else startService(serviceIntent) }
        status.text = when (kind) {
            "food" -> "Le has dado comida."
            "water" -> "Le has dado agua."
            "play" -> "¡Hora de jugar!"
            "groom" -> "Tu mascota está aseándose."
            else -> "Tu mascota recibió una caricia."
        }
    }

    private fun sendPetAction(action: String) {
        if (!prefs.getBoolean("overlay_enabled", false) || !Settings.canDrawOverlays(this)) {
            status.text = "Activa primero la mascota flotante."
            return
        }
        val serviceIntent = Intent(this, PetOverlayService::class.java).setAction(action)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent) else startService(serviceIntent)
    }

    private fun saveSettings() {
        prefs.edit().putString("pet", selectedPet)
            .putInt("size", selectedSize).putInt("speed", selectedSpeed)
            .putBoolean("sound_enabled", soundEnabled)
            .putBoolean("gravity_enabled", gravityEnabled).apply()
        preview?.petType = selectedPet
        preview?.speed = selectedSpeed
        preview?.dragonSkin = prefs.getString("dragon_skin", "classic") ?: "classic"
    }

    private fun enablePetOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            openOverlayPermission()
            status.text = "Autoriza ADO Pets; al volver se activará automáticamente."
            return
        }
        saveSettings()
        prefs.edit().putBoolean("overlay_enabled", true).apply()
        val serviceIntent = Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_HIDE_OVERLAY)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent) else startService(serviceIntent)
        status.text = "¡Mascota flotante activada! Aparecerá al salir de la aplicación."
    }

    private fun discoverPets() {
        status.text = "Buscando mascotas ADO Pets en tu Wi-Fi…"
        PetVisitManager.discover(this) { device ->
            runOnUiThread {
                android.app.AlertDialog.Builder(this)
                    .setTitle("¡Mascota encontrada!")
                    .setMessage(device.name + " tiene una mascota (" + device.pet + "). ¿Quieres invitarla?")
                    .setPositiveButton("Enviar invitación") { _, _ ->
                        PetVisitManager.invite(device)
                        status.text = "Invitación enviada. Esperando respuesta…"
                    }
                    .setNegativeButton("Ahora no", null)
                    .show()
            }
        }
    }

    private fun addSection(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(purple)
            setPadding(dp(4), dp(15), dp(4), dp(7))
        }, matchWrap())
    }

    private fun horizontalRow() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }

    private fun actionButton(label: String, description: String = label, action: () -> Unit) = Button(this).apply {
        text = label
        contentDescription = description
        textSize = 12f
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundColor(panel)
        setPadding(dp(5), dp(4), dp(5), dp(4))
        setOnClickListener { action() }
    }

    private fun weighted() = LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(3), 0, dp(3)) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        discovery?.let { runCatching { nsd?.stopServiceDiscovery(it) } }
        super.onDestroy()
    }
}