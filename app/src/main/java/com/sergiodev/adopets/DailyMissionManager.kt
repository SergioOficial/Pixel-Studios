package com.sergiodev.adopets

import android.content.Context
import java.time.LocalDate

/**
 * Progreso diario local. Las recompensas desbloqueadas se conservan entre días.
 * El aspecto azul solo se entrega mediante la misión especial del evento neón.
 */
object DailyMissionManager {
    private const val PREFS = "adopets_settings"
    private const val DATE_KEY = "daily_missions_date"
    private const val EVENT_ACTIVE_KEY = "neon_event_active"

    data class Mission(val id: String, val title: String, val current: Int, val target: Int) {
        val complete: Boolean get() = current >= target
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized
    fun refreshDay(context: Context) {
        val p = prefs(context)
        val today = LocalDate.now().toString()
        if (p.getString(DATE_KEY, "") != today) {
            p.edit()
                .putString(DATE_KEY, today)
                .putInt("daily_explore", 0)
                .putInt("daily_play", 0)
                .putInt("daily_care", 0)
                .putInt("daily_event_feed", 0)
                .apply()
        }
        evaluateRewards(context)
    }

    fun record(context: Context, action: String, amount: Int = 1) {
        refreshDay(context)
        val key = when (action) {
            "explore" -> "daily_explore"
            "play" -> "daily_play"
            "care" -> "daily_care"
            "feed" -> "daily_event_feed"
            else -> return
        }
        val p = prefs(context)
        p.edit().putInt(key, (p.getInt(key, 0) + amount).coerceAtMost(99)).apply()
        evaluateRewards(context)
    }

    fun missions(context: Context): List<Mission> {
        refreshDay(context)
        val p = prefs(context)
        return listOf(
            Mission("explore", "Explora la pantalla 3 veces", p.getInt("daily_explore", 0), 3),
            Mission("play", "Juega con tu mascota 2 veces", p.getInt("daily_play", 0), 2),
            Mission("care", "Cuida a tu mascota 3 veces", p.getInt("daily_care", 0), 3),
            Mission("event_feed", "Misión del evento: alimenta al hámster", p.getInt("daily_event_feed", 0), 1)
        )
    }

    fun isUnlocked(context: Context, skin: String): Boolean {
        val p = prefs(context)
        return when (skin) {
            "neon_red" -> p.getBoolean("dragon_skin_neon_red_unlocked", false)
            "neon_blue" -> p.getBoolean("dragon_skin_neon_blue_unlocked", false)
            else -> true
        }
    }

    fun eventActive(context: Context): Boolean =
        prefs(context).getBoolean(EVENT_ACTIVE_KEY, true)

    fun evaluateRewards(context: Context) {
        val p = prefs(context)
        val complete = listOf(
            p.getInt("daily_explore", 0) >= 3,
            p.getInt("daily_play", 0) >= 2,
            p.getInt("daily_care", 0) >= 3
        ).count { it }
        val edit = p.edit()
        if (complete >= 2) edit.putBoolean("dragon_skin_neon_red_unlocked", true)
        // El azul no se compra ni aparece en la tienda: es exclusivo del evento.
        if (eventActive(context) && complete == 3 && p.getInt("daily_event_feed", 0) >= 1) {
            edit.putBoolean("dragon_skin_neon_blue_unlocked", true)
        }
        edit.apply()
    }
}
