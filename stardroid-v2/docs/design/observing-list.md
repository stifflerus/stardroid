# Detailed Design: Telescope Targets and Star Party Mode

**Status: built, first cut.** Decision: **D152** (proposed). Builds on the Tonight sheet
([tonight-sheet-redesign.md](tonight-sheet-redesign.md), D151).

## 1. Why

The Tonight sheet names planets, showers and one pick. Someone with a telescope wants a list:
the clusters, nebulae, galaxies and doubles that are well placed tonight, when each is best, and
only the ones their telescope and sky can really show. Star party mode turns that list into a
game: a random playlist, one target at a time, with the map guiding to each as Find does.

## 2. The list and its timing (`:core:events`, `ObservingList.kt`)

- **What is on it.** `OBSERVING_TARGETS` in `:core:catalog` (`ObservingTargets.kt`): all 110
  Messier objects, the catalog's other bright deep-sky objects, and 25 classic doubles, by catalog
  id. Left out: objects no eyepiece shows as described (Willman 1, IC 1101, the Horsehead without
  a filter, a nebula with no magnitude). The table carries what the catalog doesn't load yet: the
  kind, a DSO's size (`dso.csv`'s `size_arcmin`, issue 1428) and a double's component magnitudes
  and separation. Names, positions and magnitudes come from the catalog (`observingTargets`, one
  batched `searchHits` query). `ObservingTargetsTest` in `:data:generator` checks every id against
  `source-data/`.
- **Windows.** `targetWindows(night, location, targets)` samples each target every 10 minutes
  across the dark part of tonight's `NightWindow` and keeps the longest run at least 20° up, if
  it lasts 30 minutes. Nebulae, galaxies and planetaries need astronomical darkness; clusters
  nautical; doubles only the Sun down. Each window has its start, end, the time it is highest,
  and the altitude and azimuth then. Sorted by that best time.
- **Wording.** As a planet's row: `8:40 PM – 1:10 AM · best 10:55 PM, S 62°`, or
  `Up now until 1:10 AM · best …` once it is up. Times use the platform clock (`TonightWords`).

## 3. Telescope and sky (`TargetVisibility.kt`)

Two settings, both optional: the telescope's **limiting magnitude** (6–16, the faintest star it
shows from where it is used) and the sky's **Bortle class** (1–9). `canSee(target, gear)` is a
rule of thumb that errs towards showing a borderline object:

- A **double** needs both stars within the limit and a separation the aperture splits: the Dawes
  limit for the aperture implied by `limit ≈ 2.7 + 5·log10(D mm)`, but never under 1.5″ (seeing).
  The sky is ignored.
- Anything else needs its magnitude within the limit, less 1.0 for a nebula or galaxy and 0.5
  for a planetary or globular.
- Under a known sky, a nebula, galaxy, planetary or globular also needs a mean surface brightness
  no more than 3.0 mag/arcsec² fainter than the sky's (SQM-typical 21.9 at Bortle 1 down to 17.5
  at 9). A galaxy is judged by its inner half (half the diameter, half the light), which is what
  a bright sky leaves. Open clusters are seen as stars and skip this.

Checked against experience: M13 survives a Bortle 8 sky but not 9; M101 needs Bortle 3–5; M57
needs a limit of about 9.5. The settings live in `Settings` (`telescope_limiting_magnitude`,
`bortle_class`, and `observing_only_visible`, default on). With nothing set nothing is filtered.

## 4. The sheet

A "Telescope targets" section under Tonight's pick, above Coming up:

1. The gear line ("Telescope limit mag 12.5 · Bortle 5 sky", or an invitation) with Edit, which
   opens a dialog with the two sliders, Save, Clear and Cancel.
2. With gear set, a switch "Only what I can likely see" and how many it hides.
3. The first six targets, then "Show all N". Each row: name, kind and magnitude (a double's two
   magnitudes and separation), timing; a tap opens the info card, Find guides as a highlight's
   Find does, with Back returning to the sheet (D151p).
4. **Star party mode**, when any span has a target.

`ObservingViewModel` owns the list and the party, separate from `TonightViewModel` because the
party outlives the sheet. The sheet calls `refresh()` each time it opens.

## 5. Star party mode

The dialog offers the next hour, 2 hours, 3 hours or the rest of the night, each with how many
targets it would hold. A session runs from now, or from nautical dark if it isn't dark yet, to
the span's end or the night's. `starPartyPlaylist` keeps the shown targets up for at least 15
minutes of the session, shuffles them, and caps the list at one per 8 minutes (at most 30), so
it can be finished.

Start closes the sheet and guides to the first target with the search guide used for the Sun and
Moon (`SearchViewModel.selectById`, kept out of recent searches). A bar at the top of the map
shows "Star party · 3 of 12", the target, its timing and three buttons: **Guide me** (aim again,
after the user cancelled the guide), **Skip** and **Found it**. A target that has set by the time
it comes up is passed over. At the end the bar shows "You found N of M targets" and Done; its
close button ends the party at any time and clears the guide. The bar shows only over the map:
on Android on the map route, on iOS while nothing covers the map.

## 6. Not done yet / open

- **Analytics.** No new events: target Finds reuse `tonight_action` with action `find`, as
  highlights do. A party event (started, length, found) would need `PRIVACY_POLICY.md` updated.
- **Moon.** The list does not yet skip galaxies near a bright Moon, as the pick does.
- **Sizes from the catalog.** Once issue 1428 loads `size_arcmin`, the table's sizes go.
- **Translations.** The new strings are English only until the release pass (`tm translate`).
- No Compose UI tests (none exist for `:shared:ui`); the decisions are in tested plain functions.
