/*
 * Copyright (c) 2026 Penterakt LLC.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.google.android.stardroid.events

import com.google.android.stardroid.catalog.CelestialObjectId
import com.google.android.stardroid.catalog.ObservingTarget
import com.google.android.stardroid.catalog.TargetKind
import com.google.android.stardroid.catalog.TargetSpec
import com.google.android.stardroid.math.RaDec
import com.google.android.stardroid.testing.assertThat
import kotlin.test.Test

class TargetVisibilityTest {
    @Test
    fun noGear_showsEverything() {
        listOf(M13, M101, M57, EPSILON_LYRAE, POLARIS).forEach {
            assertThat(canSee(it, ObservingGear())).isTrue()
        }
    }

    @Test
    fun globular_survivesASuburbanSky_butNotTheInnerCity() {
        assertThat(canSee(M13, ObservingGear(12.0, 8))).isTrue()
        assertThat(canSee(M13, ObservingGear(12.0, 9))).isFalse()
    }

    @Test
    fun faintGalaxy_needsADarkSky() {
        assertThat(canSee(M101, ObservingGear(13.0, 3))).isTrue()
        assertThat(canSee(M101, ObservingGear(13.0, 7))).isFalse()
    }

    @Test
    fun extendedObject_needsALittleMoreThanItsMagnitude() {
        assertThat(canSee(M57, ObservingGear(limitingMagnitude = 9.2))).isFalse()
        assertThat(canSee(M57, ObservingGear(limitingMagnitude = 11.0, bortle = 9))).isTrue()
    }

    @Test
    fun openCluster_isSeenAsStars_whateverTheSky() {
        assertThat(canSee(PLEIADES, ObservingGear(10.0, 9))).isTrue()
    }

    @Test
    fun double_needsTheApertureToSplitIt() {
        assertThat(canSee(EPSILON_LYRAE, ObservingGear(limitingMagnitude = 12.7))).isTrue()
        assertThat(canSee(EPSILON_LYRAE, ObservingGear(limitingMagnitude = 10.0))).isFalse()
    }

    @Test
    fun double_needsTheCompanionWithinTheLimit() {
        assertThat(canSee(POLARIS, ObservingGear(limitingMagnitude = 8.0))).isFalse()
        assertThat(canSee(POLARIS, ObservingGear(limitingMagnitude = 10.0))).isTrue()
    }

    @Test
    fun double_ignoresTheSky() {
        assertThat(canSee(POLARIS, ObservingGear(bortle = 9))).isTrue()
    }

    @Test
    fun aperture_followsTheLimitingMagnitude() {
        assertThat(apertureMm(12.7)).isWithin(0.01).of(100.0)
        assertThat(resolvableArcsec(15.0)).isWithin(1e-9).of(1.5)
    }

    @Test
    fun skyBrightness_clampsTheClass() {
        assertThat(skyBrightness(0)).isEqualTo(skyBrightness(1))
        assertThat(skyBrightness(12)).isEqualTo(skyBrightness(9))
        assertThat(skyBrightness(1)).isGreaterThan(skyBrightness(9))
    }

    internal companion object {
        fun target(
            id: String,
            kind: TargetKind,
            magnitude: Double?,
            size: Double? = null,
            position: RaDec = RaDec(0.0, 0.0),
            primary: Double? = null,
            companion: Double? = null,
            separation: Double? = null,
        ) = ObservingTarget(
            TargetSpec(CelestialObjectId(id), kind, size, primary, companion, separation),
            id,
            position,
            magnitude,
        )

        val M13 = target("dso/m13", TargetKind.GLOBULAR_CLUSTER, 5.9, 16.6)
        val M101 = target("dso/m101", TargetKind.GALAXY, 7.9, 28.8)
        val M57 = target("dso/m57", TargetKind.PLANETARY_NEBULA, 9.0, 2.5)
        val PLEIADES = target("dso/m45", TargetKind.OPEN_CLUSTER, 1.6, 110.0)
        val EPSILON_LYRAE = double("star/e_lyrae", RaDec(281.1, 39.7), 5.0, 5.2, 2.3)
        val POLARIS = double("star/polaris", RaDec(37.95, 89.26), 2.0, 8.7, 18.2)

        private fun double(
            id: String,
            position: RaDec,
            primary: Double,
            companion: Double,
            separation: Double,
        ) = target(
            id,
            TargetKind.DOUBLE_STAR,
            primary,
            position = position,
            primary = primary,
            companion = companion,
            separation = separation,
        )
    }
}
