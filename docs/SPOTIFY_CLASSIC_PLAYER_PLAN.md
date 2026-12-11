# Spotify skin / SimpMusic Classic player

Approved scope: Spotify skin's music Now Playing only. Preserve all existing actions, settings, playback, downloads, other skins, radio and video fallbacks. No production lyrics are fabricated.

Reference: maxrave-dev/SimpMusic, GPLv3, revision 5f4321aa05db535af1f6359f87eeceeb0fb82b3d. `now_playing_style_spotify` is labelled Classic. Main references: NowPlayingContentSpotify.kt, PlayerControlLayout.kt and ArtworkShape in Theme.kt. Read the reference again before changing geometry instead of approximating from memory.

## Implementation sequence

1. Route Spotify normal music to a dedicated Classic presentation. Reuse Derbis artwork/Canvas/gesture slots and all existing view-model callbacks. Leave old fallback presentation available.
2. Match reference anatomy: centered two-line header; 20dp side insets; square artwork/4dp corners; adaptive minimum-30dp artwork gaps; title/artist/favorite; layered seekbar; 96dp transport with 72dp play disc; compact icon actions. Keep 48dp accessible hit regions even where upstream uses smaller targets. Retain Spotify green as skin identity.
3. Put the real lyrics card below the player, not inside the artwork: 8dp corners, 15dp padding, 300dp scrolling lyric viewport, current-line highlighting, user-scroll hold, tap-to-seek only for timed lines, provider/sync footer, translation when enabled, share selection, track offset controls and existing fullscreen lyrics. Loading/unavailable/untimed lyrics remain honest states. No fake provider-voting action.
4. Preserve Derbis-only controls below/in overflow. Info, output, comments, queue, add-to-playlist and retained dock actions must all have real destinations. Reuse existing share/fullscreen infrastructure rather than a second lyrics provider/player.
5. Add geometry, timing/seek, state and wiring tests. Build production Kotlin and APK on hosted Android tooling. Capture production composables on an emulator with explicitly labelled deterministic original fixtures (not a browser rendering and not playback E2E). Inspect portrait, bottom card, loading/empty/untimed, large text and landscape. Fix observed clipping and spacing before reporting.

## Accuracy limits

Source adaptation and native Derbis captures are not proof of pixel equality with a running upstream app or official Spotify. Report exactly what was built/captured and any remaining mismatch. Third-party notices must record the pinned source and local adaptations. No Spotify-owned branding/font assets are imported.

## Status

Implementation pushed. Native fixture rendering reviewed; see final validation below. Shared lyrics-clock regression gate remains red and live playback/Canvas E2E is not claimed.

## Reference recheck / refinement

Re-read upstream `Typo.kt` rather than guessing Spotify typography: Classic actually uses Poppins Medium, 18sp semibold titles, 13sp artists, 13sp/16sp header text and 23sp bold lyrics. The first implementation used Derbis's existing Spotify type sizing; the refinement scopes the same upstream bundled, OFL-licensed Poppins face to the Classic player only and corrects those sizes. Upstream's artwork gaps use the measured info height; the refinement does that too. User-enabled portrait Canvas uses the existing gated MotionArtworkLayer full-bleed behind the player and shows a small cover by metadata, while disabled/unavailable motion retains static artwork. No playback or network code is transplanted. Native captured results pending.

First hosted build `48492258524`: production Kotlin compilation succeeded and 54/56 selected tests passed (including all 12 new Classic tests). Two pre-existing LyricsPlaybackClockTest failures blocked APK/capture: backward convergence expects 10100 but existing signed-step implementation returns 10152; constructing the oversized DerbisUiState in a plain JVM produces ClassFormatError (too many signature arguments). Neither failure is suppressed or relabeled as passing. The audit now uses Gradle --continue and runs native capture if an APK was produced even when that independent regression gate is red. This preserves evidence and avoids changing shared timing behavior just to make a visual audit green.

