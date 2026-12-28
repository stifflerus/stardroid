/*
 * Copyright (c) 2026 Penterakt LLC.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.google.android.stardroid.data.generator

import com.google.android.stardroid.catalog.OBSERVING_TARGETS
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.jupiter.api.Test
import java.nio.file.Path

/** The observing list names catalog ids by hand; each must exist with a position. */
class ObservingTargetsTest {
    private val objects =
        SourceDataLoader
            .load(Path.of(System.getProperty("skymap.sourceData")!!))
            .objects
            .associateBy { it.id }

    @Test
    fun `every target is in the catalog with a position`() {
        OBSERVING_TARGETS.forEach { spec ->
            val row = objects[spec.id.value]
            assertWithMessage(spec.id.value).that(row).isNotNull()
            assertWithMessage(spec.id.value).that(row!!.ra).isNotNull()
        }
    }

    @Test
    fun `no target is listed twice`() {
        val ids = OBSERVING_TARGETS.map { it.id }
        assertThat(ids).containsNoDuplicates()
    }

    @Test
    fun `every Messier object is on the list`() {
        val ids = OBSERVING_TARGETS.map { it.id.value }.toSet()
        (1..110).forEach { assertWithMessage("M$it").that(ids).contains("dso/m$it") }
    }
}
