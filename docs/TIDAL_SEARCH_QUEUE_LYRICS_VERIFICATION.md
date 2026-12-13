# TIDAL Search / Queue / expanded lyrics correction

## Scope and reference boundary
This follow-up supersedes the generic-layout approach for these three surfaces in `TIDAL_SKIN_COVERAGE_VERIFICATION.md`. The previous pass fixed palette inheritance but did not reproduce their mobile layout structure. The new code is reference-led, TIDAL-only presentation around the existing production controllers.

Research and implementation order are recorded in [the plan](TIDAL_SEARCH_QUEUE_LYRICS_PLAN.md). Official TIDAL support and actual mobile captures were browsed. Some mobile captures do not expose a version/date; these are not represented as an independently verified, pixel-exact October 2026 app. The public `listen.tidal.com/search` fetch failed, so no authenticated TIDAL session or personalized live account was inspected. No converter software was downloaded, and no third-party catalog/artwork was bundled into production.

## Changes
| Surface | Before | Correction | Production behavior retained |
| --- | --- | --- | --- |
| Search field | Generic rounded multi-tool field with lyric/voice/recognition controls squeezing text | White rectangular field, black glyphs/text, clear action; voice, recognition and lyric-search toggle in a real overflow menu | Existing speech launcher/permission handling, query updates, keyboard submit, clear and navigation callbacks |
| Search content | Personalized hint chips and generic recommendation cards; large artwork-backed top result | Flat recent/song/top-result rows, circular artist rows, restrained category tabs and white selection | Existing results, filters, pagination/retry, albums/playlists/discography, track menus, multi-selection and playlist dialogs; no replacement catalog or invented results |
| Queue | Large endless/current cards, mode pills and full-size transport/volume dashboard; little room for songs | Compact current-track header, flat Next Up list, explicit remove and drag handle, small footer transport and dotless seek strip; queue management/output behind overflow | Same backing entries, swipe removal, drag reorder, accessibility move actions, queue-space target IDs, save/clear/undo/endless, track actions, selection/bulk actions and shared playlist dialogs |
| Expanded lyrics | Apple-derived word karaoke, large slider, floating utility column and volume panel | Dedicated TIDAL track header/overflow, large **line-level** emphasis, quiet dark artwork-colored backdrop and compact auto-hiding transport | Existing clock/offset calculations, verse seek, calibration callback, translation/romanization/furigana, bounded verse-sharing model, favorite, queue and advanced options. Manual scrolling pauses auto-follow before resuming |

Explicit user-selected Spicy lyrics remain an intentional customization. The default TIDAL route no longer enters `AppleMusic13FullscreenLyrics`.

## Isolation
- TIDAL-only dispatches in `DerbisApp.kt` and `SearchDiscography.kt`; no changes to the original non-TIDAL branches.
- Local normalization against pre-follow-up revision `51e3bac` **passed**: removing only the new TIDAL dispatches/conditions and its added glyph import exactly reproduces the entire baseline `DerbisApp.kt`. Removing only the TIDAL artist-row dispatch/import reproduces baseline `SearchDiscography.kt` exactly.
- The four unrelated dirty Home/i18n/ViewModel files remain untouched by this work and excluded from commits.

## Verification
- Production revision: `cbeaec1`.
- Workflow: https://github.com/jusnie/Derbis/actions/runs/49103847046.
- **Android build and workflow succeeded.** All **113 isolated JVM regressions** passed (zero failures/errors/skips); all **23 normal/large-text native fixture scenarios** passed. The workflow exported 117 evidence files, including 36 native PNGs and runtime/accessibility evidence.
- Visually inspected Search results, Queue and expanded lyrics at normal size and 1.8× font scale on a narrower viewport. Queue transport remains visible; Search tabs scroll, track labels ellipsize, and large lyric lines wrap with the active verse visible.
- Screenshot gallery on port 4207 prioritizes the three corrected surfaces, their menus and large-text captures, followed by other destinations and skin-switching evidence. All 33 gallery tabs loaded/decoded at a 390px browser viewport with zero page errors and no horizontal page overflow. The preview is an evidence browser, not a browser reimplementation of the Android app.
- Expanded native coverage includes deterministic Search empty/results/artist-filter fixtures, search utility-menu accessibility, queue remove/save/clear callback probes and lyric sharing-menu accessibility, in addition to existing destinations and skin switching.
- Local Python syntax, Kotlin syntax parsing for the new presentation/test/fixture files, source-isolation checks and `git diff --check`: passed. The repository's main app file has the same pre-existing parser grammar limitations as baseline; Android Kotlin compilation is authoritative.

Native fixtures use original local art/text and production UI components. They are not live-provider, account authorization, playback/audio, queue persistence or full search-query E2E validation. No release or phone installation is implied.