Native run `48495318217` (ae59f7e): production APK built, 55/57 tests passed (13/13 Classic); the same two shared clock/JVM failures remain. Six native hosts launched without logged fatal errors. Manual inspection rejected the initial capture evidence: top captures raced image decoding/insets and the supposed bottom-lyrics images still showed the player. The fixture script now waits for settling, swipes twice, and **asserts the Lyrics heading is actually visible**, rather than equating launch success with UI coverage. API export uses one manifest annotation to avoid GitHub dropping blobs after its ten-annotation-per-step limit. Further wiring review preserves artwork gestures when Spotify has a Flow visual-mode preference, uses fullscreen rather than legacy artwork-flip lyrics for Classic, locks transport/seek direction to LTR, observes audio-rendering-only changes in player projection, and cancels the lyric manual-scroll release timer when a new drag starts. These refinements require another native run.

Settled native review `48498176463` (9eaa5c5): APK/production Kotlin builds and all 13 Classic tests pass; selected suite remains 55/57 because of the same two pre-existing shared clock/JVM failures. Downloaded all 35 evidence files through the manifest and **manually inspected** the settled portrait player, timed bottom lyrics/current-line contrast and provider/footer, untimed lyrics (all white/no invented highlight), searching state, and 320dp/1.5x text bottom card. Original fixture artwork is now visible. Large text wraps inside the card; the intentional 300dp nested list clips at its scroll boundary, not into the provider footer. Landscape also renders the artwork/info two-column layout and real lyrics; however the two-swipe script overshoots the heading in the short viewport, causing the strict heading assertion to fail although the list and footer are visible. Adjust capture to one swipe in landscape and rerun; this is a harness correction, not an excuse to mark the run green. Existing larger Derbis touch targets and provider-specific omissions remain intentional adaptations, not a pixel-identical claim. Playback/phone listening and user-enabled live Canvas remain unverified by these paused fixtures.


## Final validation

Code revision: `8d40244152a68b51df6ed46c56311a8660a4e4bc`.
Hosted evidence: https://github.com/jusnie/Derbis/actions/runs/48501472708

- Android Kotlin compilation and audit APK assembly completed. All **13/13 Classic tests** pass. Selected regression total: **55/57**; the same two existing `LyricsPlaybackClockTest` failures described above remain. The overall job is therefore **failure**, not green.
- The **native capture step succeeded for all six configurations**, including the corrected landscape heading assertion. No `FATAL EXCEPTION` or `VerifyError` was found in any of the six per-fixture AndroidRuntime logs. This is a fixture/render assertion, not a pixel-match assertion.
- Manually opened the final native PNGs, including portrait artwork/metadata/transport, synced lyrics with highlighted current line and provider footer, loading, unavailable/change-lyrics, unsynced lyrics, 320dp width with 1.5x text, and landscape player/bottom card. Artwork is decoded before capture; the bottom captures now actually show lyrics. Long text wraps/ellipsizes as specified; smaller/landscape viewports scroll rather than overlapping the lyrics footer.
- All 35 screenshots/diagnostics are retrievable from the run's single `ARTIST_AUDIT_MANIFEST` annotation (Git blob IDs) and normal seven-day workflow artifact. Local inspection copies: `.report/spotify-classic/native-8d40244/`; large generated captures are intentionally not committed.
- This is a pinned-source Classic adaptation, **not certified pixel equality with a running SimpMusic instance**. Intentional differences: 48dp accessible targets, Derbis-specific actions kept, fullscreen icon rather than upstream's compact text button, honest loading/unavailable card, bounded tablet artwork, responsive landscape, and no fabricated provider voting/AI/account-only data. Existing engine, provider, queue/download/account implementations and other skins remain in place.
- **Not verified by this audit:** real device listening, live-provider lyric retrieval, running seek/share/fullscreen E2E, or enabled live Canvas playback. These fixtures use original generated cover/lyrics and paused 22-second state.

## Requested expanded-lyrics capture

