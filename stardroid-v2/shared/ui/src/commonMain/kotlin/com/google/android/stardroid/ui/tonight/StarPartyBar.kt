/*
 * Copyright (c) 2026 Penterakt LLC.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.google.android.stardroid.ui.tonight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.android.stardroid.ui.common.formattedStringResource
import com.google.android.stardroid.ui.resources.Res
import com.google.android.stardroid.ui.resources.star_party_done
import com.google.android.stardroid.ui.resources.star_party_end
import com.google.android.stardroid.ui.resources.star_party_found
import com.google.android.stardroid.ui.resources.star_party_guide
import com.google.android.stardroid.ui.resources.star_party_over
import com.google.android.stardroid.ui.resources.star_party_progress
import com.google.android.stardroid.ui.resources.star_party_score
import com.google.android.stardroid.ui.resources.star_party_skip
import org.jetbrains.compose.resources.stringResource

/**
 * Star party mode's bar over the map (observing-list.md §5): the target being looked for, and the
 * buttons that move through the playlist. [onFind] points the map at an object the way a Tonight
 * row's Find does; [onClearGuide] clears the guide when the party ends or runs out. The host
 * places it at the top of the map, where the search chip and the time-travel player don't go.
 */
@Composable
fun StarPartyBar(
    viewModel: ObservingViewModel,
    onFind: (String) -> Unit,
    onClearGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val party by viewModel.party.collectAsState()
    val state = party ?: return

    fun end() {
        viewModel.endParty()
        onClearGuide()
    }
    ElevatedCard(
        modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .widthIn(max = 480.dp)
            .fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val current = state.current
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (current == null) {
                        stringResource(Res.string.star_party_over)
                    } else {
                        formattedStringResource(
                            Res.string.star_party_progress,
                            state.index + 1,
                            state.items.size,
                        )
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = ::end) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(Res.string.star_party_end),
                    )
                }
            }
            Column(
                Modifier.padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (current == null) {
                    Text(
                        formattedStringResource(
                            Res.string.star_party_score,
                            state.found,
                            state.items.size,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Button(onClick = ::end, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(Res.string.star_party_done))
                    }
                    return@Column
                }
                Text(
                    current.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    targetDetail(current),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    targetTiming(current),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { viewModel.current()?.let(onFind) }) {
                        Text(stringResource(Res.string.star_party_guide))
                    }
                    OutlinedButton(
                        onClick = { viewModel.skip()?.let(onFind) ?: onClearGuide() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(Res.string.star_party_skip), maxLines = 1)
                    }
                    Button(
                        onClick = { viewModel.found()?.let(onFind) ?: onClearGuide() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(Res.string.star_party_found), maxLines = 1)
                    }
                }
            }
        }
    }
}
