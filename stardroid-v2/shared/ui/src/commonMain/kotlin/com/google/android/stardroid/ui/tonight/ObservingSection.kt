/*
 * Copyright (c) 2026 Penterakt LLC.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.google.android.stardroid.ui.tonight

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.google.android.stardroid.catalog.TargetKind
import com.google.android.stardroid.events.MAX_BORTLE
import com.google.android.stardroid.events.MAX_LIMITING_MAGNITUDE
import com.google.android.stardroid.events.MIN_BORTLE
import com.google.android.stardroid.events.MIN_LIMITING_MAGNITUDE
import com.google.android.stardroid.events.ObservingGear
import com.google.android.stardroid.ui.common.formattedStringResource
import com.google.android.stardroid.ui.resources.Res
import com.google.android.stardroid.ui.resources.bortle_classes
import com.google.android.stardroid.ui.resources.dialog_cancel
import com.google.android.stardroid.ui.resources.gear_dialog_bortle
import com.google.android.stardroid.ui.resources.gear_dialog_bortle_help
import com.google.android.stardroid.ui.resources.gear_dialog_clear
import com.google.android.stardroid.ui.resources.gear_dialog_limit
import com.google.android.stardroid.ui.resources.gear_dialog_limit_help
import com.google.android.stardroid.ui.resources.gear_dialog_save
import com.google.android.stardroid.ui.resources.gear_dialog_title
import com.google.android.stardroid.ui.resources.star_party_button
import com.google.android.stardroid.ui.resources.star_party_dialog_body
import com.google.android.stardroid.ui.resources.star_party_dialog_title
import com.google.android.stardroid.ui.resources.star_party_span_1h
import com.google.android.stardroid.ui.resources.star_party_span_2h
import com.google.android.stardroid.ui.resources.star_party_span_3h
import com.google.android.stardroid.ui.resources.star_party_span_night
import com.google.android.stardroid.ui.resources.star_party_start
import com.google.android.stardroid.ui.resources.star_party_targets
import com.google.android.stardroid.ui.resources.target_kind_double_star
import com.google.android.stardroid.ui.resources.target_kind_galaxy
import com.google.android.stardroid.ui.resources.target_kind_globular_cluster
import com.google.android.stardroid.ui.resources.target_kind_nebula
import com.google.android.stardroid.ui.resources.target_kind_open_cluster
import com.google.android.stardroid.ui.resources.target_kind_planetary_nebula
import com.google.android.stardroid.ui.resources.tonight_gear_bortle
import com.google.android.stardroid.ui.resources.tonight_gear_both
import com.google.android.stardroid.ui.resources.tonight_gear_edit
import com.google.android.stardroid.ui.resources.tonight_gear_limit
import com.google.android.stardroid.ui.resources.tonight_gear_set_up
import com.google.android.stardroid.ui.resources.tonight_gear_unset
import com.google.android.stardroid.ui.resources.tonight_hidden_count
import com.google.android.stardroid.ui.resources.tonight_only_visible
import com.google.android.stardroid.ui.resources.tonight_target_detail
import com.google.android.stardroid.ui.resources.tonight_target_detail_double
import com.google.android.stardroid.ui.resources.tonight_target_window
import com.google.android.stardroid.ui.resources.tonight_target_window_now
import com.google.android.stardroid.ui.resources.tonight_targets_empty
import com.google.android.stardroid.ui.resources.tonight_targets_empty_gear
import com.google.android.stardroid.ui.resources.tonight_targets_heading
import com.google.android.stardroid.ui.resources.tonight_targets_show_all
import com.google.android.stardroid.ui.resources.tonight_targets_show_fewer
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** How many targets the sheet lists before "Show all". */
internal const val COLLAPSED_TARGETS = 6

private const val DEFAULT_LIMIT = 12.5f
private const val DEFAULT_BORTLE = 5

/**
 * "Telescope targets" (observing-list.md §4): the user's gear and its filter, the list with its
 * timing, and the button that starts a star party.
 */
