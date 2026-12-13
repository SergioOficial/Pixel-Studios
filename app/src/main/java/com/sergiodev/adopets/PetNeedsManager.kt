package com.sergiodev.adopets

import android.content.Context
import kotlin.math.max

data class PetNeeds(
    val food: Int,
    val water: Int,
    val clean: Int,
    val funLevel: Int,
    val energy: Int
)

object PetNeedsManager {
    private const val PREFS = "adopets_needs"
    private const val KEY_TIME = "updated_at"

    fun read(context: Context): PetNeeds {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(KEY_TIME, now).coerceAtMost(now)
        val hours = ((now - last).coerceAtLeast(0L) / 3_600_000.0).coerceAtMost(168.0).toFloat()
        val food = (prefs.getInt("food", 85) - (hours * 3.0f).toInt()).coerceAtLeast(0)
        val water = (prefs.getInt("water", 90) - (hours * 4.0f).toInt()).coerceAtLeast(0)
        val clean = (prefs.getInt("clean", 90) - (hours * 1.4f).toInt()).coerceAtLeast(0)
        val funLevel = (prefs.getInt("fun", 80) - (hours * 1.8f).toInt()).coerceAtLeast(0)
        val energy = (prefs.getInt("energy", 85) - (hours * 2.0f).toInt()).coerceAtLeast(0)
        save(context, PetNeeds(food, water, clean, funLevel, energy), now)
        return PetNeeds(food, water, clean, funLevel, energy)
    }

    fun act(context: Context, action: String): PetNeeds {
        val current = read(context)
        val next = when (action) {
            "food" -> current.copy(food = (current.food + 35).coerceAtMost(100))
            "water" -> current.copy(water = (current.water + 38).coerceAtMost(100))
            "groom" -> current.copy(clean = (current.clean + 48).coerceAtMost(100))
            "play" -> current.copy(funLevel = (current.funLevel + 32).coerceAtMost(100), energy = (current.energy - 15).coerceAtLeast(0))
            "sleep" -> current.copy(energy = (current.energy + 42).coerceAtMost(100))
            "pet" -> current.copy(funLevel = (current.funLevel + 12).coerceAtMost(100))
            else -> current
        }
        save(context, next, System.currentTimeMillis())
        return next
    }

    private fun save(context: Context, needs: PetNeeds, now: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("food", needs.food)
            .putInt("water", needs.water)
            .putInt("clean", needs.clean)
            .putInt("fun", needs.funLevel)
            .putInt("energy", needs.energy)
            .putLong(KEY_TIME, now)
            .apply()
    }
}
