/*
 * Copyright (c) 2026 Penterakt LLC.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.google.android.stardroid.events

import com.google.android.stardroid.astronomy.altitudeDeg
import com.google.android.stardroid.astronomy.azimuthDeg
import com.google.android.stardroid.catalog.ObservingTarget
import com.google.android.stardroid.catalog.TargetKind
import com.google.android.stardroid.math.LatLong
import kotlinx.datetime.Instant
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * When [target] is worth a look tonight (observing-list.md §2): [span] is the longest run of the
 * dark part of the night with it at least [MIN_TARGET_ALTITUDE_DEG] up, and [best] the moment in
 * it when it is highest, at [bestAltitudeDeg] and [bestAzimuthDeg].
 */
data class TargetWindow(
    val target: ObservingTarget,
    val span: TimeSpan,
    val best: Instant,
    val bestAltitudeDeg: Double,
    val bestAzimuthDeg: Double,
) {
    /** How long it is up between [from] and [to]. */
    fun overlap(
        from: Instant,
        to: Instant,
    ): Duration {
        val start = maxOf(span.start, from)
        val end = minOf(span.end, to)
        return if (end > start) end - start else Duration.ZERO
    }
}

/**
 * Tonight's window for each of [targets] that gets one, in the order they are best seen. Nebulae
 * and galaxies need an astronomically dark sky; clusters a nautically dark one; doubles, being
 * bright points, only need the Sun down. A night that never gets dark enough leaves a kind out,
 * as the pick does. Pure, but samples every target, so call it off the main thread.
 */
fun targetWindows(
    night: NightWindow,
    location: LatLong,
    targets: List<ObservingTarget>,
): List<TargetWindow> {
    if (night.kind == NightKind.MIDNIGHT_SUN) return emptyList()
    val astro = span(night.astroStart, night.astroEnd)
    val nautical = span(night.darkStart, night.darkEnd)
    val sunDown = span(night.sunset ?: night.start, night.sunrise ?: night.end)
    return targets
        .mapNotNull { target ->
            val dark =
                when (target.kind) {
                    TargetKind.NEBULA, TargetKind.GALAXY, TargetKind.PLANETARY_NEBULA -> astro
                    TargetKind.OPEN_CLUSTER, TargetKind.GLOBULAR_CLUSTER -> nautical
                    TargetKind.DOUBLE_STAR -> sunDown
                } ?: return@mapNotNull null
            windowFor(target, dark, location)
        }.sortedBy { it.best }
}

private fun span(
    start: Instant?,
    end: Instant?,
): TimeSpan? = if (start != null && end != null && end > start) TimeSpan(start, end) else null

private fun windowFor(
    target: ObservingTarget,
    dark: TimeSpan,
    location: LatLong,
): TargetWindow? {
    val times =
        generateSequence(dark.start) { it + TARGET_SAMPLE_STEP }
            .takeWhile { it <= dark.end }
            .toList() + dark.end
    val altitudes = times.map { altitudeDeg(target.position, it, location) }
    var bestRun: IntRange? = null
    var runStart = -1
    for (i in 0..times.size) {
        val up = i < times.size && altitudes[i] >= MIN_TARGET_ALTITUDE_DEG
        if (up && runStart < 0) runStart = i
        if (!up && runStart >= 0) {
            val run = runStart until i
            if (bestRun == null || times[run.last] - times[run.first] >
                times[bestRun.last] - times[bestRun.first]
            ) {
                bestRun = run
            }
            runStart = -1
        }
    }
    val run = bestRun ?: return null
    if (times[run.last] - times[run.first] < MIN_TARGET_WINDOW) return null
    val bestIndex = run.maxBy { altitudes[it] }
    val best = times[bestIndex]
    return TargetWindow(
        target = target,
        span = TimeSpan(times[run.first], times[run.last]),
        best = best,
        bestAltitudeDeg = altitudes[bestIndex],
        bestAzimuthDeg = azimuthDeg(target.position, best, location),
    )
}

/**
 * A star party's playlist (observing-list.md §5): the windows up for at least
 * [MIN_PARTY_OVERLAP] between [from] and [to], shuffled by [random], at most one for every
 * [MINUTES_PER_TARGET] of the session so the list can be finished.
 */
fun starPartyPlaylist(
    windows: List<TargetWindow>,
    from: Instant,
    to: Instant,
    random: Random,
): List<TargetWindow> {
    if (to <= from) return emptyList()
    val cap = ((to - from) / MINUTES_PER_TARGET).toInt().coerceIn(1, MAX_PARTY_TARGETS)
    return windows
        .filter { it.overlap(from, to) >= MIN_PARTY_OVERLAP }
        .shuffled(random)
        .take(cap)
}

const val MIN_TARGET_ALTITUDE_DEG = 20.0
private val TARGET_SAMPLE_STEP = 10.minutes
private val MIN_TARGET_WINDOW = 30.minutes
private val MIN_PARTY_OVERLAP = 15.minutes
private val MINUTES_PER_TARGET = 8.minutes
private const val MAX_PARTY_TARGETS = 30
