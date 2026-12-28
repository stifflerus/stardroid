/*
 * Copyright (c) 2026 Penterakt LLC.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.google.android.stardroid.catalog

import com.google.android.stardroid.math.RaDec

/** What a telescope target is, for its visibility rule and its label (observing-list.md). */
enum class TargetKind {
    OPEN_CLUSTER,
    GLOBULAR_CLUSTER,
    PLANETARY_NEBULA,
    NEBULA,
    GALAXY,
    DOUBLE_STAR,
}

/**
 * One object in the observing list, before the catalog supplies its name and position. Sizes are
 * `dso.csv`'s `size_arcmin`, copied here until the catalog loads them (issue 1428). A double's
 * [primaryMagnitude], [companionMagnitude] and [separationArcsec] are for the pair named, not the
 * catalog's combined magnitude.
 */
data class TargetSpec(
    val id: CelestialObjectId,
    val kind: TargetKind,
    val sizeArcmin: Double? = null,
    val primaryMagnitude: Double? = null,
    val companionMagnitude: Double? = null,
    val separationArcsec: Double? = null,
)

/** A [TargetSpec] with the catalog's name, J2000 position and magnitude. */
data class ObservingTarget(
    val spec: TargetSpec,
    val name: String,
    val position: RaDec,
    val magnitude: Double?,
) {
    val id: CelestialObjectId get() = spec.id
    val kind: TargetKind get() = spec.kind
}

private fun dso(
    slug: String,
    kind: TargetKind,
    sizeArcmin: Double,
) = TargetSpec(CelestialObjectId("dso/$slug"), kind, sizeArcmin = sizeArcmin)

private fun double(
    id: String,
    primary: Double,
    companion: Double,
    separationArcsec: Double,
) = TargetSpec(
    CelestialObjectId(id),
    TargetKind.DOUBLE_STAR,
    primaryMagnitude = primary,
    companionMagnitude = companion,
    separationArcsec = separationArcsec,
)

/**
 * The observing list: every Messier object and the other bright deep-sky objects in the catalog,
 * and the classic double stars. Left out: objects no eyepiece shows as the catalog describes them
 * (Willman 1, IC 1101, the Horsehead without a filter, a nebula with no magnitude). Separations
 * are rounded to the current epoch and change slowly; Porrima's and Izar's are the ones to recheck.
 */
