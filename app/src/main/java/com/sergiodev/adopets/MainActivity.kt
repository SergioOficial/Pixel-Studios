package com.sergiodev.adopets

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.net.nsd.NsdManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private var nsd: NsdManager? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private lateinit var status: TextView
    private lateinit var preview: PixelPetView
    private lateinit var prefs: SharedPreferences
    private lateinit var nameInput: EditText
    private var selectedPet = "cat"
    private var selectedVariant = 0
    private var selectedSize = 1
    private var selectedSpeed = 1
    private var soundEnabled = true
    private var gravityEnabled = false
    private var sleepScheduleEnabled = true
    private val purple = Color.rgb(174, 119, 255)
    private val panel = Color.rgb(42, 34, 61)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nsd = getSystemService(NSD_SERVICE) as NsdManager
        prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        selectedPet = prefs.getString("pet", "cat") ?: "cat"
        selectedVariant = prefs.getInt("pet_variant", 0).coerceIn(0, 2)
        selectedSize = prefs.getInt("size", 1).coerceIn(0, 2)
        selectedSpeed = prefs.getInt("speed", 1).coerceIn(0, 2)
        soundEnabled = prefs.getBoolean("sound_enabled", true)
        gravityEnabled = prefs.getBoolean("gravity_enabled", false)
        sleepScheduleEnabled = prefs.getBoolean("sleep_schedule_enabled", true)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 28)
            setBackgroundColor(Color.rgb(24, 20, 38))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        content.addView(TextView(this).apply {
            text = "ADO Pets"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "Un compañero con cuerpo, personalidad y vida propia"
            textSize = 14f
            setTextColor(0xFFBDB3CA.toInt())
            gravity = Gravity.CENTER
        }, matchWrap())
        preview = PixelPetView(this).apply {
            petType = selectedPet
            variant = selectedVariant
            speed = selectedSpeed
            mood = "walk"
        }
        content.addView(preview, LinearLayout.LayoutParams(-1, dp(210)))
        status = TextView(this).apply {
            text = "Tu mascota está en casa."
            textSize = 14f
            setTextColor(0xFFE0D7EA.toInt())
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 16)
        }
        content.addView(status, matchWrap())

        addSection(content, "NOMBRE Y APARIENCIA")
        nameInput = EditText(this).apply {
            setSingleLine(true)
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(0xFFAAA0B8.toInt())
            hint = "Nombre de tu mascota"
            setText(prefs.getString("pet_name", "Michi"))
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundColor(panel)
        }
        content.addView(nameInput, matchWrap())
        content.addView(actionButton("Guardar nombre") {
            val name = nameInput.text.toString().trim().take(18).ifBlank { "Michi" }
            prefs.edit().putString("pet_name", name).apply()
            status.text = "Tu mascota ahora se llama $name."
        }, matchWrap())

        listOf(
            "Gatito" to "cat", "Zorrito" to "fox", "Conejito" to "bunny",
            "Perrito" to "dog", "Panda" to "panda", "Mapache" to "raccoon",
            "Dragoncito" to "dragon"
        ).chunked(3).forEach { group ->
            val petRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            group.forEach { (label, type) ->
                petRow.addView(choiceButton(label, type) { choosePet(type) }, weighted())
            }
            content.addView(petRow, matchWrap())
        }
        addSection(content, "DISEÑOS")
        val variants = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Clásico", "Alternativo", "Especial").forEachIndexed { index, label ->
            variants.addView(actionButton(label) {
                selectedVariant = index
                preview.variant = index
                prefs.edit().putInt("pet_variant", index).apply()
                status.text = "Diseño $label seleccionado."
            }, weighted())
        }
        content.addView(variants, matchWrap())

        addSection(content, "TAMAÑO Y MOVIMIENTO")
        val sizes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Pequeño", "Mediano", "Grande").forEachIndexed { index, label ->
            sizes.addView(actionButton(label) { selectedSize = index; saveSettings(); status.text = "Tamaño: $label" }, weighted())
        }
        content.addView(sizes, matchWrap())
        val speeds = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Tranquila", "Normal", "Rápida").forEachIndexed { index, label ->
            speeds.addView(actionButton(label) {
                selectedSpeed = index
                preview.speed = index
                saveSettings()
                status.text = "Movimiento: $label"
            }, weighted())
        }
        content.addView(speeds, matchWrap())

        addSection(content, "FÍSICA Y SONIDOS")
        content.addView(actionButton(if (gravityEnabled) "Gravedad: ACTIVADA" else "Gravedad: DESACTIVADA") {
            gravityEnabled = !gravityEnabled
            prefs.edit().putBoolean("gravity_enabled", gravityEnabled).apply()
            status.text = if (gravityEnabled) "Gravedad activada." else "Gravedad desactivada."
            recreate()
        }, matchWrap())
        content.addView(actionButton(if (soundEnabled) "Sonidos: ACTIVADOS 🔊" else "Sonidos: DESACTIVADOS 🔇") {
            soundEnabled = !soundEnabled
            prefs.edit().putBoolean("sound_enabled", soundEnabled).apply()
            status.text = if (soundEnabled) "Sonidos activados." else "Sonidos desactivados."
            recreate()
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "La gravedad controla las caídas y los aterrizajes. Los saltos cortos funcionan también con la gravedad desactivada; el dragoncito puede volar por su cuenta. Los sonidos cambian según la especie y se silencian durante el sueño."
            textSize = 12f
            setTextColor(0xFFAAA0B8.toInt())
            setPadding(8, 4, 8, 10)
        }, matchWrap())

        addSection(content, "CUIDADOS")
        content.addView(actionButton("Dar comida 🍓") { care("food") }, matchWrap())
        content.addView(actionButton("Dar agua 💧") { care("water") }, matchWrap())
        content.addView(actionButton("Jugar 🎾") { care("play") }, matchWrap())
        content.addView(actionButton("Asear y cepillar 🫧") { care("groom") }, matchWrap())
        content.addView(actionButton("Acariciar 💜") { care("pet") }, matchWrap())
        content.addView(actionButton("Dormir ahora 😴") { sendPetAction(PetOverlayService.ACTION_SLEEP_NOW) }, matchWrap())
        content.addView(actionButton("Despertar ☀️") { sendPetAction(PetOverlayService.ACTION_WAKE_NOW) }, matchWrap())

        addSection(content, "HORARIO DE SUEÑO")
        content.addView(actionButton(
            if (sleepScheduleEnabled) "Horario: ACTIVADO · 22:00–07:00 🌙" else "Horario: DESACTIVADO"
        ) {
            sleepScheduleEnabled = !sleepScheduleEnabled
            prefs.edit().putBoolean("sleep_schedule_enabled", sleepScheduleEnabled).apply()
            sendPetAction(if (sleepScheduleEnabled) PetOverlayService.ACTION_REFRESH_SLEEP else PetOverlayService.ACTION_DISABLE_SLEEP)
            status.text = if (sleepScheduleEnabled) "Horario activado: 22:00–07:00." else "Horario desactivado."
            recreate()
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "Por la noche tu mascota se refugia en su casita, se acurruca y permanece quieta y en silencio hasta las 07:00. El horario usa la hora local del teléfono."
            textSize = 12f
            setTextColor(0xFFAAA0B8.toInt())
            setPadding(8, 4, 8, 10)
        }, matchWrap())

        addSection(content, "MASCOTA FLOTANTE")
        content.addView(actionButton("Mostrar mascota sobre otras apps") { enablePetOverlay() }, matchWrap())
        content.addView(actionButton("Ocultar mascota flotante") {
            prefs.edit().putBoolean("overlay_enabled", false).apply()
            stopService(Intent(this, PetOverlayService::class.java))
            status.text = "Mascota flotante desactivada."
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "La mascota se oculta mientras usas ADO Pets y vuelve a aparecer al salir si la dejaste activada. Mantiene una zona libre en la parte inferior para no estorbar al teclado."
            textSize = 12f
            setTextColor(0xFFAAA0B8.toInt())
            setPadding(8, 4, 8, 10)
        }, matchWrap())

        addSection(content, "VISITAS POR WI-FI")
        content.addView(actionButton("Buscar mascotas cercanas") { discoverPets() }, matchWrap())
        content.addView(actionButton("Detener búsqueda") {
            discovery?.let { runCatching { nsd?.stopServiceDiscovery(it) } }
            discovery = null
            status.text = "Búsqueda detenida."
        }, matchWrap())
        content.addView(actionButton("Jugar juntos 🎾") { PetVisitManager.setAction("PLAY"); status.text = "Las mascotas están jugando." }, matchWrap())
        content.addView(actionButton("Dormir juntos 😴") { PetVisitManager.setAction("SLEEP"); status.text = "Las mascotas están descansando juntas." }, matchWrap())
        content.addView(actionButton("Saludarse 💕") { PetVisitManager.setAction("GREET"); status.text = "Las mascotas se están saludando." }, matchWrap())
        content.addView(actionButton("Terminar visita") { PetVisitManager.endVisit(); status.text = "La visita terminó." }, matchWrap())
        content.addView(TextView(this).apply {
            text = "Los dos teléfonos deben estar conectados a la misma red Wi-Fi. Las invitaciones se aceptan o rechazan desde la notificación."
            textSize = 12f
            setTextColor(0xFFAAA0B8.toInt())
            gravity = Gravity.CENTER
            setPadding(12, 12, 12, 12)
        }, matchWrap())

        addSection(content, "ACTUALIZACIONES")
        content.addView(actionButton("Buscar / descargar e instalar") {
            AppUpdater.check(this, status, silentIfCurrent = false)
        }, matchWrap())

        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
        PetVisitManager.start(this) { message -> if (::status.isInitialized) status.text = message }
        AppUpdater.check(this, status)
    }

    override fun onResume() {
        super.onResume()
        prefs.edit().putBoolean("app_foreground", true).apply()
        if (prefs.getBoolean("overlay_enabled", false) && Settings.canDrawOverlays(this)) {
            val intent = Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_HIDE_OVERLAY)
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        } else {
            stopService(Intent(this, PetOverlayService::class.java))
        }
    }

    override fun onPause() {
        super.onPause()
        prefs.edit().putBoolean("app_foreground", false).apply()
        if (prefs.getBoolean("overlay_enabled", false) && Settings.canDrawOverlays(this)) {
            val intent = Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_SHOW_OVERLAY)
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        }
    }

    private fun choosePet(type: String) {
        selectedPet = type
        preview.petType = type
        saveSettings()
        status.text = "Mascota seleccionada: " + mapOf("cat" to "Gatito", "fox" to "Zorrito", "bunny" to "Conejito", "dog" to "Perrito", "panda" to "Panda", "raccoon" to "Mapache", "dragon" to "Dragoncito")[type].orEmpty()
    }

    private fun care(kind: String) {
        if (!prefs.getBoolean("overlay_enabled", false)) {
            status.text = "Activa primero la mascota flotante para atenderla."
            return
        }
        val intent = Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_CARE).putExtra("care", kind)
        runCatching { if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent) }
        status.text = when (kind) {
            "food" -> "Le has dado comida."
            "water" -> "Le has dado agua."
            "play" -> "¡Hora de jugar!"
            "groom" -> "Tu mascota está limpia y arreglada."
            else -> "Tu mascota recibió una caricia."
        }
    }

    private fun sendPetAction(action: String) {
        if (!prefs.getBoolean("overlay_enabled", false) || !Settings.canDrawOverlays(this)) {
            status.text = "Activa primero la mascota flotante."
            return
        }
        val intent = Intent(this, PetOverlayService::class.java).setAction(action)
        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
    }

    private fun saveSettings() {
        prefs.edit().putString("pet", selectedPet).putInt("pet_variant", selectedVariant)
            .putInt("size", selectedSize).putInt("speed", selectedSpeed)
            .putBoolean("sound_enabled", soundEnabled).putBoolean("gravity_enabled", gravityEnabled).apply()
    }

    private fun enablePetOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            status.text = "Autoriza ADO Pets y vuelve a pulsar el botón."
            return
        }
        saveSettings()
        prefs.edit().putBoolean("overlay_enabled", true).apply()
        status.text = "¡Tu mascota aparecerá al salir de ADO Pets!"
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
                        status.text = "Invitación enviada a " + device.name + ". Esperando respuesta…"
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
