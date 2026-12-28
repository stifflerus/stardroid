/*
 * Copyright (c) 2026 Penterakt LLC.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.google.android.stardroid.events

import com.google.android.stardroid.catalog.ObservingTarget
import com.google.android.stardroid.catalog.TargetKind
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

/**
 * The observer's telescope and sky (observing-list.md §3). [limitingMagnitude] is the faintest
 * star the telescope shows from where it is used; [bortle] is the sky's Bortle class, 1 to 9.
 * Either can be null when unset; with both null nothing is filtered out.
 */
data class ObservingGear(
    val limitingMagnitude: Double? = null,
    val bortle: Int? = null,
) {
    val isSet: Boolean get() = limitingMagnitude != null || bortle != null
}

const val MIN_LIMITING_MAGNITUDE = 6.0
const val MAX_LIMITING_MAGNITUDE = 16.0
const val MIN_BORTLE = 1
const val MAX_BORTLE = 9

/**
 * Whether [gear] is likely to show [target]: a rule of thumb, not a detection model. Erring on
 * the side of showing an object keeps a borderline target on the list for the observer to try.
 *
 * - A double needs both stars within the limit and a separation the aperture can split.
 * - Anything else needs its magnitude within the limit, less [EXTENDED_PENALTY] for a nebula or
 *   galaxy, whose light is spread out.
 * - Under a known sky, a nebula, galaxy or globular also needs a mean surface brightness no more
 *   than [MAX_CONTRAST_DEFICIT] fainter than the sky's. A galaxy is judged by its brighter inner
 *   half, which is what a bright sky leaves of it. Open clusters are seen as stars and skip this.
 */
fun canSee(
    target: ObservingTarget,
    gear: ObservingGear,
): Boolean {
    val limit = gear.limitingMagnitude
    val spec = target.spec
    if (target.kind == TargetKind.DOUBLE_STAR) {
        if (limit == null) return true
        val faintest = spec.companionMagnitude ?: target.magnitude ?: return true
        if (faintest > limit) return false
        val separation = spec.separationArcsec ?: return true
        return separation >= resolvableArcsec(limit)
    }
    val magnitude = target.magnitude ?: return true
    if (limit != null && magnitude > limit - magnitudePenalty(target.kind)) return false
    val bortle = gear.bortle ?: return true
    if (target.kind == TargetKind.OPEN_CLUSTER) return true
    val surface = surfaceBrightness(target) ?: return true
    return surface - skyBrightness(bortle) <= MAX_CONTRAST_DEFICIT
}

/** The zenith sky's brightness in magnitudes per square arcsecond for a Bortle class. */
fun skyBrightness(bortle: Int): Double = SKY_BY_BORTLE[bortle.coerceIn(MIN_BORTLE, MAX_BORTLE) - 1]

/**
 * The aperture a telescope with this limiting magnitude roughly has, in millimetres, from the
 * usual `limit ≈ 2.7 + 5·log10(D)`: 100 mm reaches about 12.7.
 */
fun apertureMm(limitingMagnitude: Double): Double = 10.0.pow((limitingMagnitude - 2.7) / 5.0)

/** The closest pair the aperture splits: the Dawes limit, but never better than the seeing. */
fun resolvableArcsec(limitingMagnitude: Double): Double =
    max(DAWES_ARCSEC_MM / apertureMm(limitingMagnitude), SEEING_ARCSEC)

/** Mean surface brightness in magnitudes per square arcsecond, or null without a size. */
internal fun surfaceBrightness(target: ObservingTarget): Double? {
    val magnitude = target.magnitude ?: return null
    val size = target.spec.sizeArcmin?.takeIf { it > 0.0 } ?: return null
    val diameterArcsec = size * 60.0 * if (target.kind == TargetKind.GALAXY) 0.5 else 1.0
    // A galaxy's inner half holds about half its light.
    val light = if (target.kind == TargetKind.GALAXY) magnitude + HALF_LIGHT else magnitude
    val area = PI / 4.0 * diameterArcsec * diameterArcsec
    return light + 2.5 * log10(area)
}

private fun magnitudePenalty(kind: TargetKind): Double =
    when (kind) {
        TargetKind.NEBULA, TargetKind.GALAXY -> EXTENDED_PENALTY
        TargetKind.PLANETARY_NEBULA, TargetKind.GLOBULAR_CLUSTER -> COMPACT_PENALTY
        TargetKind.OPEN_CLUSTER, TargetKind.DOUBLE_STAR -> 0.0
    }

// Typical zenith readings by class, from SQM surveys: 21.9 at a pristine site to 17.5 downtown.
private val SKY_BY_BORTLE = doubleArrayOf(21.9, 21.7, 21.4, 20.8, 20.1, 19.3, 18.7, 18.1, 17.5)

internal const val EXTENDED_PENALTY = 1.0
internal const val COMPACT_PENALTY = 0.5
internal const val MAX_CONTRAST_DEFICIT = 3.0
private const val HALF_LIGHT = 0.75
private const val DAWES_ARCSEC_MM = 116.0
private const val SEEING_ARCSEC = 1.5
