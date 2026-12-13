package com.sergiodev.adopets

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private var nsd: NsdManager? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private lateinit var status: TextView
    private lateinit var preview: PixelPetView
    private lateinit var prefs: SharedPreferences
    private var selectedPet = "cat"
    private var selectedSize = 1
    private var selectedSpeed = 1
    private var soundEnabled = true
    private var sleepScheduleEnabled = true

    private val purple = Color.rgb(174, 119, 255)
    private val panel = Color.rgb(42, 34, 61)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nsd = getSystemService(NSD_SERVICE) as NsdManager
        prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        selectedPet = prefs.getString("pet", "cat") ?: "cat"
        selectedSize = prefs.getInt("size", 1).coerceIn(0, 2)
        selectedSpeed = prefs.getInt("speed", 1).coerceIn(0, 2)
        soundEnabled = prefs.getBoolean("sound_enabled", true)
        sleepScheduleEnabled = prefs.getBoolean("sleep_schedule_enabled", true)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 28)
            setBackgroundColor(Color.rgb(24, 20, 38))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val title = TextView(this).apply {
            text = "ADO Pets"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Tu pequeño compañero digital"
            textSize = 14f
            setTextColor(0xFFBDB3CA.toInt())
            gravity = Gravity.CENTER
        }
        preview = PixelPetView(this).apply { petType = selectedPet; speed = selectedSpeed }
        status = TextView(this).apply {
            text = "Tu mascota está en casa."
            textSize = 14f
            setTextColor(0xFFE0D7EA.toInt())
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 16)
        }
        content.addView(title, matchWrap())
        content.addView(subtitle, matchWrap())
        content.addView(preview, LinearLayout.LayoutParams(-1, dp(190)))
        content.addView(status, matchWrap())
        addSection(content, "ELIGE TU MASCOTA")
        val pets = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        pets.addView(choiceButton("Gatito", "cat") { choosePet("cat") }, weighted())
        pets.addView(choiceButton("Zorrito", "fox") { choosePet("fox") }, weighted())
        pets.addView(choiceButton("Conejito", "bunny") { choosePet("bunny") }, weighted())
        content.addView(pets, matchWrap())
        addSection(content, "TAMAÑO")
        val sizes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Pequeño", "Mediano", "Grande").forEachIndexed { index, label ->
            sizes.addView(actionButton(label) { selectedSize = index; saveSettings(); status.text = "Tamaño: $label" }, weighted())
        }
        content.addView(sizes, matchWrap())
        addSection(content, "VELOCIDAD DE ANIMACIÓN")
        val speeds = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Tranquila", "Normal", "Rápida").forEachIndexed { index, label ->
            speeds.addView(actionButton(label) {
                selectedSpeed = index
                preview.speed = index
                saveSettings()
                status.text = "Animación: $label"
            }, weighted())
        }
        content.addView(speeds, matchWrap())
        addSection(content, "SONIDO Y FÍSICA")
        content.addView(actionButton(if (soundEnabled) "Sonidos: activados 🔊" else "Sonidos: desactivados 🔇") {
            soundEnabled = !soundEnabled
            prefs.edit().putBoolean("sound_enabled", soundEnabled).apply()
            status.text = if (soundEnabled) "Sonidos activados." else "Sonidos desactivados."
            recreate()
        }, matchWrap())
        val physicsNote = TextView(this).apply {
            text = "La mascota cae por gravedad, aterriza con un pequeño rebote y puede dar saltitos al jugar. Al dormir se queda quietecita en el suelo."
            textSize = 12f
            setTextColor(0xFFAAA0B8.toInt())
            setPadding(8, 4, 8, 10)
        }
        content.addView(physicsNote, matchWrap())
        addSection(content, "HORARIO DE SUEÑO")
        val sleepScheduleButton = actionButton(
            if (sleepScheduleEnabled) "Horario de sueño: ACTIVADO · 22:00–07:00 🌙"
            else "Horario de sueño: DESACTIVADO"
        ) {
            sleepScheduleEnabled = !sleepScheduleEnabled
            prefs.edit().putBoolean("sleep_schedule_enabled", sleepScheduleEnabled).apply()
            val action = if (sleepScheduleEnabled) PetOverlayService.ACTION_REFRESH_SLEEP else PetOverlayService.ACTION_DISABLE_SLEEP
            if (Settings.canDrawOverlays(this)) {
                startForegroundService(Intent(this, PetOverlayService::class.java).setAction(action))
            }
            status.text = if (sleepScheduleEnabled) "Horario activado: tu mascota dormirá de 22:00 a 07:00." else "Horario desactivado: tu mascota ya no dormirá automáticamente por la hora."
            recreate()
        }
        content.addView(sleepScheduleButton, matchWrap())
        content.addView(actionButton("Dormir ahora 😴") {
            if (Settings.canDrawOverlays(this)) {
                startForegroundService(Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_SLEEP_NOW))
                status.text = "Tu mascota se ha ido a dormir. Puedes despertarla manualmente."
            } else status.text = "Activa primero la mascota flotante."
        }, matchWrap())
        content.addView(actionButton("Despertar mascota ☀️") {
            if (Settings.canDrawOverlays(this)) {
                startForegroundService(Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_WAKE_NOW))
                status.text = "¡Tu mascota ha despertado!"
            } else status.text = "Activa primero la mascota flotante."
        }, matchWrap())
        val sleepNote = TextView(this).apply {
            text = "Por defecto está activado: duerme de 22:00 a 07:00 según la hora del teléfono. Puedes apagar el horario sin quitar la opción de dormir manualmente."
            textSize = 12f
            setTextColor(0xFFAAA0B8.toInt())
            setPadding(8, 4, 8, 10)
        }
        content.addView(sleepNote, matchWrap())
        addSection(content, "TU MASCOTA EN ANDROID")
        content.addView(actionButton("Mostrar mascota sobre otras apps") { enablePetOverlay() }, matchWrap())
        content.addView(actionButton("Ocultar mascota flotante") {
            stopService(Intent(this, PetOverlayService::class.java))
            status.text = "Mascota flotante oculta."
        }, matchWrap())
        addSection(content, "MASCOTAS CERCANAS")
        content.addView(actionButton("Buscar dispositivos en mi Wi-Fi") { discoverPets() }, matchWrap())
        content.addView(actionButton("Detener búsqueda") {
            discovery?.let { runCatching { nsd?.stopServiceDiscovery(it) } }
            discovery = null
            status.text = "Búsqueda detenida."
        }, matchWrap())
        content.addView(actionButton("Dormir juntos 😴") { PetVisitManager.setAction("SLEEP"); status.text = "Las mascotas están descansando juntas." }, matchWrap())
        content.addView(actionButton("Saludarse 💕") { PetVisitManager.setAction("GREET"); status.text = "¡Las mascotas se están saludando!" }, matchWrap())
        content.addView(actionButton("Terminar visita y volver a casa") { PetVisitManager.endVisit(); status.text = "La visita terminó." }, matchWrap())
        val note = TextView(this).apply {
            text = "Encuentra mascotas en la misma Wi-Fi. Al recibir una invitación puedes aceptar ✓ o rechazar ✕ desde la notificación."
            textSize = 12f
            setTextColor(0xFFAAA0B8.toInt())
            gravity = Gravity.CENTER
            setPadding(12, 18, 12, 12)
        }
        content.addView(note, matchWrap())
        addSection(content, "ACTUALIZACIONES")
        content.addView(actionButton("Buscar / descargar e instalar") {
            AppUpdater.check(this, status, silentIfCurrent = false)
        }, matchWrap())
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
        PetVisitManager.start(this) { message -> if (::status.isInitialized) status.text = message }
        // Comprueba automáticamente si existe una versión más reciente al abrir la app.
        AppUpdater.check(this, status)
    }

    private fun choosePet(type: String) {
        selectedPet = type
        preview.petType = type
        saveSettings()
        status.text = "Mascota seleccionada: " + when (type) { "fox" -> "Zorrito"; "bunny" -> "Conejito"; else -> "Gatito" }
    }

    private fun saveSettings() {
        prefs.edit().putString("pet", selectedPet).putInt("size", selectedSize).putInt("speed", selectedSpeed).putBoolean("sound_enabled", soundEnabled).apply()
    }

    private fun enablePetOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            status.text = "Autoriza ADO Pets y vuelve a pulsar el botón."
            return
        }
        saveSettings()
        startForegroundService(Intent(this, PetOverlayService::class.java))
        status.text = "¡Tu mascota está paseando por la pantalla!"
    }

    private fun discoverPets() {
        status.text = "Buscando mascotas ADO Pets en tu Wi-Fi…"
        PetVisitManager.discover(this) { device ->
            runOnUiThread {
                android.app.AlertDialog.Builder(this)
                    .setTitle("¡Mascota encontrada!")
                    .setMessage(device.name + " está cerca. ¿Quieres invitarla a tu pantalla para jugar?")
                    .setPositiveButton("Enviar invitación") { _, _ ->
                        PetVisitManager.invite(device)
                        status.text = "Invitación enviada a " + device.name + ". Esperando ✓ o ✕…"
                    }
                    .setNegativeButton("Ahora no", null)
                    .show()
            }
        }
    }

    private fun addSection(parent: LinearLayout, text: String) {
        parent.addView(TextView(this).apply {
            this.text = text
            textSize = 12f
            setTextColor(purple)
            setPadding(4, 18, 4, 8)
        }, matchWrap())
    }

    private fun choiceButton(label: String, type: String, action: () -> Unit) =
        actionButton(label, action).apply { setTextColor(if (selectedPet == type) Color.WHITE else 0xFFD8CDE5.toInt()) }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 12f
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundColor(panel)
        setOnClickListener { action() }
    }

    private fun weighted() = LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(3, 3, 3, 3) }
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 3, 0, 3) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        discovery?.let { runCatching { nsd?.stopServiceDiscovery(it) } }
        super.onDestroy()
    }
}
