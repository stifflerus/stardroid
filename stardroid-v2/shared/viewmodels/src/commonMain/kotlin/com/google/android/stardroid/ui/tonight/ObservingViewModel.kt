/*
 * Copyright (c) 2026 Penterakt LLC.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.google.android.stardroid.ui.tonight

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.stardroid.catalog.CatalogRepository
import com.google.android.stardroid.catalog.LocaleSpec
import com.google.android.stardroid.catalog.OBSERVING_TARGETS
import com.google.android.stardroid.catalog.ObservingTarget
import com.google.android.stardroid.catalog.TargetKind
import com.google.android.stardroid.events.NightKind
import com.google.android.stardroid.events.NightWindow
import com.google.android.stardroid.events.ObservingGear
import com.google.android.stardroid.events.TargetWindow
import com.google.android.stardroid.events.canSee
import com.google.android.stardroid.events.nightWindow
import com.google.android.stardroid.events.starPartyPlaylist
import com.google.android.stardroid.events.targetWindows
import com.google.android.stardroid.math.LatLong
import com.google.android.stardroid.settings.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlin.coroutines.CoroutineContext
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.time.Duration.Companion.hours

/** How long a star party lasts, from now or from dark (observing-list.md §5). */
enum class PartySpan(val hours: Int?) {
    ONE_HOUR(1),
    TWO_HOURS(2),
    THREE_HOURS(3),
    REST_OF_NIGHT(null),
}

/**
 * One telescope target as the sheet and the star-party bar show it. Times are worded by the
 * platform; [primaryMagnitude], [companionMagnitude] and [separationArcsec] are a double's.
 */
data class TargetRow(
    val id: String,
    val name: String,
    val kind: TargetKind,
    val magnitude: Double?,
    val from: String,
    val until: String,
    val best: String,
    /** The compass point of [best], abbreviated: "SSE". */
    val direction: String,
    val altitudeDeg: Int,
    val upNow: Boolean,
    val primaryMagnitude: Double? = null,
    val companionMagnitude: Double? = null,
    val separationArcsec: Double? = null,
)

data class PartyOption(
    val span: PartySpan,
    val targets: Int,
)

/** The observing list: [rows] after the filter, with [hidden] counting what it left out. */
data class ObservingState(
    val rows: List<TargetRow>,
    val hidden: Int,
    val gear: ObservingGear,
    val onlyVisible: Boolean,
    val partyOptions: List<PartyOption>,
)

/** A star party under way: [items] in playlist order, [index] the one being looked for. */
data class StarPartyState(
    val items: List<TargetRow>,
    val index: Int,
    val found: Int,
) {
    val finished: Boolean get() = index >= items.size
    val current: TargetRow? get() = items.getOrNull(index)
}

/**
 * The Tonight sheet's telescope targets and star party mode (observing-list.md). The list is
 * worked out when the sheet opens ([refresh]); the party outlives the sheet, since the map shows
 * its bar while it guides the user from one target to the next.
 */
