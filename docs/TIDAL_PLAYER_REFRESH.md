# Tidal player refresh

## Scope

Original Derbis TIDAL-style presentation, not a claim of pixel parity with a
particular TIDAL app release. No TIDAL account connection or invented quality,
lossless, bitrate, artist-audience or playback claims. Spotify stays unchanged.

## First pass

- Quiet near-black surface; small cyan accents only for selected states.
- Localized source header, real album/artist, collapse and existing More sheet.
- Square artwork with 6dp corners, using the existing stage and gesture slots.
- Strong 28sp/34sp title with two-line ellipsis, 16sp navigable artist credits,
  and a real favorite toggle alongside metadata.
- Existing progress/buffer/seek/error slot and playback callbacks.
- White circular 72dp play control; 48dp minimum secondary touch targets;
  shuffle/repeat toggle semantics, repeat-one glyph and active-state dots.
- Unboxed, captioned action row from existing dock actions. Keep lyrics, queue,
  visual-mode and download/remove callbacks, busy/disabled/toggle state and
  descriptions. Keep engagement content after the actions.
- Responsive two-column landscape at >=700dp when aspect ratio and font scale
  allow it. Narrow screens and large type use one scrollable column. No fixed
  player height and no negative artwork measurements.

## Verification

Added `TidalMusicPlayerTest` for geometry, bounds, font scaling and callback/
accessibility contracts. Local Kotlin syntax parsing, workflow YAML parsing,
shell syntax and whitespace checks pass. No local Java/Android SDK is available,
so these are not Android compile proof.

Added debug-host `tidal` routing to the existing original deterministic visual
fixture, without changing Spotify fixture behavior. Dedicated
`tidal-player-audit.yml` compiles production, runs Tidal + Classic + shared-policy
regressions and captures portrait, landscape and compact/large-type views using
`capture-tidal-player.sh`. Existing lyrics-clock failures remain visible in their
original workflow; this separate focused suite does not change or suppress them.

Native build, runtime captures and visual review for this revision are pending.
Any browser design preview is labeled as such and is not evidence of native
rendering, audio playback or navigation. Fixture captures also use a paused
track and inert host state, so they are not playback/navigation E2E.

## Home refresh and corrected routing verification

The Tidal skin inherited the shared Prism home header/hero, rounded/glass album
cards and fan-art collections. Add a scoped `TidalHome.kt` renderer family and
route only Tidal through it from existing home renderers:

- localized bold Home header, search/settings, optional real Jam/Theme Studio;
- real-track editorial hero, square-corner artwork, white play/pause/resolving disc;
- 1/2/3-column shortcut pages based on width and font scaling;
- restrained square album/track shelves and circular artists, preserving tap,
  long-press, current-track indication and actual artwork;
- flat collection covers from real collection tracks (no fan rotation), bolder
  section titles, quiet genre buttons and a neutral near-black canvas.

Do not replace the home feed: visibility/order, pull refresh, user settings,
empty/loading logic, navigation and backend data remain with existing callers.
Do not edit the unrelated GlassMusicHomeScreen/i18n/home-ViewModel dirty work.
Add `TidalHomeTest` and compact/large-type debug captures of the production home
components. The home host uses original paused fixtures and inert callbacks;
it is not full-feed or navigation E2E.

### Audit false positive found by visual inspection

Run `48845286230` at `60c89e0` compiled, passed 38/38 focused tests and passed its
basic capture checks. **However, visually reviewed portrait and large-type PNGs
show the shared artwork-melt player, NOT the Tidal scene.** Its `source.txt` was
only the host's declaration, not evidence of the actual composable. Do not use
those images as verification of the new Tidal player or publish them as its
preview. Evidence is retained locally in `.report/tidal-player/native-60c89e0/`.

The root `DerbisSkinManagesLayout` override forced Tidal to the generic Derbis
deck despite the requested Tidal visual mode. Fix the Tidal skin's visual-mode
policy to select TidalMusic, exempt it from that root override and allow its
responsive scene in side-by-side panes. Preserve no-track/video/radio fallbacks.
Add explicit policy regression coverage, updating the previous Tidal-retains-
saved-mode assertion to the new skin-owned policy (other skins unchanged).

The native capture script now asserts an actual Compose resource-id marker
before scrolling (`tidal-player-scene` / `tidal-home-header`), as well as the
existing accessibility/error checks. A host label alone can no longer pass the
wrong renderer. The markers are test tags, not spoken accessibility labels.

Local new/changed Kotlin syntax and shell/YAML/whitespace checks pass.
HomeStudioStyles has pre-existing tree-sitter parse limitations around soft
keyword `open`; the only change there is the scoped Tidal background branch.
Android compile and corrected-scene/home captures for this revision are pending.
