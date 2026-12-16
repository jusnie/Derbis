# Whole YouTube Music skin reference plan

## Owner request and boundaries

Recreate the selected `sametdkmen/youtube_music_clone` visual language across the **whole YouTube Music skin**, not a player-only demo. Reference revision: `4c6b2f64ff036712828967a66bbc910b5b49e173`. The source supplies Home and player only. Search, Explore, Library, artist, album/playlist, Queue and lyrics are explicitly complementary Derbis screens, not exact screens supplied by that repository.

Independently implement layout/geometry. GitHub reports no detected source license: do not import its Dart, artwork, bundled YouTube fonts or logo assets. Retain Derbis branding and existing live media/provider integration. Do not migrate data, accounts or preferences. Preserve the Apple skin, Apple Music 13, Liquid Glass, TIDAL, Spotify and unrelated Home working-tree changes. In particular do not edit the already-dirty `YouTubeMusicHomeViewModel.kt` or shared Glass Home work.

## Implementation sequence

1. Record source dimensions and map all existing YouTube-only routes. Existing skin already has Compose components for Home/Explore/Search/Library/artist/media; reuse those live controllers, not a second app or canned feed.
2. Align shared YouTube-only design tokens/chrome: black/teal fields, translucent rounded chips, compact headers, three bottom tabs (Home/Explore/Library), Search reachable from headers, avatar entry point, coherent list/cards. Keep Search selected state meaningful without adding a fourth reference tab.
3. Rebuild Home information hierarchy: pinned mood chips, four-row Quick Picks carousel, two-row Listen Again cards, playlist recommendations; retain real remote shelves, refresh/retry/loading and continuation. Expose the same stateless production body to native fixtures.
4. Give the YouTube player the reference's dedicated safe-area blue-to-black scene: an audio-only Song identity pill (the reference has Song/Video, but Derbis deliberately does not expose video playback), 30dp art/metadata insets, artwork height 41% of the viewport, metadata, horizontally scrollable like/comment/save/share/download/radio actions, seek/duration and five transport controls. Real callback wiring; never invent likes/comments counts. Keep Queue and lyrics reachable without an unrelated generic player dock. Responsive/large-text overflow must scroll rather than clip. Preserve collapse, artwork morph and motion-art integration; do not change the existing audio-only product policy.
5. Carry the same visual treatment into existing Search, Explore, Library, artist and album/playlist components. Add YouTube-only Queue and lyrics presentation where shared generic layouts would otherwise leak. Preserve queue ordering, selection, downloads, synced lyrics/seek, translations and timing tools.
6. Add source/pure regression tests plus an isolated native audit covering destinations, empty/loading/failure, callbacks, navigation, player modes, queue and lyrics, large text and landscape. Reuse the stable pinned emulator and original local fixture artwork; capture actual Android screens and show them in a fresh preview. UI fixtures do not prove live account/provider/persistence/audio E2E.

## Reference checklist

- Home: three tabs; logo/wordmark left, Search/avatar right; sticky 32dp mood chips; Quick Picks four-row horizontal pages; Listen Again two-row square artwork cards; horizontally scrolling playlist shelves.
- Player: safe area; 144x32 Song/Video segment in the reference; Derbis intentionally adapts this to a Song-only identity; gradient stops 0.2/0.35/0.5/1 using deep blue to black; artwork horizontal inset 30dp, height 41% viewport, radius10dp; metadata inset30dp; action pills; white-thumb light seek; elapsed/total at25dp; shuffle/previous/white-circle play/next/repeat; bottom breathing room about8% viewport.
- Icons and functional controls remain original/Material-licensed. Reference labels/data are localized through existing Derbis strings; no made-up engagement numbers or hardcoded duration.

## Implemented surface map

- Home: `YouTubeMusicHomeContent` feeds `YouTubeMusicHomeBody`; live feed chips, continuation, reload and preview requests remain in the existing view model. Four-row quick picks precede a two-row personal listening shelf. Recommendation shelves use ordinary square artwork cards rather than the previous large community panels.
- Chrome: three reference destinations; Search remains the header action. Derbis mark stays original, with no imported YouTube logo or bundled font. Scaled navigation and song rows can grow vertically.
- Player: YouTube-only header, metadata and horizontal action pills; real favorite, comments, playlist, share, download and radio callbacks. Dedicated seek and five-control transport. Artwork sizing uses the 41% reference proportion with width/cap limits, with a scrollable portrait layout and two-column landscape. Motion artwork remains optional. Queue and Lyrics are reachable in the header overflow; the extra bottom footer was removed in the follow-up fidelity correction. Download remains in the action shelf.
- Search, Explore, Library, artist, album and playlist: retain existing YouTube-specific production routes, live data, media heroes and functional controls under the shared YouTube palette; these are complementary adaptations, **not** newly discovered reference screens.
- Queue: dedicated flat black shell with real shared row identity, selection, swipe removal, reorder/accessibility actions, playlist/download selection, save/clear, undo, continuous radio, Jam and output controls. Current-song context and playback transport remain available.
- Lyrics: dedicated neutral-charcoal screen using shared playback clock, offsets, line-seek, translation/romanization/furigana, calibration and lyric-share selection. Options and queue callbacks remain available. The user's explicit Spicy lyrics preference still takes precedence.