val OBSERVING_TARGETS: List<TargetSpec> =
    listOf(
        dso("m1", TargetKind.NEBULA, 6.0),
        dso("m2", TargetKind.GLOBULAR_CLUSTER, 12.9),
        dso("m3", TargetKind.GLOBULAR_CLUSTER, 16.2),
        dso("m4", TargetKind.GLOBULAR_CLUSTER, 26.3),
        dso("m5", TargetKind.GLOBULAR_CLUSTER, 17.4),
        dso("m6", TargetKind.OPEN_CLUSTER, 15.0),
        dso("m7", TargetKind.OPEN_CLUSTER, 80.0),
        dso("m8", TargetKind.NEBULA, 90.0),
        dso("m9", TargetKind.GLOBULAR_CLUSTER, 9.3),
        dso("m10", TargetKind.GLOBULAR_CLUSTER, 15.1),
        dso("m11", TargetKind.OPEN_CLUSTER, 14.0),
        dso("m12", TargetKind.GLOBULAR_CLUSTER, 14.5),
        dso("m13", TargetKind.GLOBULAR_CLUSTER, 16.6),
        dso("m14", TargetKind.GLOBULAR_CLUSTER, 11.7),
        dso("m15", TargetKind.GLOBULAR_CLUSTER, 12.3),
        dso("m16", TargetKind.NEBULA, 35.0),
        dso("m17", TargetKind.NEBULA, 46.0),
        dso("m18", TargetKind.OPEN_CLUSTER, 9.0),
        dso("m19", TargetKind.GLOBULAR_CLUSTER, 13.5),
        dso("m20", TargetKind.NEBULA, 29.0),
        dso("m21", TargetKind.OPEN_CLUSTER, 13.0),
        dso("m22", TargetKind.GLOBULAR_CLUSTER, 24.0),
        dso("m23", TargetKind.OPEN_CLUSTER, 27.0),
        dso("m24", TargetKind.OPEN_CLUSTER, 90.0),
        dso("m25", TargetKind.OPEN_CLUSTER, 32.0),
        dso("m26", TargetKind.OPEN_CLUSTER, 15.0),
        dso("m27", TargetKind.PLANETARY_NEBULA, 15.2),
        dso("m28", TargetKind.GLOBULAR_CLUSTER, 11.2),
        dso("m29", TargetKind.OPEN_CLUSTER, 7.0),
        dso("m30", TargetKind.GLOBULAR_CLUSTER, 11.0),
        dso("m31", TargetKind.GALAXY, 178.0),
        dso("m32", TargetKind.GALAXY, 7.6),
        dso("m33", TargetKind.GALAXY, 62.0),
        dso("m34", TargetKind.OPEN_CLUSTER, 35.0),
        dso("m35", TargetKind.OPEN_CLUSTER, 28.0),
        dso("m36", TargetKind.OPEN_CLUSTER, 12.0),
        dso("m37", TargetKind.OPEN_CLUSTER, 24.0),
        dso("m38", TargetKind.OPEN_CLUSTER, 21.0),
        dso("m39", TargetKind.OPEN_CLUSTER, 32.0),
        dso("m41", TargetKind.OPEN_CLUSTER, 38.0),
        dso("m42", TargetKind.NEBULA, 66.0),
        dso("m43", TargetKind.NEBULA, 20.0),
        dso("m44", TargetKind.OPEN_CLUSTER, 95.0),
        dso("m45", TargetKind.OPEN_CLUSTER, 110.0),
        dso("m46", TargetKind.OPEN_CLUSTER, 27.0),
        dso("m47", TargetKind.OPEN_CLUSTER, 30.0),
        dso("m48", TargetKind.OPEN_CLUSTER, 54.0),
        dso("m49", TargetKind.GALAXY, 8.9),
        dso("m50", TargetKind.OPEN_CLUSTER, 16.0),
        dso("m51", TargetKind.GALAXY, 11.0),
        dso("m52", TargetKind.OPEN_CLUSTER, 13.0),
        dso("m53", TargetKind.GLOBULAR_CLUSTER, 12.6),
        dso("m54", TargetKind.GLOBULAR_CLUSTER, 9.1),
        dso("m55", TargetKind.GLOBULAR_CLUSTER, 19.0),
        dso("m56", TargetKind.GLOBULAR_CLUSTER, 7.1),
        dso("m57", TargetKind.PLANETARY_NEBULA, 2.5),
        dso("m58", TargetKind.GALAXY, 5.4),
        dso("m59", TargetKind.GALAXY, 5.1),
        dso("m60", TargetKind.GALAXY, 7.2),
        dso("m61", TargetKind.GALAXY, 6.0),
        dso("m62", TargetKind.GLOBULAR_CLUSTER, 14.1),
        dso("m63", TargetKind.GALAXY, 12.3),
        dso("m64", TargetKind.GALAXY, 9.3),
        dso("m65", TargetKind.GALAXY, 10.0),
        dso("m66", TargetKind.GALAXY, 8.7),
        dso("m67", TargetKind.OPEN_CLUSTER, 30.0),
        dso("m68", TargetKind.GLOBULAR_CLUSTER, 12.0),
        dso("m69", TargetKind.GLOBULAR_CLUSTER, 7.1),
        dso("m70", TargetKind.GLOBULAR_CLUSTER, 7.8),
        dso("m71", TargetKind.GLOBULAR_CLUSTER, 7.2),
        dso("m72", TargetKind.GLOBULAR_CLUSTER, 5.9),
        dso("m73", TargetKind.OPEN_CLUSTER, 2.8),
        dso("m74", TargetKind.GALAXY, 10.2),
        dso("m75", TargetKind.GLOBULAR_CLUSTER, 6.0),
        dso("m76", TargetKind.PLANETARY_NEBULA, 2.7),
        dso("m77", TargetKind.GALAXY, 6.9),
        dso("m78", TargetKind.NEBULA, 8.0),
        dso("m79", TargetKind.GLOBULAR_CLUSTER, 8.7),
        dso("m80", TargetKind.GLOBULAR_CLUSTER, 8.9),
        dso("m81", TargetKind.GALAXY, 25.7),
        dso("m82", TargetKind.GALAXY, 11.2),
        dso("m83", TargetKind.GALAXY, 11.2),
        dso("m84", TargetKind.GALAXY, 5.0),
        dso("m85", TargetKind.GALAXY, 7.1),
        dso("m86", TargetKind.GALAXY, 7.4),
        dso("m87", TargetKind.GALAXY, 7.2),
        dso("m88", TargetKind.GALAXY, 6.9),
        dso("m89", TargetKind.GALAXY, 4.2),
        dso("m90", TargetKind.GALAXY, 9.5),
        dso("m91", TargetKind.GALAXY, 5.4),
        dso("m92", TargetKind.GLOBULAR_CLUSTER, 11.2),
        dso("m93", TargetKind.OPEN_CLUSTER, 22.0),
        dso("m94", TargetKind.GALAXY, 11.0),
        dso("m95", TargetKind.GALAXY, 7.4),
        dso("m96", TargetKind.GALAXY, 7.1),
        dso("m97", TargetKind.PLANETARY_NEBULA, 3.2),
        dso("m98", TargetKind.GALAXY, 9.5),
        dso("m99", TargetKind.GALAXY, 5.4),
        dso("m100", TargetKind.GALAXY, 6.9),
        dso("m101", TargetKind.GALAXY, 28.8),
        dso("m102", TargetKind.GALAXY, 5.2),
        dso("m103", TargetKind.OPEN_CLUSTER, 6.0),
        dso("m104", TargetKind.GALAXY, 8.9),
        dso("m105", TargetKind.GALAXY, 4.5),
        dso("m106", TargetKind.GALAXY, 18.2),
        dso("m107", TargetKind.GLOBULAR_CLUSTER, 10.0),
        dso("m108", TargetKind.GALAXY, 8.3),
        dso("m109", TargetKind.GALAXY, 7.6),
        dso("m110", TargetKind.GALAXY, 17.4),
        dso("ngc_6543", TargetKind.PLANETARY_NEBULA, 0.33),
        dso("omega_centauri", TargetKind.GLOBULAR_CLUSTER, 36.3),
        dso("eta_carinae_nebula", TargetKind.NEBULA, 120.0),
        dso("tarantula_nebula", TargetKind.NEBULA, 40.0),
        dso("lmc", TargetKind.GALAXY, 646.0),
        dso("smc", TargetKind.GALAXY, 320.0),
        dso("north_america_nebula", TargetKind.NEBULA, 120.0),
        dso("jewel_box", TargetKind.OPEN_CLUSTER, 10.0),
        dso("double_cluster", TargetKind.OPEN_CLUSTER, 60.0),
        dso("n47_tucanae", TargetKind.GLOBULAR_CLUSTER, 43.8),
        dso("centaurus_a", TargetKind.GALAXY, 25.7),
        dso("hyades", TargetKind.OPEN_CLUSTER, 330.0),
        dso("coma_star_cluster", TargetKind.OPEN_CLUSTER, 275.0),
        dso("coathanger", TargetKind.OPEN_CLUSTER, 60.0),
        dso("helix_nebula", TargetKind.PLANETARY_NEBULA, 25.0),
        dso("sculptor_galaxy", TargetKind.GALAXY, 27.5),
        dso("blue_snowball_nebula", TargetKind.PLANETARY_NEBULA, 0.33),
        dso("ghost_of_jupiter", TargetKind.PLANETARY_NEBULA, 0.33),
        dso("saturn_nebula", TargetKind.PLANETARY_NEBULA, 0.4),
        dso("ngc_2903", TargetKind.GALAXY, 12.6),
        dso("rosette_nebula", TargetKind.NEBULA, 78.0),
        dso("veil_nebula", TargetKind.NEBULA, 180.0),
        dso("ngc_1433", TargetKind.GALAXY, 6.5),
        // Albireo
        double("star/j193036+275736", 3.1, 4.7, 34.4),
        // Mizar
        double("star/j132400+545548", 2.2, 3.9, 14.4),
        // Almach
        double("star/j020336+421948", 2.3, 5.0, 9.6),
        // Cor Caroli
        double("star/j125548+381912", 2.9, 5.6, 19.3),
        // Epsilon Lyrae, the Double Double: each pair
        double("star/e_lyrae", 5.0, 5.2, 2.3),
        // Castor
        double("star/castor", 1.9, 3.0, 5.5),
        // Izar
        double("star/izar", 2.6, 4.8, 2.9),
        // Rigel
        double("star/rigel", 0.1, 6.8, 9.5),
        // Polaris
        double("star/polaris", 2.0, 8.7, 18.2),
        // Antares
        double("star/antares", 1.0, 5.4, 2.6),
        // Algieba
        double("star/algieba", 2.4, 3.6, 4.7),
        // Acrux
        double("star/acrux", 1.3, 1.6, 4.0),
        // Mintaka
        double("star/j053148-001800", 2.2, 6.8, 52.0),
        // Alnitak
        double("star/j054048-015624", 1.9, 3.7, 2.3),
        // Rasalgethi
        double("star/j171424+142324", 3.5, 5.4, 4.6),
        // Achird
        double("star/j004912+574912", 3.5, 7.4, 13.4),
        // Porrima
        double("star/j124124-012700", 3.5, 3.5, 3.0),
        // Tegmine
        double("star/j081200+173900", 5.1, 6.2, 6.0),
        // Alula Australis
        double("star/j111800+313224", 4.3, 4.8, 1.9),
        // Zubenelgenubi
        double("star/j145100-160224", 2.8, 5.2, 231.0),
        // Acrab
        double("star/j160524-194836", 2.6, 4.9, 13.6),
        // Algedi
        double("star/j201800-123224", 3.6, 4.3, 378.0),
        // Alrescha
        double("star/j020148+024536", 4.1, 5.2, 1.8),
        // Sheliak
        double("star/j184948+332136", 3.5, 6.7, 45.0),
        // Winnecke 4
        double("dso/m40", 9.7, 10.1, 53.0),
    )
