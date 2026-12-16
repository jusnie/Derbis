# Whole YouTube Music skin reference plan

## Owner request and boundaries

Recreate the selected `sametdkmen/youtube_music_clone` visual language across the **whole YouTube Music skin**, not a player-only demo. Reference revision: `4c6b2f64ff036712828967a66bbc910b5b49e173`. The source supplies Home and player only. Search, Explore, Library, artist, album/playlist, Queue and lyrics are explicitly complementary Derbis screens, not exact screens supplied by that repository.

Independently implement layout/geometry. GitHub reports no detected source license: do not import its Dart, artwork, bundled YouTube fonts or logo assets. Retain Derbis branding and existing live media/provider integration. Do not migrate data, accounts or preferences. Preserve the Apple skin, Apple Music 13, Liquid Glass, TIDAL, Spotify and unrelated Home working-tree changes. In particular do not edit the already-dirty `YouTubeMusicHomeViewModel.kt` or shared Glass Home work.

## Implementation sequence

1. Record source dimensions and map all existing YouTube-only routes. Existing skin already has Compose components for Home/Explore/Search/Library/artist/media; reuse those live controllers, not a second app or canned feed.
2. Align shared YouTube-only design tokens/chrome: black/teal fields, translucent rounded chips, compact headers, three bottom tabs (Home/Explore/Library), Search reachable from headers, avatar entry point, coherent list/cards. Keep Search selected state meaningful without adding a fourth reference tab.
3. Rebuild Home information hierarchy: pinned mood chips, four-row Quick Picks carousel, two-row Listen Again cards, playlist recommendations; retain real remote shelves, refresh/retry/loading and continuation. Expose the same stateless production body to native fixtures.
4. Give the YouTube player the reference's dedicated safe-area blue-to-black scene: centered Song/Video toggle, 30dp art/metadata insets, artwork height 41% of the viewport, metadata, horizontally scrollable like/comment/save/share/download/radio actions, seek/duration and five transport controls. Real callback wiring; never invent likes/comments counts. Keep Queue and lyrics reachable without an unrelated generic player dock. Responsive/large-text overflow must scroll rather than clip. Preserve video, collapse and artwork morph integration.
5. Carry the same visual treatment into existing Search, Explore, Library, artist and album/playlist components. Add YouTube-only Queue and lyrics presentation where shared generic layouts would otherwise leak. Preserve queue ordering, selection, downloads, synced lyrics/seek, translations and timing tools.
6. Add source/pure regression tests plus an isolated native audit covering destinations, empty/loading/failure, callbacks, navigation, player modes, queue and lyrics, large text and landscape. Reuse the stable pinned emulator and original local fixture artwork; capture actual Android screens and show them in a fresh preview. UI fixtures do not prove live account/provider/persistence/audio E2E.

## Reference checklist

- Home: three tabs; logo/wordmark left, Search/avatar right; sticky 32dp mood chips; Quick Picks four-row horizontal pages; Listen Again two-row square artwork cards; horizontally scrolling playlist shelves.
- Player: safe area; 144x32 Song/Video segment; gradient stops 0.2/0.35/0.5/1 using deep blue to black; artwork horizontal inset 30dp, height 41% viewport, radius10dp; metadata inset30dp; action pills; white-thumb light seek; elapsed/total at25dp; shuffle/previous/white-circle play/next/repeat; bottom breathing room about8% viewport.
- Icons and functional controls remain original/Material-licensed. Reference labels/data are localized through existing Derbis strings; no made-up engagement numbers or hardcoded duration.