## Reproduction and evidence scope

Workflow: `.github/workflows/youtube-whole-skin-audit.yml`; capture scripts: `.github/scripts/capture-youtube-whole.{sh,py}`. Debug-only fixtures host the same production Home body, destination controllers, player, QueueOverlay and LyricsOverlay. Capture normal, 1.8x font, landscape, empty/loading/failure and selected interaction probes. Local original generated artwork/lyrics are used: these checks do not establish live-provider, account, persistence, download-success or audio-playback E2E, nor pixel identity with unrelated reference artwork.

## Initial verification result (historical, before player/queue correction)

- Production build/JVM run: https://github.com/jusnie/Derbis/actions/runs/49689548565, production revision `3baedcecbad9c153f66634aa4be36c0b54ee9f40`. APK build passed; isolated regression suite **136 tests / 0 failures / 0 errors / 0 skipped**. The first native capture pass was 31/32: the audit searched for “Retry” instead of the actual localized “Try again” button. This was a selector defect, not a disabled retry callback.
- Corrected capture-only run: https://github.com/jusnie/Derbis/actions/runs/49693451842, audit revision `b492bdf56cc595c593ed16b7487c311d938090a8`, explicitly reusing the **exact APK** from the build run above. **32/32 native scene/interaction checks passed**, with **33 PNG/native XML pairs**. Production Kotlin did not change between these runs.
- Native scope: Home, empty/loading/failure Home, Search/results/artists, Explore, Library/empty/songs, album, playlist, artist, player, queue, lyrics; selected 1.8x font variants; player/lyrics landscape; navigation, mood chip, retry, queue radio and lyric-seek callback probes.
- Eight protected player source files are byte-identical to the task baseline `f364e9f5`: `AppleMusicPlayer.kt`, `AppleSkinReferencePlayer.kt`, `AppleSkinArtworkPalette.kt`, `MeltPlayer.kt`, `LiquidGlassPlayer.kt`, `PlayerDeck.kt`, `PlayerDeckSheet.kt`, `PrismPlayer.kt`. Shared routing additions are guarded by `DerbisIsYouTubeMusic`.
- Local evidence (ignored, not committed): `.report/youtube-whole-skin/native-final/`; generated capture gallery `.report/youtube-whole-skin/index.html`; nine-screen overview `youtube-whole-native-overview.jpg`; protected file hashes `protected-player-check.json`. The gallery combines the capture-only run's native evidence with the build run's explicitly separate JVM results.

These are fixture/controller presentation checks, **not** live-provider/account/persistence/audio E2E. The source reference's Home/player structure is adapted rather than claimed as pixel-identical: Derbis retains its branding, music-only policy, real action labels instead of fabricated engagement counts, optional mini-player, and queue/lyrics access.

## Player and queue follow-up

The owner rejected the initial player/queue fidelity. The earlier 136 JVM / 32 native results above establish the initial destination coverage, not visual acceptance of that player. See [the correction audit](YOUTUBE_PLAYER_QUEUE_FIDELITY_AUDIT.md) for the source geometry, actual seek defect found by the audit, correction details, intentional differences and fresh verification. The corrected queue has a compact top transport and output in a sheet rather than a duplicate large bottom player/persistent volume controls.

Fresh follow-up verification: [49701434531](https://github.com/jusnie/Derbis/actions/runs/49701434531), production `8037ecea`, **144 JVM tests / 0 failures; 21/21 refreshed native checks, 31 PNG/XML pairs**. An independent native-raster verifier passed seven seek states and measured artwork/progress/transport landmarks against the pinned player reference. The audit first caught and corrected a real final-pointer-UP seek defect (90% target committed 86.8%). These checks do not claim full-image identity or a source-exact queue; see the linked audit for the measurements, negative controls and limitations.