User requested a native capture of what the Classic card's expand action opens, without a redesign. Run https://github.com/jusnie/Derbis/actions/runs/48531189995 (code `00948d3`) built the audit APK and captured the **existing production `LyricsOverlay`**, using the same original fixture cover/lyrics at paused 22s. The only production-source change is making that composable module-visible for the debug audit host; its rendering/behavior is unchanged. The debug host supplies inert callbacks and explicitly labels this a direct-host visual fixture, **not navigation/action/playback E2E**. No fabricated fullscreen implementation was substituted.

Manually inspected `spotify-classic-expanded-top.png`: default Derbis fullscreen lyrics, artwork backdrop, track header, emphasized current line, utilities, seek/transport/volume controls. Expanded-header/lyric accessibility assertion passed; expanded AndroidRuntime log is empty (no fatal). All seven native fixture captures succeeded. Selected tests remain **55/57**, with **13/13 Classic** passing and the same two pre-existing clock/JVM failures; the overall run is still red. Evidence manifest is in the run annotation; inspection copy `.report/spotify-classic/native-expanded-00948d3/`. The static screenshot gallery on port **4183** now includes the expanded capture first and explicitly distinguishes this existing default surface from the new Classic player/card.

## Approved correction: expanded Classic lyrics

User explicitly requested the missing SimpMusic expanded lyrics implementation. Re-read pinned `ui/component/FullscreenLyricsContent.kt` (1320 lines), `LyricsView.kt` (1427 lines) and `Typo.kt`, rather than treating the existing Derbis fullscreen view as a substitute. New Spotify-only default surface adapts their Android rectangular full-height sheet, 36dp/12dp header gutters, 45dp cover, Poppins 14sp semibold title/11sp artist, white 28dp heart/share/menu, 50dp lyric gutters, 23sp history/current vs 20sp future line sizing, LightGray/0.35 inactive ink, 12dp top/bottom line gaps, centered current-line scrolling, floating timing control, always-visible seek/time, 4-second auto-hidden 96dp transport and info/queue row, and the source's five-stop drifting palette gradient (6s angle / 8s offsets). Source deliberately gates its two-column fullscreen layout to Desktop; the Android adaptation keeps the Android page in rotation, not the desktop layout.

Derbis supplies real lyrics/word timings, translations/romanization/furigana, the shared offset-correct clock and seek, persisted calibration, favorite/shuffle/repeat/queue/info callbacks, and existing five-line share export. No upstream playback/network/provider implementation is copied. Existing options/version/latency sheets stay accessible, Spicy remains an explicit renderer option, and other skins continue to their existing renderers. Queue/info dismiss the full-height modal before invoking existing app destinations so they cannot open invisibly behind the modal. Reduced motion freezes the source's gradient; small/large-text headers put heart/share on a second row and short screens scroll the footer instead of starving the lyric viewport. Thumbnail/back/swipe dismiss the Android sheet. These accessibility/responsiveness differences are explicit; no pixel-identical claim.

Added pure line-focus and source/wiring regression tests. Audit now captures six expanded states (synced, loading, unavailable, untimed, 320dp/1.5x text, Android landscape), both the auto-hidden and tap-revealed transport, plus the existing six card/player configurations. Native compile/render and manual screenshot review are pending for this correction; prior expanded screenshots depict the old Derbis surface and must not be relabeled as the new adaptation.

First correction run `48742988059` (`e8cd0a8`) compiled/assembled, with **15/15 Classic tests** and **57/59 selected tests** passing (the same two shared clock/JVM failures). Manually inspected its two portrait screenshots: Poppins Classic header, dim 23/20sp history/future lines, white current line, palette gradient, floating timing, white 13sp timeline and both auto-hidden/revealed controls render natively. The harness then rejected a transient `UiTestAutomationBridge` null active root (no valid XML) rather than pretending that the image alone passed accessibility checks. Retry only fresh XML dumps, bounded to four attempts; retain the original failure evidence. Further source recheck corrects Android landscape sheet width (the source uncaps the host width even though the content keeps its Android layout), rich word-timed rows' 23sp size, 300ms expand/shrink controls with reduced-motion support, post-rewrap centering, and menu dismissal before switching modal/non-modal renderer. Normal-music-only gating preserves radio/video fallbacks. Add an event-level five-line sharing limit so stale checkbox enabled state cannot exceed it. These final refinements still require native rerun.