@Composable
internal fun ObservingSection(
    state: ObservingState,
    onOpenObject: (String) -> Unit,
    onFind: (String) -> Unit,
    onSetGear: (ObservingGear) -> Unit,
    onOnlyVisible: (Boolean) -> Unit,
    onStartParty: (PartySpan) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var editingGear by rememberSaveable { mutableStateOf(false) }
    var choosingParty by rememberSaveable { mutableStateOf(false) }
    Text(
        stringResource(Res.string.tonight_targets_heading),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    GearRow(state.gear) { editingGear = true }
    if (state.gear.isSet) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(Res.string.tonight_only_visible),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            if (state.onlyVisible && state.hidden > 0) {
                Text(
                    formattedStringResource(Res.string.tonight_hidden_count, state.hidden),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = state.onlyVisible, onCheckedChange = onOnlyVisible)
        }
    }
    if (state.rows.isEmpty()) {
        val empty =
            if (state.hidden > 0) {
                Res.string.tonight_targets_empty_gear
            } else {
                Res.string.tonight_targets_empty
            }
        Text(
            stringResource(empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val shown = if (expanded) state.rows else state.rows.take(COLLAPSED_TARGETS)
    shown.forEach { TargetItem(it, onOpenObject, onFind) }
    if (state.rows.size > COLLAPSED_TARGETS) {
        TextButton(onClick = { expanded = !expanded }) {
            Text(
                if (expanded) {
                    stringResource(Res.string.tonight_targets_show_fewer)
                } else {
                    formattedStringResource(Res.string.tonight_targets_show_all, state.rows.size)
                },
            )
        }
    }
    if (state.partyOptions.any { it.targets > 0 }) {
        Button(
            onClick = { choosingParty = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(FindIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.star_party_button))
        }
    }
    if (editingGear) {
        GearDialog(
            gear = state.gear,
            onSave = {
                editingGear = false
                onSetGear(it)
            },
            onDismiss = { editingGear = false },
        )
    }
    if (choosingParty) {
        StarPartyDialog(
            options = state.partyOptions,
            onStart = {
                choosingParty = false
                onStartParty(it)
            },
            onDismiss = { choosingParty = false },
        )
    }
}

@Composable
private fun GearRow(
    gear: ObservingGear,
    onEdit: () -> Unit,
) {
    val limit = gear.limitingMagnitude
    val bortle = gear.bortle
    val text =
        when {
            limit != null && bortle != null ->
                formattedStringResource(Res.string.tonight_gear_both, limit, bortle)
            limit != null -> formattedStringResource(Res.string.tonight_gear_limit, limit)
            bortle != null -> formattedStringResource(Res.string.tonight_gear_bortle, bortle)
            else -> stringResource(Res.string.tonight_gear_unset)
        }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        val action =
            if (gear.isSet) Res.string.tonight_gear_edit else Res.string.tonight_gear_set_up
        TextButton(onClick = onEdit) { Text(stringResource(action)) }
    }
}

@Composable
private fun TargetItem(
    row: TargetRow,
    onOpenObject: (String) -> Unit,
    onFind: (String) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onOpenObject(row.id) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f, fill = true)) {
            Text(row.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                targetDetail(row),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                targetTiming(row),
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (row.upNow) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
        FindButton { onFind(row.id) }
    }
}

/** What the target is and how bright: "Globular cluster · mag 5.9". */
@Composable
internal fun targetDetail(row: TargetRow): String {
    val kind = stringResource(row.kind.labelRes())
    val primary = row.primaryMagnitude
    val companion = row.companionMagnitude
    val separation = row.separationArcsec
    val magnitude = row.magnitude
    return when {
        primary != null && companion != null && separation != null ->
            formattedStringResource(
                Res.string.tonight_target_detail_double,
                kind,
                primary,
                companion,
                separation,
            )
        magnitude != null ->
            formattedStringResource(
                Res.string.tonight_target_detail,
                kind,
                magnitude,
            )
        else -> kind
    }
}

/** When and where, as the planets' rows say it: "8:40 PM – 1:10 AM · best 10:55 PM, S 62°". */
@Composable
internal fun targetTiming(row: TargetRow): String =
    if (row.upNow) {
        formattedStringResource(
            Res.string.tonight_target_window_now,
            row.until,
            row.best,
            row.direction,
            row.altitudeDeg,
        )
    } else {
        formattedStringResource(
            Res.string.tonight_target_window,
            row.from,
            row.until,
            row.best,
            row.direction,
            row.altitudeDeg,
        )
    }

internal fun TargetKind.labelRes(): StringResource =
    when (this) {
        TargetKind.OPEN_CLUSTER -> Res.string.target_kind_open_cluster
        TargetKind.GLOBULAR_CLUSTER -> Res.string.target_kind_globular_cluster
        TargetKind.PLANETARY_NEBULA -> Res.string.target_kind_planetary_nebula
        TargetKind.NEBULA -> Res.string.target_kind_nebula
        TargetKind.GALAXY -> Res.string.target_kind_galaxy
        TargetKind.DOUBLE_STAR -> Res.string.target_kind_double_star
    }

@Composable
private fun GearDialog(
    gear: ObservingGear,
    onSave: (ObservingGear) -> Unit,
    onDismiss: () -> Unit,
) {
    var limit by remember {
        mutableFloatStateOf(gear.limitingMagnitude?.toFloat() ?: DEFAULT_LIMIT)
    }
    var bortle by remember { mutableFloatStateOf((gear.bortle ?: DEFAULT_BORTLE).toFloat()) }
    val bortleNames = stringArrayResource(Res.array.bortle_classes)
    val bortleClass = bortle.roundToInt().coerceIn(MIN_BORTLE, MAX_BORTLE)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.gear_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(formattedStringResource(Res.string.gear_dialog_limit, limit.toDouble()))
                Slider(
                    value = limit,
                    onValueChange = { limit = (it * 2).roundToInt() / 2f },
                    valueRange = MIN_LIMITING_MAGNITUDE.toFloat()..MAX_LIMITING_MAGNITUDE.toFloat(),
                    steps = ((MAX_LIMITING_MAGNITUDE - MIN_LIMITING_MAGNITUDE) * 2).toInt() - 1,
                )
                Text(
                    stringResource(Res.string.gear_dialog_limit_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.padding(top = 4.dp))
                Text(
                    formattedStringResource(
                        Res.string.gear_dialog_bortle,
                        bortleClass,
                        bortleNames.getOrElse(bortleClass - 1) { "" },
                    ),
                )
                Slider(
                    value = bortle,
                    onValueChange = { bortle = it },
                    valueRange = MIN_BORTLE.toFloat()..MAX_BORTLE.toFloat(),
                    steps = MAX_BORTLE - MIN_BORTLE - 1,
                )
                Text(
                    stringResource(Res.string.gear_dialog_bortle_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(ObservingGear(limit.toDouble(), bortleClass)) }) {
                Text(stringResource(Res.string.gear_dialog_save))
            }
        },
        dismissButton = {
            Row {
                if (gear.isSet) {
                    TextButton(onClick = { onSave(ObservingGear()) }) {
                        Text(stringResource(Res.string.gear_dialog_clear))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
            }
        },
    )
}

@Composable
private fun StarPartyDialog(
    options: List<PartyOption>,
    onStart: (PartySpan) -> Unit,
    onDismiss: () -> Unit,
) {
    var chosen by rememberSaveable {
        mutableStateOf(options.firstOrNull { it.targets > 0 }?.span ?: PartySpan.TWO_HOURS)
    }
    val chosenCount = options.firstOrNull { it.span == chosen }?.targets ?: 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.star_party_dialog_title)) },
        text = {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.star_party_dialog_body))
                Spacer(Modifier.padding(top = 4.dp))
                options.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = option.span == chosen,
                                enabled = option.targets > 0,
                                role = Role.RadioButton,
                                onClick = { chosen = option.span },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = option.span == chosen,
                            onClick = null,
                            enabled = option.targets > 0,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            stringResource(option.span.labelRes()),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            formattedStringResource(Res.string.star_party_targets, option.targets),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(chosen) }, enabled = chosenCount > 0) {
                Text(stringResource(Res.string.star_party_start))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.dialog_cancel)) }
        },
    )
}

private fun PartySpan.labelRes(): StringResource =
    when (this) {
        PartySpan.ONE_HOUR -> Res.string.star_party_span_1h
        PartySpan.TWO_HOURS -> Res.string.star_party_span_2h
        PartySpan.THREE_HOURS -> Res.string.star_party_span_3h
        PartySpan.REST_OF_NIGHT -> Res.string.star_party_span_night
    }
