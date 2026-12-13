package com.sergiodev.adopets

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.content.SharedPreferences
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private var nsd: NsdManager? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private lateinit var status: TextView
    private lateinit var preview: PixelPetView
    private lateinit var prefs: SharedPreferences
    private lateinit var petNameInput: EditText
    private lateinit var careSummary: TextView
    private lateinit var sleepLabel: TextView
    private val uiHandler = Handler(Looper.getMainLooper())
    private var selectedPet = "cat"
    private var selectedSkin = "natural"
    private var selectedSize = 1
    private var selectedSpeed = 1
    private var soundEnabled = true
    private var gravityEnabled = false
    private var sleepScheduleEnabled = true
    private var sleepStart = "22:00"
    private var sleepEnd = "07:00"
    private val purple = Color.rgb(190, 135, 255)
    private val panel = Color.rgb(48, 39, 66)
    private val formatter = DateTimeFormatter.ofPattern("HH:mm")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nsd = getSystemService(NSD_SERVICE) as NsdManager
        prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        selectedPet = prefs.getString("pet", "cat") ?: "cat"
        selectedSkin = prefs.getString("pet_skin", "natural") ?: "natural"
        selectedSize = prefs.getInt("size", 1).coerceIn(0, 2)
        selectedSpeed = prefs.getInt("speed", 1).coerceIn(0, 2)
        soundEnabled = prefs.getBoolean("sound_enabled", true)
        gravityEnabled = prefs.getBoolean("gravity_enabled", false)
        sleepScheduleEnabled = prefs.getBoolean("sleep_schedule_enabled", true)
        sleepStart = prefs.getString("sleep_start", "22:00") ?: "22:00"
        sleepEnd = prefs.getString("sleep_end", "07:00") ?: "07:00"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(18))
            setBackgroundColor(Color.rgb(23, 19, 36))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        content.addView(TextView(this).apply {
            text = "ADO Pets"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "Tu compañero tiene su propia vida"
            textSize = 14f
            setTextColor(0xFFBDB3CA.toInt())
            gravity = Gravity.CENTER
        }, matchWrap())

        preview = PixelPetView(this).apply {
            petType = selectedPet
            skin = selectedSkin
            speed = selectedSpeed
        }
        content.addView(preview, LinearLayout.LayoutParams(-1, dp(190)))
        sleepLabel = TextView(this).apply {
            text = "🏠  Está descansando en su casita"
            textSize = 13f
            setTextColor(0xFFE8D8FF.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(5), dp(8), dp(5))
            visibility = View.GONE
        }
        content.addView(sleepLabel, matchWrap())
        status = TextView(this).apply {
            text = "¡Hola! Tu mascota te estaba esperando."
            textSize = 14f
            setTextColor(0xFFE0D7EA.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(12))
        }
        content.addView(status, matchWrap())

        addSection(content, "MI MASCOTA")
        petNameInput = EditText(this).apply {
            setSingleLine(true)
            setText(prefs.getString("pet_name", "Michi"))
            hint = "Nombre de tu mascota"
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(0xFFAAA0B8.toInt())
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundColor(panel)
        }
        content.addView(petNameInput, matchWrap())
        content.addView(actionButton("Guardar nombre") {
            val name = petNameInput.text.toString().trim().take(18).ifBlank { "Michi" }
            prefs.edit().putString("pet_name", name).apply()
            status.text = "¡Ahora me llamo $name! 💜"
            notifyOverlaySettingsChanged()
        }, matchWrap())

        val pets = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        pets.addView(choiceButton("Gato", "cat") { choosePet("cat") }, weighted())
        pets.addView(choiceButton("Zorro", "fox") { choosePet("fox") }, weighted())
        pets.addView(choiceButton("Conejo", "bunny") { choosePet("bunny") }, weighted())
        content.addView(pets, matchWrap())
        addSection(content, "DISEÑO DE PELAJE")
        val skins = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Natural" to "natural", "Negro" to "black", "Crema / gris" to "cream").forEach { (label, skin) ->
            skins.addView(actionButton(label) {
                selectedSkin = skin
                preview.skin = skin
                prefs.edit().putString("pet_skin", skin).apply()
                notifyOverlaySettingsChanged()
                status.text = "Diseño actualizado."
            }, weighted())
        }
        content.addView(skins, matchWrap())

        addSection(content, "CUIDADOS")
        careSummary = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFFE5DCEF.toInt())
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setBackgroundColor(0xFF302741.toInt())
        }
        content.addView(careSummary, matchWrap())
        refreshCareSummary()
        val careRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        careRow.addView(actionButton("🍓 Alimentar") { care("hunger", 24, "¡Ñam! Gracias por la comida.") }, weighted())
        careRow.addView(actionButton("🧶 Jugar") { care("fun", 22, "¡Eso estuvo genial! Necesito descansar un poco.") }, weighted())
        content.addView(careRow, matchWrap())
        val careRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        careRow2.addView(actionButton("💗 Acariciar") { care("fun", 10, "¡Me encanta que me acaricies!") }, weighted())
        careRow2.addView(actionButton("🛁 Asear") { prefs.edit().putInt("clean", 100).apply(); refreshCareSummary(); status.text = "¡Ya estoy limpio y feliz!" }, weighted())
        content.addView(careRow2, matchWrap())
        content.addView(actionButton("😴 Descansar en mi casita") {
            prefs.edit().putBoolean("manual_sleep", true).apply()
            updatePreviewSleepState()
            sendControl("SLEEP")
            status.text = "Tu mascota se fue a dormir en su casita."
        }, matchWrap())
        content.addView(actionButton("☀️ Despertar") {
            prefs.edit().putBoolean("manual_sleep", false).apply()
            updatePreviewSleepState()
            sendControl("WAKE")
            status.text = "¡Tu mascota ha despertado!"
        }, matchWrap())

        addSection(content, "MOVIMIENTO Y PANTALLA")
        content.addView(actionButton(if (gravityEnabled) "Gravedad: ACTIVADA" else "Gravedad: DESACTIVADA (modo caminante)") {
            gravityEnabled = !gravityEnabled
            prefs.edit().putBoolean("gravity_enabled", gravityEnabled).apply()
            notifyOverlaySettingsChanged()
            status.text = if (gravityEnabled) "La gravedad está activada." else "Modo caminante: gravedad apagada."
            recreate()
        }, matchWrap())
        content.addView(TextView(this).apply {
            text = "Sin gravedad, caminará por zonas libres de la pantalla y evitará la franja inferior donde suele aparecer el teclado. Con gravedad, podrá caer, aterrizar y saltar."
            textSize = 12f
            setTextColor(0xFFAAA0B8.toInt())
            setPadding(dp(6), dp(4), dp(6), dp(8))
        }, matchWrap())
        val sizes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Pequeña", "Mediana", "Grande").forEachIndexed { index, label ->
            sizes.addView(actionButton(label) { selectedSize = index; saveSettings(); notifyOverlaySettingsChanged(); status.text = "Tamaño: $label" }, weighted())
        }
        content.addView(sizes, matchWrap())
        val speeds = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Tranquila", "Normal", "Rápida").forEachIndexed { index, label ->
            speeds.addView(actionButton(label) {
                selectedSpeed = index
                preview.speed = index
                saveSettings()
                notifyOverlaySettingsChanged()
                status.text = "Movimiento: $label"
            }, weighted())
        }
        content.addView(speeds, matchWrap())

        addSection(content, "HORARIO DE SUEÑO")
        content.addView(actionButton(if (sleepScheduleEnabled) "Horario automático: ACTIVADO" else "Horario automático: DESACTIVADO") {
            sleepScheduleEnabled = !sleepScheduleEnabled
            prefs.edit().putBoolean("sleep_schedule_enabled", sleepScheduleEnabled).apply()
            notifyOverlaySettingsChanged()
            status.text = "Horario automático actualizado."
            recreate()
        }, matchWrap())
        content.addView(actionButton("Hora de dormir: $sleepStart") { chooseTime(true) }, matchWrap())
        content.addView(actionButton("Hora de despertar: $sleepEnd") { chooseTime(false) }, matchWrap())
        content.addView(TextView(this).apply {
            text = "Horario inicial: 10:00 p. m. a 7:00 a. m. Durante ese tiempo duerme en su casita, no camina ni reproduce sonidos."
            textSize = 12f
            setTextColor(0xFFAAA0B8.toInt())
            setPadding(dp(6), dp(4), dp(6), dp(8))
        }, matchWrap())

        addSection(content, "SONIDOS")
        content.addView(actionButton(if (soundEnabled) "Sonidos: ACTIVADOS 🔊" else "Sonidos: DESACTIVADOS 🔇") {
            soundEnabled = !soundEnabled
            prefs.edit().putBoolean("sound_enabled", soundEnabled).apply()
            notifyOverlaySettingsChanged()
            status.text = if (soundEnabled) "Sonidos activados." else "Sonidos desactivados."
            recreate()
        }, matchWrap())

        addSection(content, "MASCOTA FLOTANTE")
        content.addView(actionButton("Mostrar mascota sobre otras apps") { enablePetOverlay() }, matchWrap())
        content.addView(actionButton("Ocultar mascota flotante") {
            prefs.edit().putBoolean("overlay_enabled", false).apply()
            stopService(Intent(this, PetOverlayService::class.java))
            status.text = "Mascota flotante desactivada."
        }, matchWrap())

        addSection(content, "VISITAS POR WI-FI")
        content.addView(actionButton("Buscar mascotas cercanas") { discoverPets() }, matchWrap())
        content.addView(actionButton("Detener búsqueda") {
            discovery?.let { runCatching { nsd?.stopServiceDiscovery(it) } }
            discovery = null
            status.text = "Búsqueda detenida."
        }, matchWrap())
        content.addView(actionButton("Saludarse 💕") { PetVisitManager.setAction("GREET"); status.text = "¡Las mascotas se saludan!" }, matchWrap())
        content.addView(actionButton("Jugar juntos 🎾") { PetVisitManager.setAction("PLAY"); status.text = "¡A jugar juntos!" }, matchWrap())
        content.addView(actionButton("Terminar visita") { PetVisitManager.endVisit(); status.text = "La visita terminó." }, matchWrap())
        content.addView(TextView(this).apply {
            text = "La visita requiere que ambos teléfonos estén en la misma red Wi-Fi y acepten la invitación. La salida visual de un teléfono y entrada en el otro todavía necesita una animación de transferencia sincronizada."
            textSize = 12f
            setTextColor(0xFFAAA0B8.toInt())
            setPadding(dp(6), dp(6), dp(6), dp(12))
        }, matchWrap())

        addSection(content, "ACTUALIZACIONES")
        content.addView(actionButton("Buscar actualizaciones") { AppUpdater.check(this, status, silentIfCurrent = false) }, matchWrap())
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
        PetVisitManager.start(this) { message -> if (::status.isInitialized) status.text = message }
        AppUpdater.check(this, status)
    }

    private fun care(key: String, amount: Int, message: String) {
        val current = prefs.getInt(key, if (key == "hunger") 62 else 55)
        prefs.edit().putInt(key, (current + amount).coerceAtMost(100))
            .putInt("energy", (prefs.getInt("energy", 78) - if (key == "fun") 10 else 0).coerceAtLeast(0)).apply()
        refreshCareSummary()
        status.text = message
        sendControl(if (key == "fun") "PLAY" else "PET")
    }

    private fun refreshCareSummary() {
        if (!::careSummary.isInitialized) return
        careSummary.text = "🍓 Hambre: ${prefs.getInt("hunger", 62)}%     💗 Ánimo: ${prefs.getInt("fun", 55)}%\n" +
            "✨ Limpieza: ${prefs.getInt("clean", 85)}%     ⚡ Energía: ${prefs.getInt("energy", 78)}%"
    }

    private fun chooseTime(start: Boolean) {
        val value = if (start) sleepStart else sleepEnd
        val parts = value.split(":")
        TimePickerDialog(this, { _, hour, minute ->
            val formatted = String.format("%02d:%02d", hour, minute)
            if (start) sleepStart = formatted else sleepEnd = formatted
            prefs.edit().putString(if (start) "sleep_start" else "sleep_end", formatted).apply()
            notifyOverlaySettingsChanged()
            updatePreviewSleepState()
            status.text = "Horario de sueño actualizado."
            recreate()
        }, parts[0].toInt(), parts[1].toInt(), true).show()
    }

    private fun choosePet(type: String) {
        selectedPet = type
        preview.petType = type
        saveSettings()
        notifyOverlaySettingsChanged()
        status.text = "Mascota seleccionada: " + when (type) { "fox" -> "Zorrito"; "bunny" -> "Conejito"; else -> "Gatito" }
    }

    private fun saveSettings() {
        prefs.edit().putString("pet", selectedPet).putString("pet_skin", selectedSkin).putInt("size", selectedSize)
            .putInt("speed", selectedSpeed).putBoolean("sound_enabled", soundEnabled)
            .putBoolean("gravity_enabled", gravityEnabled).apply()
    }

    private fun notifyOverlaySettingsChanged() {
        sendBroadcast(Intent(PetOverlayService.ACTION_SETTINGS).setPackage(packageName))
    }

    private fun sendControl(command: String) {
        sendBroadcast(Intent(PetOverlayService.ACTION_CONTROL).setPackage(packageName).putExtra("command", command))
    }

    private fun enablePetOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            status.text = "Autoriza ADO Pets y vuelve a pulsar el botón."
            return
        }
        saveSettings()
        prefs.edit().putBoolean("overlay_enabled", true).apply()
        startForegroundService(Intent(this, PetOverlayService::class.java).putExtra("app_visible", true))
        status.text = "¡Tu mascota está lista para pasear por la pantalla!"
    }

    private fun discoverPets() {
        status.text = "Buscando mascotas ADO Pets en tu Wi-Fi…"
        PetVisitManager.discover(this) { device ->
            runOnUiThread {
                android.app.AlertDialog.Builder(this)
                    .setTitle("¡Mascota encontrada!")
                    .setMessage(device.name + " está cerca. ¿Quieres invitarla a tu pantalla?")
                    .setPositiveButton("Enviar invitación") { _, _ ->
                        PetVisitManager.invite(device)
                        status.text = "Invitación enviada a " + device.name + "."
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
            setPadding(dp(4), dp(18), dp(4), dp(8))
        }, matchWrap())
    }

    private fun choiceButton(label: String, type: String, action: () -> Unit) =
        actionButton(label, action).apply {
            setTextColor(if (selectedPet == type) Color.WHITE else 0xFFD8CDE5.toInt())
        }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 12f
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundColor(panel)
        setOnClickListener { action() }
    }

    private fun weighted() = LinearLayout.LayoutParams(0, dp(52), 1f).apply {
        setMargins(dp(3), dp(3), dp(3), dp(3))
    }
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2).apply {
        setMargins(0, dp(3), 0, dp(3))
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private val scheduleTicker = object : Runnable {
        override fun run() {
            updatePreviewSleepState()
            uiHandler.postDelayed(this, 30_000L)
        }
    }

    private fun updatePreviewSleepState() {
        if (!::preview.isInitialized || !::sleepLabel.isInitialized) return
        val manual = prefs.getBoolean("manual_sleep", false)
        val scheduled = sleepScheduleEnabled && isWithinSleepWindow()
        val sleeping = manual || scheduled
        preview.mood = if (sleeping) "sleep" else "idle"
        sleepLabel.visibility = if (sleeping) View.VISIBLE else View.GONE
    }

    private fun isWithinSleepWindow(): Boolean {
        return try {
            val now = LocalTime.now()
            val start = LocalTime.parse(sleepStart, formatter)
            val end = LocalTime.parse(sleepEnd, formatter)
            if (start == end) false else if (start.isBefore(end)) !now.isBefore(start) && now.isBefore(end)
            else !now.isBefore(start) || now.isBefore(end)
        } catch (_: Exception) { false }
    }

    override fun onResume() {
        super.onResume()
        updatePreviewSleepState()
        uiHandler.removeCallbacks(scheduleTicker)
        uiHandler.post(scheduleTicker)
        sendBroadcast(Intent(PetOverlayService.ACTION_APP_VISIBILITY).setPackage(packageName).putExtra("visible", true))
    }

    override fun onStop() {
        uiHandler.removeCallbacks(scheduleTicker)
        super.onStop()
        sendBroadcast(Intent(PetOverlayService.ACTION_APP_VISIBILITY).setPackage(packageName).putExtra("visible", false))
    }

    override fun onDestroy() {
        discovery?.let { runCatching { nsd?.stopServiceDiscovery(it) } }
        super.onDestroy()
    }
}