class ObservingViewModel(
    private val now: () -> Instant,
    private val location: suspend () -> LatLong?,
    private val targets: suspend () -> List<ObservingTarget>,
    private val settings: Settings,
    private val words: suspend () -> TonightWords,
    private val computeContext: CoroutineContext = Dispatchers.Default,
    private val random: () -> Random = { Random.Default },
) : ViewModel() {
    private val _state = MutableStateFlow<ObservingState?>(null)

    /** Null without a location or a night, and while loading. */
    val state: StateFlow<ObservingState?> = _state.asStateFlow()

    private val _party = MutableStateFlow<StarPartyState?>(null)
    val party: StateFlow<StarPartyState?> = _party.asStateFlow()

    private class Entry(
        val window: TargetWindow,
        val row: TargetRow,
    )

    private class Loaded(
        val night: NightWindow,
        val entries: List<Entry>,
    )

    private var loaded: Loaded? = null
    private var loading: Job? = null

    fun refresh() {
        loading?.cancel()
        loading =
            viewModelScope.launch {
                loaded = guarded { load() }
                publish()
            }
    }

    private suspend fun load(): Loaded? {
        val where = location() ?: return null
        val at = now()
        val wording = words()
        return withContext(computeContext) {
            val night = nightWindow(at, where)
            if (night.kind == NightKind.MIDNIGHT_SUN) return@withContext null
            val entries =
                targetWindows(night, where, targets()).map { Entry(it, row(it, at, wording)) }
            Loaded(night, entries)
        }
    }

    private fun row(
        window: TargetWindow,
        at: Instant,
        wording: TonightWords,
    ): TargetRow {
        val target = window.target
        val spec = target.spec
        return TargetRow(
            id = target.id.value,
            name = target.name,
            kind = target.kind,
            magnitude = target.magnitude,
            from = wording.formatTime(window.span.start),
            until = wording.formatTime(window.span.end),
            best = wording.formatTime(window.best),
            direction = wording.text.compassPoint(window.bestAzimuthDeg),
            altitudeDeg = window.bestAltitudeDeg.roundToInt(),
            upNow = at in window.span,
            primaryMagnitude = spec.primaryMagnitude,
            companionMagnitude = spec.companionMagnitude,
            separationArcsec = spec.separationArcsec,
        )
    }

    private suspend fun publish() {
        val list = loaded
        if (list == null) {
            _state.value = null
            return
        }
        val gear = gear()
        val onlyVisible = guarded { settings.observingOnlyVisible.first() } ?: true
        val shown = shownEntries(list, gear, onlyVisible)
        _state.value =
            ObservingState(
                rows = shown.map { it.row },
                hidden = list.entries.size - shown.size,
                gear = gear,
                onlyVisible = onlyVisible,
                partyOptions =
                    PartySpan.entries.map { span ->
                        val (from, to) = sessionSpan(list.night, span)
                        val count =
                            starPartyPlaylist(shown.map { it.window }, from, to, Random(0)).size
                        PartyOption(span, count)
                    },
            )
    }

    private fun shownEntries(
        list: Loaded,
        gear: ObservingGear,
        onlyVisible: Boolean,
    ): List<Entry> =
        if (onlyVisible && gear.isSet) {
            list.entries.filter { canSee(it.window.target, gear) }
        } else {
            list.entries
        }

    private suspend fun gear(): ObservingGear =
        guarded {
            ObservingGear(
                settings.telescopeLimitingMagnitude.first(),
                settings.bortleClass.first(),
            )
        } ?: ObservingGear()

    fun setGear(gear: ObservingGear) {
        viewModelScope.launch {
            guarded {
                settings.setTelescopeLimitingMagnitude(gear.limitingMagnitude)
                settings.setBortleClass(gear.bortle)
            }
            publish()
        }
    }

    fun setOnlyVisible(enabled: Boolean) {
        viewModelScope.launch {
            guarded { settings.setObservingOnlyVisible(enabled) }
            publish()
        }
    }

    /** From now, or from dark if it isn't dark yet, to [span]'s end or the night's. */
    private fun sessionSpan(
        night: NightWindow,
        span: PartySpan,
    ): Pair<Instant, Instant> {
        val dark = night.darkStart ?: night.sunset ?: night.start
        val nightEnd = night.darkEnd ?: night.sunrise ?: night.end
        val from = maxOf(now(), dark)
        val to = span.hours?.let { minOf(from + it.hours, nightEnd) } ?: nightEnd
        return from to to
    }

    /**
     * Starts a party over [span] with what the list shows now, and returns the first target's id
     * for the map to guide to, or null when nothing is up in that time.
     */
    fun startParty(span: PartySpan): String? {
        val list = loaded ?: return null
        val current = _state.value ?: return null
        val shownIds = current.rows.mapTo(HashSet()) { it.id }
        val shown = list.entries.filter { it.row.id in shownIds }
        val (from, to) = sessionSpan(list.night, span)
        val byId = shown.associateBy { it.window.target.id }
        val playlist =
            starPartyPlaylist(shown.map { it.window }, from, to, random())
                .mapNotNull { byId[it.target.id]?.row }
        if (playlist.isEmpty()) return null
        _party.value = StarPartyState(playlist, index = 0, found = 0)
        return playlist.first().id
    }

    /** The current target was found; returns the next one's id, or null when the list is done. */
    fun found(): String? = advance(found = true)

    fun skip(): String? = advance(found = false)

    /** The target being looked for, to guide to again. */
    fun current(): String? = _party.value?.current?.id

    private fun advance(found: Boolean): String? {
        val party = _party.value ?: return null
        if (party.finished) return null
        var next = party.index + 1
        // A target that has set since the playlist was made is passed over.
        val ends = loaded?.entries?.associate { it.row.id to it.window.span.end }.orEmpty()
        val at = now()
        while (next < party.items.size && (ends[party.items[next].id]?.let { it < at } == true)) {
            next++
        }
        _party.value = party.copy(index = next, found = party.found + if (found) 1 else 0)
        return party.items.getOrNull(next)?.id
    }

    fun endParty() {
        _party.value = null
    }

    private suspend fun <T> guarded(block: suspend () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // As the Tonight sheet's: a catalog or storage failure leaves the section out.
            null
        }
}

/** [OBSERVING_TARGETS] with the catalog's names and positions; unknown ids are left out. */
suspend fun observingTargets(
    catalog: CatalogRepository,
    locale: LocaleSpec,
): List<ObservingTarget> {
    val hits = catalog.searchHits(OBSERVING_TARGETS.map { it.id }, locale).associateBy { it.id }
    return OBSERVING_TARGETS.mapNotNull { spec ->
        val hit = hits[spec.id] ?: return@mapNotNull null
        val position = hit.position ?: return@mapNotNull null
        ObservingTarget(spec, hit.name, position, hit.magnitude)
    }
}
