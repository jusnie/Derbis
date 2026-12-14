# Whole existing Apple Music skin audit

The user explicitly corrected player-only scope. This pass covers the existing Apple skin across Home/editorial shelves, Explore, Search (empty/results/filters), Library/categories, albums/playlists/artists, bottom tabs and mini-player, Queue, lyrics and Settings. Preserve the existing design rather than replace it with a different Apple generation. Preserve TIDAL and unrelated dirty Home/i18n/ViewModel files.

## Plan before implementation

1. Inventory real production routes and Apple-specific primitives; audit touch labels/targets, large text, narrow windows, light/dark theme, loading/empty/failure handling and callback routing.
2. Fix verified problems at Apple-owned primitives first; shared files get Apple-only branches, not global restyling.
3. Extend the native host to render those actual production destinations with original local data. Stateful probes must distinguish fixture callback validation from live provider, persistence and audio E2E. Use deterministic editorial state at a production content boundary, not a replacement Home mockup.
4. Run JVM regression suites plus a native whole-skin matrix (ordinary, compact/large text, light theme, empty/loading/failure). Check fresh window identity and crashes, exercise filters, navigation, queue/settings actions and row menus where supported. Inspect screenshots and iterate on real defects.
5. Present a gallery spanning the skin, not a single player capture. Report uncovered paths honestly rather than call the app wholly verified.

## Confirmed source findings

- Shared Apple song rows force 56dp while stacking scaled title/artist text; they can clip at large accessibility fonts. Make content-driven minimum-height rows.
- Apple song/album rows use unlabeled 38/44dp overflow targets. Give them localized More labels and full 48dp targets, preserving independent row/menu callbacks.
- Apple pill actions force 44dp height, and long labels are unbounded inside equally weighted half-width rows. Allow vertical growth, bound/ellipsize labels and preserve disabled semantics.
- The Apple bottom tab bar forces 62dp height around scaled labels. Keep the ordinary minimum but let content grow.

Further findings and native verification will be recorded as the audit proceeds.
