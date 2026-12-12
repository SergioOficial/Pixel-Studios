package com.sergiodev.adopets

import android.app.Activity
import android.content.Intent
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color

class MainActivity : Activity() {
    private var nsd: NsdManager? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nsd = getSystemService(NSD_SERVICE) as NsdManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
            setBackgroundColor(Color.rgb(24, 20, 38))
        }
        val title = TextView(this).apply {
            text = "ADO Pets 🐾"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val pet = TextView(this).apply {
            text = "ฅ^•ﻌ•^ฅ"
            textSize = 66f
            setTextColor(Color.rgb(213, 175, 255))
            gravity = Gravity.CENTER
            contentDescription = "Tu mascota virtual"
        }
        status = TextView(this).apply {
            text = "Tu mascota está en casa."
            textSize = 16f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        val overlay = Button(this).apply {
            text = "Mostrar mascota sobre otras apps"
            setOnClickListener { enablePetOverlay() }
        }
        val network = Button(this).apply {
            text = "Buscar dispositivos en mi Wi-Fi"
            setOnClickListener { discoverPets() }
        }
        val stop = Button(this).apply {
            text = "Ocultar mascota flotante"
            setOnClickListener { stopService(Intent(this@MainActivity, PetOverlayService::class.java)) }
        }
        root.addView(title)
        root.addView(pet, LinearLayout.LayoutParams(-1, 0, 2f))
        root.addView(status)
        root.addView(overlay)
        root.addView(network)
        root.addView(stop)
        setContentView(root)
        pet.animate().translationYBy(-18f).setDuration(900).withEndAction {
            pet.animate().translationYBy(18f).setDuration(900).start()
        }.start()
    }

    private fun enablePetOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            status.text = "Autoriza ADO Pets y vuelve a pulsar el botón."
            return
        }
        startForegroundService(Intent(this, PetOverlayService::class.java))
        status.text = "¡Tu mascota está paseando por la pantalla!"
    }

    private fun discoverPets() {
        if (discovery != null) return
        status.text = "Buscando otros ADO Pets en la red local…"
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) { status.text = "Buscando ADO Pets por Wi-Fi…" }
            override fun onServiceFound(info: NsdServiceInfo) {
                runOnUiThread { status.text = "Dispositivo encontrado: ${info.serviceName}" }
            }
            override fun onServiceLost(info: NsdServiceInfo) {
                runOnUiThread { status.text = "Dispositivo desconectado: ${info.serviceName}" }
            }
            override fun onDiscoveryStopped(type: String) { discovery = null }
            override fun onStartDiscoveryFailed(type: String, errorCode: Int) {
                discovery = null
                status.text = "No se pudo iniciar la búsqueda (código $errorCode)."
            }
            override fun onStopDiscoveryFailed(type: String, errorCode: Int) { discovery = null }
        }
        discovery = listener
        nsd?.discoverServices("_adopets._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
    }

    override fun onDestroy() {
        discovery?.let { runCatching { nsd?.stopServiceDiscovery(it) } }
        super.onDestroy()
    }
}
