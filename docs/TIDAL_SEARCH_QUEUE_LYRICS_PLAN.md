# TIDAL search, queue and expanded lyrics correction

## Why another pass
The previous audit normalized colors/type but retained generic Search/queue and Apple-derived lyric structure. The user's correction asks for actual reference-led layouts, not another recolor. Scope is TIDAL only; preserve other skins and the four pre-existing dirty Home/i18n/ViewModel files.

## Browsed references
- TIDAL official Search: https://support.tidal.com/hc/en-us/articles/115005840529-Search-using-the-iOS-app — existing query/results flow.
- Actual mobile search capture: https://www.reddit.com/r/TIdaL/comments/1hgq81e/results_in_the_tidal_search_bar_will_now_show_a/ — white rectangular query field, black search/clear glyphs, horizontally scrolling text category tabs with white selected pill, circular artist art and flat rows.
- Official Queue: https://support.tidal.com/hc/en-us/articles/360004182777-Play-Queue — Now Playing/Next Up, reorder handle on Android, remove, overflow save/clear.
- Mobile queue screenshot reproduced at https://www.audfree.com/tidal-music/tidal-recently-played.html — compact current-track header, flat Next Up list, removal at row end and small bottom transport. This capture is not independently dated 2026.
- Mobile lyric flow: https://mobbin.com/explore/flows/ee6d600e-1434-47a5-9894-0685e1f35b57 — compact artwork/title/artist header card with overflow, large line-highlighted text, artwork-darkened backdrop and compact transport. Capture version/date is not exposed.
- Official lyrics: https://support.tidal.com/hc/en-us/articles/4404289436433-View-lyrics — line (not word) highlighting, manual scroll, Android back navigation.
- 2026 redesign reporting https://piunikaweb.com/2026/05/06/tidal-ios-music-player-redesign-rolling-out/ — square artwork/artwork-colored player; notes expanded lyric view still line-by-line. Do not represent older captures as verified exact 2026 builds, or use desktop queue screenshots as mobile layout truth.

## Implementation plan
1. TIDAL-specific clean white Search field, restrained category tabs and flat result/recent rows; use the existing query/filter/results/pagination and action controllers, not a static replacement. Move voice/recognition/lyric utilities out of the text-entry area while preserving access.
2. TIDAL queue presentation dispatched from the existing queue state/selection/reorder engine: compact title/current track; a single scrolling Next Up list; explicit remove/reorder affordances; save/clear/endless/selection actions remain accessible without large generic cards or a volume panel dominating the page.
3. TIDAL expanded lyrics routed to a dedicated presentation using the existing clock/offset/seek/translation/furigana/calibration/share machinery: track header with back/overflow, large line-level highlighting, no Apple karaoke/slider/floating utility column. Transport is compact and auto-hides to prioritize lyrics; options retain advanced functions. Do not fake provider credits.
4. Add isolation/source tests, production debug captures and native action probes; review normal/large text and actual screenshots before handoff. Evidence is component-fixture validation, not live-provider/audio/account E2E.