### Expanded Classic native verification — `0f438e2`

Hosted run [48747579643](https://github.com/jusnie/Derbis/actions/runs/48747579643), job `149854999218`, assembled the debug APK and **passed all 12 native capture configurations**: six expanded (synced, loading, empty, unsynced, 320dp/1.5× text, landscape) plus the existing six player/card configurations. **58/60 selected unit tests passed, including all 16 Classic tests.** CI correctly remains red for the unchanged `LyricsPlaybackClockTest` backward-drift assertion (10100 expected / 10152 actual) and `DerbisUiState` JVM signature `ClassFormatError`; neither was suppressed or relabeled as passing.

Downloaded all 24 native PNGs and reviewed the six expanded revealed-controls states. Portrait has the actual source-derived compact header, Poppins, 23/20sp line hierarchy, palette gradient and white seek/transport. Large-text reflows the header actions, wraps/centers the active line, and retains reachable playback controls. Loading/empty retain transport and show their real messages; unsynced lines remain uniformly white. Landscape uses the source's uncapped Android sheet width and stacked content, with a scrollable short-screen footer (info/queue below the initial viewport). The old default fullscreen has been replaced in the local gallery with these actual captures.

These are paused, direct-host production composables with inert fixture callbacks: evidence of rendering/accessibility-tree/no-fatal assertions, **not live provider, tap-to-seek, navigation, playback or share-export E2E certification**. Real action wiring is source-tested. All 24 PNG blob IDs were recovered from the annotation; the expanded evidence set pushed the single manifest past GitHub's 4096-character annotation limit, so trailing diagnostic IDs are truncated. The complete workflow artifact `spotify-classic-native-ui` (ID `16504890134`) remains the archive; the local recovered evidence is `.report/spotify-classic/native-0f438e2/` and the refreshed gallery is `.report/spotify-classic/viewer/`.

### Classic renderer correction (after user requested the actual lyric style)

The earlier fullscreen port still used `KaraokeWordTimedText`, imposed `1.35×`
leading, and left the bottom card on a different 23sp/white-subtitle row. Those
were not an exact adaptation of upstream Classic. New
`SpotifyClassicLyricsLine.kt` is now used by **both** card and expanded lyrics:

- Dedicated 23sp/20sp Poppins Bold plain-line crossfade, 12dp top/bottom spacing,
  white current/dim LightGray .35 history and future. Explicit text styles and a
  default `LocalTextStyle` remove inherited Material leading/letter spacing.
- Classic rich-sync 23sp `FlowRow`, 4dp gaps, dim .35 noncurrent words, .60 pending
  current-line words and linear per-character colour interpolation to white.
  Shaped/RTL words retain their glyphs and use a whole-word clipped wipe. No
  Derbis karaoke dependency, Apple blur/glow/scale or character-rise animation.
- Source-style 13sp romanization and yellow/dim-yellow translations aligned to
  the original text's bidi edge. Optional Derbis Japanese ruby is retained as an
  explicit opt-in extension (and retains that renderer's own leading).
- Derbis's offset-corrected playback clock drives progress directly; unlike an
  unconditionally running wall-clock tween this stops while paused, respects
  playback speed, and resets on seeks. End intervals follow next-word start then
  line end, estimating only an unknown final duration. No minimum-syllable floor.
- Card active lines now center rather than always anchoring at the top. Existing
  tap-to-seek, calibration, sharing and manual-scroll grace periods are retained.

Added regression cases for short-word wipe/clamping/backward seek, character
handover, final-word fallback, and source routing. Expanded the native audit
from 12 to 14 configurations with Latin/RTL rich-sync and translated fixtures.
Replaced oversized annotation manifests with a bounded manifest-blob reference
so the complete capture/diagnostic set can be recovered. Local Kotlin syntax,
shell syntax and whitespace checks pass; native compilation/captures pending.

### Dedicated renderer verification — `a715237`

[Hosted run 48759230462](https://github.com/jusnie/Derbis/actions/runs/48759230462),
job `149894562331`: debug APK assembled, **19/19 Classic tests pass**, **61/63
selected tests pass**. The only failures are the same shared backward-clock-drift
assertion and `DerbisUiState` JVM method-signature failure; overall CI stays red.
**All 14 native capture configurations pass**, confirmed from the complete runtime
log (not just the ten retained notices). The new manifest-blob transport recovered
all 89 capture/diagnostic files, including 28 PNGs, into the ignored local evidence
folder `.report/spotify-classic/native-a715237/`.

Reviewed native captures for the plain-line sheet, Latin rich-sync with yellow
translation, shaped Arabic/RTL rich-sync with right-aligned translation, card,
320dp/1.5× text, landscape and unsynced sheet. The rich Latin capture shows the
22-second playhead inside the word `watch`, with `We` white and following words
dim; Arabic retains joining and right-to-left wipe. The bottom card now has the
same dim history, smaller future rows and white current line as the sheet.
Short-viewport footer scrolling and large-text action reflow remain intentional
Android/accessibility adaptations. These paused fixtures verify presentation,
not live playback/provider/navigation/share E2E or animation smoothness; the wipe
math is unit-tested. The new local gallery is
`.report/spotify-classic/renderer-preview-a715237/`, separately served on 4184
with no-store headers; the original 4183 gallery entry point is also refreshed.

### Requested line-only Spotify song progress

Spotify Classic Now Playing and expanded lyrics explicitly disable the seekbar
thumb, both idle and dragging. The zero-size thumb leaves only the existing
continuous played/buffered track; the Slider retains its 48dp minimum touch area,
seek callbacks, elapsed time and accessibility semantics. The shared helper's
thumb remains enabled by default so Prism/other callers do not change. Added a
regression contract for both Spotify call sites and preserved seeking. Local
Kotlin syntax/whitespace checks pass; Android validation and refreshed native
screenshots are pending (the `a715237` gallery still shows the previous dot).

### Correct below-lyrics area to the upstream Artists card

The user identified the four generic icons *under* the lyrics card, not the
utility row under the transport. Upstream `NowPlayingContentSpotify.kt` lines
1479–1564 put an artist `ElevatedCard` there: 10dp gap, 8dp corners, #212121
surface, 250dp cropped artist photo with a scrim/15dp Artists label, followed by
15dp-horizontal/12dp-vertical artist name (18sp) and subscriber text (11sp) on a
solid panel. The old `SpotifyClassicRetainedActions` dock in that position was a
Derbis addition, not the Classic artist section.

Replace it with `SpotifyClassicArtistCard`. Resolve the primary credited artist
through the existing artist repository (including single-artist songs, which
`playerArtistHits` intentionally does not resolve as a multi-artist picker).
Reuse an already loaded profile only when its primary browse ID/name matches;
key asynchronous work by track/credit and retain cancellation on track changes.
Display a neutral person placeholder while loading/on misses, never the album
cover as an artist photo or fabricated audience figures. The card opens the real
artist destination. Keep engagement below the card. Preserve Download/remove
and visual-mode callbacks in Spotify's existing More sheet; lyrics and queue
already have dedicated visible controls. Other skins keep their action docks.

Add regression coverage for card ordering/geometry/navigation, removed dock,
retained More actions and stale-profile rejection. Add a native `artist` fixture
with a separate original portrait illustration and explicitly labeled fixture
metadata, plus a capture/assertion for the area below the lyrics. Local Kotlin
syntax/shell/whitespace checks pass. Android compile/test/capture pending; do not
label older preview screenshots as showing this correction.

### Artist correction verification and utility icon refresh

At `117da76`, hosted Android compilation/assembly succeeded and all 22 Classic
unit tests passed. Total isolated tests were 64/66: the two previously recorded
lyrics-clock failures remain. The native artist fixture passed its text and
accessibility checks; its actual top and below-lyrics PNGs were visually reviewed.
The complete capture job later failed `No accessible native controls` on another
fixture, so the overall audit remains red. Evidence: Actions run `48831939209`.

User subsequently requested cleaner vector icons and removal of the comment
button. Remove only Classic's comment control (do not delete the shared comments
feature). Replace audio details, headphones, playlist-add, queue, lyrics timing,
share and expand glyphs with original 24-unit Android vectors: transparent fill,
1.75-unit rounded strokes, 24dp utility / 20dp lyrics-toolbar optical sizes. Reuse
the matching glyphs in Classic fullscreen lyrics. Keep queue auto-mirroring,
localized accessibility descriptions, 48dp utility touch targets, real callbacks
and the system Cast route selector. Leave shared transport and other skins alone.
Add source/resource regression coverage. Local Kotlin parsing, XML geometry
checks and whitespace checks pass; native compile/capture for this icon refresh
must be checked separately. Any SVG review sheet is a vector-design preview,
not a new native Android screenshot.

### Replace thin custom glyphs with Phosphor Bold

User rejected the thin icon refresh and asked to find and show thicker SVGs.
Use the pinned MIT-licensed Phosphor Icons **Bold** family (revision recorded in
THIRD_PARTY_NOTICES.md), not a CSS stroke increase on the earlier originals.
Convert the seven upstream filled SVG paths losslessly to 256-unit Android
vectors. Retain existing rendered sizes, callbacks, queue mirroring and Cast;
comments stay removed. Include upstream MIT notice in app assets. Update the
resource contract test for the filled Bold family. The separate review sheet
shows actual SVGs at 24px plus enlarged views and the previous thin set; it is
not a native Android screenshot. Android verification for this revision pending.

### Clarification: iOS-like, not Phosphor Bold

User clarified “like ios”. Replace Phosphor Bold with original iOS-inspired
24-unit vectors: medium 2.25-unit rounded strokes, solid headphone cushions,
list/bullet queue, upward arrow exiting a rounded share box, and familiar
information/timing/diagonal-expand silhouettes. Do not bundle or claim Apple's
SF Symbols assets. Keep the current icon sizing, all callback/accessibility
contracts and queue mirroring. Comments remain removed. Remove the unused
Phosphor license/attribution for the replaced production paths; the historical
review page still identifies its original source. Update regression contracts.
The fresh design review compares the previous Bold family to these new vectors;
it is not a native capture. Native compile and capture for this revision pending.

### Touch-driven glyph motion, not pop/fade

User requested moving icons on touch, explicitly excluding pop/scale/fade.
`ClassicMotionIconButton` reads the named groups in the existing vector resources
and moves only their parts: information detail tilts inside its stationary ring,
headphones rock, playlist plus turns, queue lines slide in opposite directions,
the timer hand rotates inside a fixed case, share arrow travels upward inside a
fixed box, and expand arrows move diagonally apart. Resting geometry is unchanged.

Physical Press starts a finite 170ms outward/250ms return gesture; Release lets a
short tap complete, Cancel settles home in 110ms, and repeat touches restart it.
Semantic clicks without a physical Press also trigger the gesture. Button actions
run immediately on successful click, with no delay for animation. No touch scale,
alpha animation, ripple or idle loop. Preserve 48dp button targets, localized
labels, disabled behavior, mirrored RTL queue and existing callbacks. Honor both
the player animation setting and LocalAnimationsEnabled; disabling snaps home.
The system duration scale is honored by Compose Animatable. Cast remains native.
Both Classic utility/lyrics controls and expanded lyrics use the same component.

Add regression coverage for resting/clamped part transforms, stationary housings,
opposing queue/expand movement, shared use, reduced-motion and immediate-action
source contracts. Local Kotlin parsing, XML checks and whitespace checks pass.
Native compile/runtime verification for this revision is pending. The touchable
browser preview uses the same SVG groups, transform magnitudes and timing to
review the intended movement, but is not proof of Android touch execution.
