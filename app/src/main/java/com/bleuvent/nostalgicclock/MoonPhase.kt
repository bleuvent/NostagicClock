package com.bleuvent.nostalgicclock

import java.util.Date
import kotlin.math.PI
import kotlin.math.cos

data class MoonState(val name: String, val illuminationPercent: Int)

object MoonPhase {
    private const val SYNODIC_MONTH_DAYS = 29.530588853
    private const val KNOWN_NEW_MOON_JULIAN = 2451550.1

    fun current(date: Date = Date()): MoonState {
        val julianDay = date.time / 86_400_000.0 + 2440587.5
        val age = ((julianDay - KNOWN_NEW_MOON_JULIAN) % SYNODIC_MONTH_DAYS + SYNODIC_MONTH_DAYS) % SYNODIC_MONTH_DAYS
        val phase = age / SYNODIC_MONTH_DAYS
        val illumination = ((1.0 - cos(2.0 * PI * phase)) / 2.0 * 100.0).toInt()
        val name = when {
            phase < 0.035 || phase >= 0.965 -> "Luna nueva"
            phase < 0.22 -> "Luna creciente"
            phase < 0.28 -> "Cuarto creciente"
            phase < 0.47 -> "Gibosa creciente"
            phase < 0.53 -> "Luna llena"
            phase < 0.72 -> "Gibosa menguante"
            phase < 0.78 -> "Cuarto menguante"
            else -> "Luna menguante"
        }
        return MoonState(name, illumination)
    }
}
