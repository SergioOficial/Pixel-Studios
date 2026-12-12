package com.sergiodev.adopets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class VisitDecisionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        PetVisitManager.respond(id, intent.getBooleanExtra("accept", false))
    }
}
