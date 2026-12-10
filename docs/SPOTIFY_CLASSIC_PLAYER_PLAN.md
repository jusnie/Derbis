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
