/*
 * Copyright (c) 2026 Penterakt LLC.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.google.android.stardroid.events

import com.google.android.stardroid.catalog.TargetKind
import com.google.android.stardroid.events.TargetVisibilityTest.Companion.target
import com.google.android.stardroid.math.LatLong
import com.google.android.stardroid.math.RaDec
import com.google.android.stardroid.testing.assertThat
import kotlinx.datetime.Instant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class ObservingListTest {
    private val night = nightWindow(Instant.parse("2026-12-07T12:00:00Z"), LONDON)

    @Test
    fun orionNebula_isBestDueSouth_atItsMeridianAltitude() {
        val window = targetWindows(night, LONDON, listOf(M42)).single()

        // 90° − 51.5° − 5.4°.
        assertThat(window.bestAltitudeDeg).isWithin(1.5).of(33.1)
        assertThat(window.bestAzimuthDeg).isWithin(10.0).of(180.0)
        assertThat(window.best in window.span).isTrue()
        assertThat(window.span.end - window.span.start).isAtLeast(3.hours)
    }

    @Test
    fun nebula_waitsForAstronomicalDarkness() {
        val window = targetWindows(night, LONDON, listOf(M42)).single()

        assertThat(window.span.start).isAtLeast(night.astroStart!!)
        assertThat(window.span.end).isAtMost(night.astroEnd!!)
    }

    @Test
    fun double_isUpOnceTheSunHasSet() {
        val window = targetWindows(night, LONDON, listOf(POLARIS)).single()

        // Circumpolar from London: up from sunset to sunrise.
        assertThat(window.span.start).isEqualTo(night.sunset)
    }

    @Test
    fun southernTarget_neverGetsHighEnoughFromLondon() {
        assertThat(targetWindows(night, LONDON, listOf(OMEGA_CENTAURI))).isEmpty()
    }

    @Test
    fun midnightSun_hasNoWindows() {
        val june = nightWindow(Instant.parse("2026-06-21T12:00:00Z"), TROMSO)

        assertThat(targetWindows(june, TROMSO, listOf(POLARIS, M42))).isEmpty()
    }

    @Test
    fun windows_comeInTheOrderTheyAreBest() {
        val windows = targetWindows(night, LONDON, listOf(M42, ANDROMEDA, M13_SPRING))

        assertThat(windows.map { it.best }).isInOrder()
        assertThat(windows.size).isAtLeast(2)
    }

    @Test
    fun playlist_keepsOnlyWhatIsUpInTheSession_shuffledBySeed() {
        val windows = targetWindows(night, LONDON, listOf(M42, ANDROMEDA, POLARIS))
        val from = night.astroStart!!
        val to = from + 1.hours

        val playlist = starPartyPlaylist(windows, from, to, Random(7))

        assertThat(playlist.map { it.target.id }.toSet().size).isEqualTo(playlist.size)
        playlist.forEach { assertThat(it.overlap(from, to)).isAtLeast(15.minutes) }
        assertThat(starPartyPlaylist(windows, from, to, Random(7))).isEqualTo(playlist)
    }

    @Test
    fun playlist_isCappedToWhatTheSessionCanHold() {
        val many = (0 until 40).map { POLARIS.copy(name = "p$it") }
        val windows = targetWindows(night, LONDON, many)
        val from = night.sunset!! + 1.hours

        assertThat(starPartyPlaylist(windows, from, from + 16.minutes, Random(1))).hasSize(2)
        assertThat(starPartyPlaylist(windows, from, from + 10.hours, Random(1))).hasSize(30)
    }

    @Test
    fun playlist_isEmptyForAnEmptySession() {
        val windows = targetWindows(night, LONDON, listOf(POLARIS))

        assertThat(starPartyPlaylist(windows, night.end, night.start, Random(1))).isEmpty()
    }

    private companion object {
        val LONDON = LatLong(51.5, -0.13)
        val TROMSO = LatLong(69.65, 18.96)
        val M42 = target("dso/m42", TargetKind.NEBULA, 4.0, 66.0, RaDec(83.82, -5.39))
        val ANDROMEDA = target("dso/m31", TargetKind.GALAXY, 3.5, 178.0, RaDec(10.68, 41.27))
        val M13_SPRING =
            target("dso/m13", TargetKind.GLOBULAR_CLUSTER, 5.9, 16.6, RaDec(250.42, 36.46))
        val OMEGA_CENTAURI =
            target(
                "dso/omega_centauri",
                TargetKind.GLOBULAR_CLUSTER,
                3.7,
                36.3,
                RaDec(201.7, -47.5),
            )
        val POLARIS = TargetVisibilityTest.POLARIS
    }
}
