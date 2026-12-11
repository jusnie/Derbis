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
