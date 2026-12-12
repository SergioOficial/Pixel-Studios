package com.sergiodev.adopets

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager

class PetOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var petView: PixelPetView? = null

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
                .setContentText("Tu mascota te acompaña en la pantalla.")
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
        showPet()
    }

    private fun showPet() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        val pet = prefs.getString("pet", "cat") ?: "cat"
        val size = prefs.getInt("size", 1).coerceIn(0, 2)
        val speed = prefs.getInt("speed", 1).coerceIn(0, 2)
        val dimensions = listOf(76, 104, 140)[size]
        val view = PixelPetView(this).apply {
            petType = pet
            this.speed = speed
            setOnTouchListener(DragTouchListener())
        }
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                   else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            (dimensions * resources.displayMetrics.density).toInt(),
            (dimensions * resources.displayMetrics.density).toInt(),
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 60; y = 160 }
        windowManager?.addView(view, params)
        petView = view
    }

    private inner class DragTouchListener : android.view.View.OnTouchListener {
        private var startX = 0
        private var startY = 0
        private var touchX = 0f
        private var touchY = 0f
        override fun onTouch(v: android.view.View, event: android.view.MotionEvent): Boolean {
            val params = petView?.layoutParams as? WindowManager.LayoutParams ?: return false
            when (event.action) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y
                    touchX = event.rawX; touchY = event.rawY
                    return true
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    windowManager?.updateViewLayout(v, params)
                    return true
                }
            }
            return true
        }
    }

    override fun onDestroy() {
        petView?.let { runCatching { windowManager?.removeView(it) } }
        petView = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
