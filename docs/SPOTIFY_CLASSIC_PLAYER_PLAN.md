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
