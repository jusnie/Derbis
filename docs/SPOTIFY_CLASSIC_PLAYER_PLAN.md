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

Plan recorded; implementation and validation in progress.

## Reference recheck / refinement

Re-read upstream `Typo.kt` rather than guessing Spotify typography: Classic actually uses Poppins Medium, 18sp semibold titles, 13sp artists, 13sp/16sp header text and 23sp bold lyrics. The first implementation used Derbis's existing Spotify type sizing; the refinement scopes the same upstream bundled, OFL-licensed Poppins face to the Classic player only and corrects those sizes. Upstream's artwork gaps use the measured info height; the refinement does that too. User-enabled portrait Canvas uses the existing gated MotionArtworkLayer full-bleed behind the player and shows a small cover by metadata, while disabled/unavailable motion retains static artwork. No playback or network code is transplanted. Native captured results pending.

First hosted build `48492258524`: production Kotlin compilation succeeded and 54/56 selected tests passed (including all 12 new Classic tests). Two pre-existing LyricsPlaybackClockTest failures blocked APK/capture: backward convergence expects 10100 but existing signed-step implementation returns 10152; constructing the oversized DerbisUiState in a plain JVM produces ClassFormatError (too many signature arguments). Neither failure is suppressed or relabeled as passing. The audit now uses Gradle --continue and runs native capture if an APK was produced even when that independent regression gate is red. This preserves evidence and avoids changing shared timing behavior just to make a visual audit green.

Native run `48495318217` (ae59f7e): production APK built, 55/57 tests passed (13/13 Classic); the same two shared clock/JVM failures remain. Six native hosts launched without logged fatal errors. Manual inspection rejected the initial capture evidence: top captures raced image decoding/insets and the supposed bottom-lyrics images still showed the player. The fixture script now waits for settling, swipes twice, and **asserts the Lyrics heading is actually visible**, rather than equating launch success with UI coverage. API export uses one manifest annotation to avoid GitHub dropping blobs after its ten-annotation-per-step limit. Further wiring review preserves artwork gestures when Spotify has a Flow visual-mode preference, uses fullscreen rather than legacy artwork-flip lyrics for Classic, locks transport/seek direction to LTR, observes audio-rendering-only changes in player projection, and cancels the lyric manual-scroll release timer when a new drag starts. These refinements require another native run.
