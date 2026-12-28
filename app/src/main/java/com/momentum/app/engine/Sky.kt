package com.momentum.app.engine

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.TimeZone

/**
 * The small amount of astronomy behind the home screen's scene: how full the moon is tonight
 * and which way round it appears.
 * Approximations throughout: good to about a day for the moon, which is all a pixel moon shows.
 */
object Sky {
    private const val SYNODIC_MONTH = 29.530588853
    /** A known new moon: 6 January 2000, 18:14 UTC. */
    private val NEW_MOON = LocalDate.of(2000, 1, 6)
    private const val NEW_MOON_DAY_FRACTION = 0.76

    /**
     * Where the moon is in its cycle on [date]: 0 is new, 0.25 first quarter, 0.5 full,
     * 0.75 last quarter, then back towards 1.
     */
    fun moonPhase(date: LocalDate): Double {
        val days = ChronoUnit.DAYS.between(NEW_MOON, date) + 0.5 - NEW_MOON_DAY_FRACTION
        val cycles = days / SYNODIC_MONTH
        return cycles - Math.floor(cycles)
    }

    /**
     * Whether the lit part of the moon should be drawn on the left. In the northern hemisphere
     * a waxing moon is lit on the right; south of the equator it is the other way round.
     *
     * The hemisphere is guessed from the device's time zone, so no location permission is
     * needed. Zones not recognised as southern are treated as northern.
     */
    fun isSouthern(zone: TimeZone = TimeZone.getDefault()): Boolean {
        val id = zone.id
        return SOUTHERN_PREFIXES.any { id.startsWith(it) } || id in SOUTHERN_ZONES
    }

    private val SOUTHERN_PREFIXES = listOf("Australia/", "Antarctica/", "America/Argentina/")
    private val SOUTHERN_ZONES = setOf(
        "Pacific/Auckland", "Pacific/Chatham", "Pacific/Fiji", "Pacific/Tongatapu", "Pacific/Apia",
        "Pacific/Port_Moresby", "Pacific/Noumea", "Pacific/Tahiti", "Pacific/Rarotonga",
        "America/Sao_Paulo", "America/Santiago", "America/Montevideo", "America/Asuncion",
        "America/La_Paz", "America/Lima", "America/Buenos_Aires", "America/Punta_Arenas",
        "Africa/Johannesburg", "Africa/Maputo", "Africa/Harare", "Africa/Windhoek", "Africa/Gaborone",
        "Africa/Lusaka", "Africa/Maseru", "Africa/Mbabane", "Africa/Blantyre", "Africa/Luanda",
        "Indian/Mauritius", "Indian/Reunion", "Indian/Antananarivo", "Asia/Jakarta", "Asia/Dili",
    )
}
