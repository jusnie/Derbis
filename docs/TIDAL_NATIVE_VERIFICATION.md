# Tidal destination skin — verified implementation

## Final evidence

- Verified app source: `bc2fd9f54c1c07402a22476c2543a4c0c447e6bc`.
- Android audit: https://github.com/jusnie/Derbis/actions/runs/48954911417
- Job/check: `150570550197`; **success**, 23m53s.
- Optimized debug APK assembled; **54 tests passed**, no failures/errors/skips.
- All **11 independent native scenes passed**, at normal/large text and player
  landscape. Every capture asserts the actual Compose scene identity.
- All 22 before/after-interaction scene runtime logs were checked: no fatal
  exception or verification error.
- 113 bounded native evidence files retrieved to the ignored local report folder
  `.report/tidal-home/native-bc2fd9f/`. Screenshots are not added to Git.

The plan was written before implementation in `TIDAL_2026_DESTINATIONS_PLAN.md`.

## What changed

Home now follows the verified newer Home language: black canvas, bold title,
circular menu, square artwork, four-card previews and full-list browsers.
For you / Derbis Collections are real filters. Search, Settings, Jam and Theme
remain available through real callbacks. No invented Uploads or Staff Picks.

Collection has a dedicated Tidal-language overview, while the existing production
`DerbisLibraryScreen` retains category requests, query/sort/layout/selection,
imports, local files, downloads and playlist/artist/album destinations.

Explore has a dedicated search launcher, fresh-release grid, categories and mix
controls. The existing Explore controller still owns provider state, mood/release
and genre overlays, radio/Jam and media callbacks. The default compass correctly
means Explore, not notifications; custom dock icons/order are preserved.

Playlist/album hero slots, Favorites and genre descendants use the same neutral
square-art language instead of falling through to the expressive/facet treatment.
Large text uses one-column artwork, measured destination headers and stacked
Favorites actions. Detail Back controls are neutral rather than cyan. Artwork and
card shapes read the active palette rather than caching Tidal corners across a
skin change.

## Test breakdown

| Isolated regression class | Passed |
| --- | ---: |
| Spotify Classic player | 26 |
| Shared player policy | 6 |
| Tidal player | 7 |
| Tidal Home | 8 |
| Tidal destinations | 7 |
| **Total** | **54** |

These are isolated regressions, not a claim that the entire repository test suite
was run. Destination tests include routing/behavior-preservation contracts; native
interaction probes provide the complementary runtime checks.

## Native interactions verified at both 1.0× and 1.8×

- Home component host: play/pause, next metadata, four tab selection/callbacks,
  circular menu, Settings callback, both feed-filter selected states, full
  collection browser, collection ID callback and dismissal.
- Actual Library controller: Songs → original catalog → Android Back; Favorites
  → original tracks → Android Back; production dock → actual Explore controller.
- Actual Explore controller: Show all → populated new-release destination →
  Android Back; production dock → actual Library controller.
- Production playlist detail: normal/large native captures and scene/fatal checks.
- Production Tidal player: portrait, landscape and large-type captures and checks.

Visual review caught and fixed a real nested-horizontal-scroll Songs crash and a
large-text Shuffle word break. A separate Home probe false-negative was corrected:
Compose exposes selected state on the pill's semantic parent, not its text child.
The final run is green after these fixes, not merely a successful APK build.

## Visual references and verification limits

Verified references are May 28, 2026 iOS Home and March 11, 2026 Android Home/dock.
See the plan for source links and platform differences. No complete dated 2026
Collection/Explore reference was verified. Their layouts and detail continuation
are explicitly **Derbis adaptations**, not claimed exact official replicas.

All music names and artwork in captures are original deterministic test inputs.
Home is a stateful production-component host; Collection/Explore use actual local
controllers with injected catalog state; playlist detail is a direct-host fixture.
This does **not** verify live-provider results, actual audio, account integration,
imports/downloads or the complete production app router end to end.

The ignored native review gallery contains eight fresh normal/large views plus
scroll, Songs, Favorites, release and menu PNG links. Browser delivery was checked
at 390px and 1440px: eight images and all 24 PNG links loaded, no page overflow or
script errors. Browser gallery checks are not substituted for Android evidence.

Unrelated dirty Home/i18n/YouTube Music ViewModel work was preserved.
