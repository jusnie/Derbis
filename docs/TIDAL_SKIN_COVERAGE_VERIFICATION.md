# TIDAL whole-app skin coverage

## What was audited and fixed
The TIDAL selection already routed Home, Explore, Collection, main player, dock, playlist heroes, Settings and annual Recap. Remaining inconsistencies came from shared descendants still treating TIDAL as the generic Prism/Liquid Glass skin.

| Area | Source coverage and change | Native coverage |
| --- | --- | --- |
| Root Material theme | Explicit TIDAL colors, opaque neutral containers, bundled Inter typography and compact shapes; no Anton display-font inheritance | Shared control host and live skin switching |
| Shared cards, fields, filters and icon tiles | TIDAL-first neutral surface/gradient/corner policies; selected white pills with black text; no purple wash or glass-color fallback | Actual shared primitives at normal/large text |
| Home and navigation | Existing dedicated TIDAL routes retained; residual generic artwork corners and playing-badge contrast corrected | Home and main player |
| Explore, Collection, Favorites and genre descendants | Existing production controllers and TIDAL routes retained; shared shape/type/color corrections apply to their generic children | Explore, Collection and playlist detail |
| Search and discography | Existing controller/actions retained; shared field/filter/card styling now inherits TIDAL type/material; badge foreground remains readable on white | Search at normal/large text |
| Artist | Removed generic floating portrait frame and immersive body tint; bold name, neutral Follow pill; stacked actions at large text prevent character wrapping and readable Play control | Actual Artist overlay with original local portrait/catalog fixture, normal/large text |
| Albums and playlists | Confirmed `skinMediaColors` already selects neutral TIDAL colors before artwork-derived colors; preserve existing TIDAL hero/action routing | Actual Album overlay and playlist detail |
| Detail mini-player | TIDAL-first branch in the production artist/album dock replaces generic glass/cyan treatment with opaque neutral chrome and a dotless white progress strip; preserves open/toggle/resolving state | Captured inside actual Artist/Album overlays |
| Queue | Black TIDAL-only page/rail instead of hardcoded blue/artwork wash; neutral toggle/indicator/Clear controls, compact cards and bounded scrollable header at large text. Preserve selection, move, remove, queue spaces and playback callbacks | Actual Queue overlay, normal/large text; large-text transport accessibility assertion |
| Default expanded lyrics | Same timing/translation/furigana/calibration/verse-share/seek/transport engine; TIDAL uses Inter, black backdrop, no inactive-line blur/scale treatment and opaque 48dp floating actions | Production Lyrics overlay, normal/large text |
| Settings and audio | Prior section simplification/monochrome behavior retained; shared Material typography, shape and sheet improvements apply when TIDAL is selected | Production Settings and Audio panel |
| Listening Insights and Recap | Existing TIDAL-only recap routing and Receipt preserved; shared Material corrections apply to surrounding UI | Recap and empty state |
| Your Sound, output hub, sleep timer, radio, Jam, standard dialogs | Source-checked palette/Material/shared-surface paths; benefit from central TIDAL policy fixes. Intentional artwork, semantic/live status colors and service logos are not globally desaturated | Not all optional flows independently exercised |
| Theme/skin editors, external login/permission/share UIs | Other-skin previews and third-party/system-owned screens intentionally retain their own appearance | No claim of restyling external UI |

## Isolation
- New visual decisions are conditional on `DerbisIsTidal` or the explicit `TidalPaletteId`; existing other-skin branches/defaults remain in place.
- Root Material shapes now invalidate on entering/leaving TIDAL, preventing its corners from sticking after a live switch.
- A local normalization check against pre-task revision `29b9923` confirms that disabling the new TIDAL branches reproduces the entire original `DerbisApp.kt` exactly, apart from module visibility required to host its actual production composables in the debug audit. Playback/search/provider logic was not rewritten.
- The existing non-TIDAL body of `AlbumNowPlayingDock.kt` also remains byte-for-byte identical to baseline; only a TIDAL early dispatch and imports were added.
- Four pre-existing dirty Home/i18n/ViewModel files were preserved and excluded from commits.

## Verification status
- Initial revision `8524187`: Android debug build and 105 isolated JVM/source-contract tests passed (0 failures/errors/skips). Native capture ran all 20 scenarios: 19 passed; the shared-chrome scenario failed on the debug event label after entering Pixel. Its actual palette was Pixel with non-TIDAL shapes; Pixel typography intentionally remounts the fixture subtree. Updated the harness to validate actual palette/Material shapes and select remaining skins using their real buttons instead of relying on resettable fixture-local state.
- Initial native images were reviewed. They exposed hardcoded queue purple controls, crowded large-text queue transport and a generic detail mini-player; the follow-up TIDAL-only fixes above address those findings.
- Revision `9a66ab1`: Android build succeeded; all 107 isolated JVM/source-contract tests and all 20 native scenarios passed. All seven skin-switch captures were produced, including returning from Pixel/Default to TIDAL. Native screenshots confirmed neutral queue controls and detail docks. Review prompted one further large-text refinement: stack artist Follow above transport and reduce the queue header's bounded area from 40% to 25% to leave more track-list space.
- Final production revision: `3571a45`.
- Native workflow: https://github.com/jusnie/Derbis/actions/runs/49089656569.
- **Final result: SUCCESS.** Android debug APK built. 107 isolated JVM/source-contract tests passed with 0 failures, errors or skips. All 20 native fixture scenarios passed, including the shared filter callback, live palette/shape switching, normal text and five 1.8× text scenarios at a narrower viewport. Android fatal/verification-error checks passed for each scenario.
- Retrieved 96 bounded evidence files into `.report/tidal-coverage/native-3571a45/`. Reviewed normal descendants and the revised large-text Artist/Queue captures. Follow is no longer split across characters; queue playback controls remain visible and the header scrolls separately from upcoming tracks. At the deliberately constrained 320dp/1.8× setting, some existing track metadata still ellipsizes/wraps; this is not a claim of pixel-perfect large-text layout everywhere.
- Local gallery `.report/tidal-coverage/index.html` contains 27 actual Android captures, including seven skin-switch results. Browser smoke check at 390px: all 27 tabs/images loaded, no page-script errors and no horizontal page overflow. This checks the evidence viewer, not Android layout.
- Local `git diff --check`, Python capture-script syntax and non-TIDAL root/dock source-isolation checks passed.

This is a source audit plus isolated regression/native fixture validation, not exhaustive end-to-end validation of every optional integration. Native media callbacks are probes, not actual audio, account authorization, catalog freshness or persistence proof. No release was created and nothing was installed on the user's phone.
