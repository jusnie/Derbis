# Third-party notices

## SimpMusic Apple Music player UI

The Apple Music 13 portrait player in
`app/src/main/java/com/yasuda/derbis/ui/player/AppleMusicPlayer.kt` and the Apple Music 13 lyrics
surface in `app/src/main/java/com/yasuda/derbis/ui/DerbisApp.kt` adapt the visual structure of
SimpMusic’s `NowPlayingContentAppleMusic.kt`, `AppleMusicShared.kt`, `AppleMusicLyricsView.kt`,
`AppleMusicQueueView.kt`, and `FullWidthItems.kt`, from upstream revision
[`068d744`](https://github.com/maxrave-dev/SimpMusic/tree/068d74435f0cf0e8552af3da07879eafd328fea7).

- Project: [maxrave-dev/SimpMusic](https://github.com/maxrave-dev/SimpMusic)
- Copyright: SimpMusic contributors
- License: GNU General Public License, version 3.0
- Local changes: translated to Derbis’s Android Compose architecture and existing player-state/actions;
  retained Derbis’s discrete word-by-word lyric renderer rather than SimpMusic’s sweep renderer,
  while keeping the upstream queue’s flat song rows, source-style layout, and fixed bottom cluster.

Derbis is distributed under the GNU General Public License v3.0; the complete license text is available in the repository’s
[`LICENSE`](LICENSE).

## SimpMusic Classic / Spotify-style Now Playing

`SpotifyClassicPlayer.kt`, `SpotifyClassicPolicy.kt`, and the Spotify transport/seekbar in
`SpotifyPlayer.kt` adapt the visual structure and dimensions of SimpMusic Classic's
`NowPlayingContentSpotify.kt`, `PlayerControlLayout.kt`, and `ArtworkShape` from revision
[`5f4321aa`](https://github.com/maxrave-dev/SimpMusic/tree/5f4321aa05db535af1f6359f87eeceeb0fb82b3d).

- Copyright: SimpMusic contributors; Derbis adaptations by Derbis contributors.
- License: GNU General Public License v3.0 (see `LICENSE`).
- Local adaptations: existing Derbis playback/Canvas, lyrics clock and latency calibration,
  original sharing flow, translated labels, larger accessible touch targets, compact/wide layouts,
  and preservation of Derbis-only actions. Spotify green is retained; no Spotify-owned font or
  artwork assets are imported. Provider-specific voting/login features are not simulated.

### Poppins font used by Classic

`app/src/main/res/font/spotify_classic_poppins_medium.ttf` is the unmodified Poppins Medium
font bundled by the pinned SimpMusic revision above. It is used only by the Classic player.
Copyright 2020 The Poppins Project Authors (https://github.com/itfoundry/Poppins).
The font's embedded notice additionally credits Vietnamese localization to Vntype.Com &
FontZin.Com. Those embedded notices are preserved. The font is licensed under the
SIL Open Font License 1.1, **not GPL**; the full license and copyright are included in
`app/src/main/assets/licenses/Poppins-OFL.txt`.

The Spotify-skin expanded lyrics adaptation in
`ui/player/SpotifyClassicFullscreenLyrics.kt` additionally derives presentation from
SimpMusic `ui/component/FullscreenLyricsContent.kt`, `LyricsView.kt` (including the
Android sheet host and Classic line renderer), and `ui/theme/Typo.kt` at the same
pinned GPLv3 revision. Upstream SimpMusic contributors retain copyright. Derbis
adapts the UI to its own lyrics/provider/playback contracts; the optional renderer
and accessibility differences are recorded in `docs/SPOTIFY_CLASSIC_PLAYER_PLAN.md`.

`ui/player/SpotifyClassicLyricsLine.kt` further adapts the Classic-only
`LyricsLineItem`, `RichSyncLyricsLineItem`, `AnimatedWord`/`ShapedLyricsWord`
branches and `LyricText.kt` bidi alignment at that same GPLv3 revision.
The shared Derbis clock replaces upstream's separate wall-clock interpolation;
Classic's no-glow character-colour wipe, 4dp word flow, plain-line size crossfade,
subtitle colours and spacing are retained. Shaped-script handling is extended to
combining/non-Latin words; optional Japanese ruby remains a Derbis extension.

`ui/player/SpotifyClassicArtistCard.kt` adapts the below-lyrics artist
`ElevatedCard` from `NowPlayingContentSpotify.kt` at the same pinned revision:
250dp photo region, 8dp corners, scrim/section label, and solid artist metadata
panel. Artist identity lookup, loading/missing-photo placeholder and navigation
use Derbis services; no upstream photo or audience data is bundled.

## Phosphor Icons Bold — Classic player icons

The seven `app/src/main/res/drawable/ic_classic_*.xml` resources derive from
[Phosphor Icons](https://github.com/phosphor-icons/core), pinned to revision
`2b75f3ad12b420c9504ef05df8d2564a28f8500e`: Bold `info`, `headphones`, `list-plus`,
`queue`, `timer`, `share-network`, and `arrows-out-simple`. The SVG filled paths
are converted to Android VectorDrawable XML without changing their geometry;
queue keeps Android auto-mirroring. Copyright (c) 2023 Phosphor Icons, MIT.
The full copyright and permission notice ships in
`app/src/main/assets/licenses/phosphor-icons.txt`.
