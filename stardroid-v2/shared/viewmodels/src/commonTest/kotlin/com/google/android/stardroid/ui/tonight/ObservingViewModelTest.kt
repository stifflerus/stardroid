/*
 * Copyright (c) 2026 Penterakt LLC.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.google.android.stardroid.ui.tonight

import com.google.android.stardroid.catalog.CelestialObjectId
import com.google.android.stardroid.catalog.ObservingTarget
import com.google.android.stardroid.catalog.TargetKind
import com.google.android.stardroid.catalog.TargetSpec
import com.google.android.stardroid.events.ObservingGear
import com.google.android.stardroid.events.nightWindow
import com.google.android.stardroid.math.LatLong
import com.google.android.stardroid.math.RaDec
import com.google.android.stardroid.settings.FakeSettings
import com.google.android.stardroid.surfaces.NotificationText
import com.google.android.stardroid.testing.assertThat
import com.google.android.stardroid.text.TextSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Instant
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
class ObservingViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val settings = FakeSettings()
    private val night = nightWindow(EVENING, LONDON)
    private var clock = EVENING
    private var where: LatLong? = LONDON

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() =
        ObservingViewModel(
            now = { clock },
            location = { where },
            targets = { listOf(M42, M31, M101, POLARIS, OMEGA_CENTAURI) },
            settings = settings,
            words = {
                TonightWords(
                    NotificationText(TextSource { id, _ -> id.name }) { "t" },
                    formatTime = { "t" },
                    formatDate = { "d" },
                    formatDateMedium = { "D" },
                    formatHour = { "h" },
                )
            },
            computeContext = dispatcher,
            random = { Random(3) },
        )

    @Test
    fun noLocation_noList() =
        runTest(dispatcher) {
            where = null
            val vm = viewModel()

            vm.refresh()

            assertThat(vm.state.value).isNull()
        }

    @Test
    fun list_leavesOutWhatNeverGetsHighEnough() =
        runTest(dispatcher) {
            val vm = viewModel()

            vm.refresh()

            val ids = vm.state.value!!.rows.map { it.id }
            assertThat(ids).containsAtLeast("dso/m42", "dso/m31", "star/polaris")
            assertThat(ids).doesNotContain("dso/omega_centauri")
            assertThat(vm.state.value!!.hidden).isEqualTo(0)
        }

    @Test
    fun gear_filtersTheList_andTheToggleBringsItBack() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.refresh()

            vm.setGear(ObservingGear(limitingMagnitude = 8.0, bortle = 8))

            val filtered = vm.state.value!!
            assertThat(filtered.rows.map { it.id }).doesNotContain("star/polaris")
            assertThat(filtered.rows.map { it.id }).doesNotContain("dso/m101")
            assertThat(filtered.hidden).isGreaterThan(0)
            assertThat(settings.telescopeLimitState.value).isEqualTo(8.0)
            assertThat(settings.bortleState.value).isEqualTo(8)

            vm.setOnlyVisible(false)

            assertThat(vm.state.value!!.hidden).isEqualTo(0)
            assertThat(settings.observingOnlyVisibleState.value).isFalse()
        }

    @Test
    fun party_playsTheShownTargets_andAdvances() =
        runTest(dispatcher) {
            clock = night.astroStart!! + 2.hours
            val vm = viewModel()
            vm.refresh()

            val first = vm.startParty(PartySpan.REST_OF_NIGHT)

            val party = vm.party.value!!
            assertThat(first).isEqualTo(party.items.first().id)
            assertThat(vm.current()).isEqualTo(first)
            val shown = vm.state.value!!.rows.map { it.id }
            party.items.forEach { assertThat(shown).contains(it.id) }

            val second = vm.found()
            assertThat(vm.party.value!!.found).isEqualTo(1)
            assertThat(second).isEqualTo(party.items.getOrNull(1)?.id)

            repeat(party.items.size) { vm.skip() }
            assertThat(vm.party.value!!.finished).isTrue()
            assertThat(vm.party.value!!.found).isEqualTo(1)
            assertThat(vm.skip()).isNull()

            vm.endParty()
            assertThat(vm.party.value).isNull()
        }

    @Test
    fun party_withNothingUp_doesNotStart() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.refresh()
            vm.setGear(ObservingGear(limitingMagnitude = 6.0, bortle = 9))
            // At the night's end there is no session left to play.
            clock = night.end

            assertThat(vm.startParty(PartySpan.ONE_HOUR)).isNull()
            assertThat(vm.party.value).isNull()
        }

    @Test
    fun partyOptions_countWhatEachSpanHolds() =
        runTest(dispatcher) {
            clock = night.astroStart!!
            val vm = viewModel()
            vm.refresh()

            val counts = vm.state.value!!.partyOptions.associate { it.span to it.targets }
            assertThat(counts[PartySpan.REST_OF_NIGHT]!!).isAtLeast(counts[PartySpan.ONE_HOUR]!!)
            assertThat(counts[PartySpan.REST_OF_NIGHT]!!).isGreaterThan(0)
        }

    private companion object {
        val LONDON = LatLong(51.5, -0.13)
        val EVENING: Instant = Instant.parse("2026-12-07T15:00:00Z")

        fun target(
            id: String,
            kind: TargetKind,
            magnitude: Double,
            position: RaDec,
            size: Double? = null,
            companion: Double? = null,
            separation: Double? = null,
        ) = ObservingTarget(
            TargetSpec(CelestialObjectId(id), kind, size, magnitude, companion, separation),
            id,
            position,
            magnitude,
        )

        val M42 = target("dso/m42", TargetKind.NEBULA, 4.0, RaDec(83.82, -5.39), 66.0)
        val M31 = target("dso/m31", TargetKind.GALAXY, 3.5, RaDec(10.68, 41.27), 178.0)
        val M101 = target("dso/m101", TargetKind.GALAXY, 7.9, RaDec(210.8, 54.35), 28.8)
        val POLARIS =
            target(
                "star/polaris",
                TargetKind.DOUBLE_STAR,
                2.0,
                RaDec(37.95, 89.26),
                companion = 8.7,
                separation = 18.2,
            )
        val OMEGA_CENTAURI =
            target(
                "dso/omega_centauri",
                TargetKind.GLOBULAR_CLUSTER,
                3.7,
                RaDec(201.7, -47.5),
                36.3,
            )
    }
}
