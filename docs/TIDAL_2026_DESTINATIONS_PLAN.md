# Tidal 2026 destination plan (before implementation)

## Evidence and limits

Reviewed May 28, 2026 iOS Home capture in https://design.lazyweb.com/company/tidal:
black canvas, bold title, circular account control, pill filters, square artwork,
two-column four-card sections, View all, floating navigation. Reviewed March 11
Android Home/dock reference: https://www.reddit.com/r/TIdaL/comments/1rr9y8n/tidal_android_update/ .
The May capture has no active song; retain the confirmed opaque Android combined
dock when playing. These are different platforms/dates, not one verified build.
Official GitHub Android/iOS repos expose SDKs, not the full shipping application.
No complete dated 2026 mobile Collection/Explore reference was verified after
additional searches. Collection and Explore below are explicitly **Derbis
adaptations of the verified visual language**, not claimed pixel-identical copies.
Do not substitute old screenshots, desktop screens or Dribbble concepts as proof.

## Destination and feature mapping

- Home note -> real Home. Explore compass -> real Explore. Search -> real Search.
  Collection glyph -> real Library. Remove the misleading notification bell.
- Keep four real default destinations. No inert Upload or fake notifications inbox.
  Keep custom tab order/icons/shortcuts and accessible labels.
- Home: circular settings menu, retaining Search + overflow actions, real For-you /
  Collections pill selection. Collections filters the real existing feed order;
  do not relabel algorithmic recommendations as staff picks or invent uploads.
- Collection: dedicated black, typographic category list and square-art playlist
  previews; favorites, recent and activity shortcuts. Reuse the EXISTING library
  controller for category selection, search, sort, layout, multi-select, local
  files, imports, playlist creation/deletion and detail/back handling. Do not
  replace it with a reduced static alternative or bypass request nonces.
- Explore: dedicated header, search launcher, functioning discovery shortcuts,
  two-column categories, fresh releases and access to existing mix tools. Reuse
  provider loading/error/empty state, genre/detail overlays, radio, Jam, playback,
  favorites, share, album and add-to-playlist callbacks.

## Implementation boundaries

New Tidal-only components plus guarded dispatch in existing controllers. Do not
modify other skins or the unrelated dirty home/i18n/YouTube Music ViewModel work.
No new backend, accounts, notification service, upload service, catalog or fake
explicit/quality badges. All user-facing labels reuse the localization catalog.

## Acceptance checklist

- Consistent 16dp gutters, 2dp square-art corners, white/gray text, black surfaces,
  quiet circular controls and opaque floating dock. No facet/glass/fan-art leakage.
- At least 48dp targets; no horizontal viewport overflow; one-column large type,
  ellipsized/wrapping localized text; accessible roles, selected states and IDs.
- Real filter changes, category callbacks, search/settings, shortcuts and back.
- Regression tests for Tidal-only routing and preserved shared controller actions.
- Native debug APK build + isolated regressions. Capture actual production
  components with scene identity assertions at normal and 1.8x font scale.
- Exercise new controls in native fixtures and inspect resulting PNG/XML evidence.
  Distinguish component/callback integration checks from full app/network/audio
  E2E. Reuse existing real playback audits where feasible; do not claim unrun flows.
- Present native captures of Home, Collection and Explore; document all deliberate
  unsupported-feature adaptations and remaining verification limits.

## Detail continuation refinement

After initial implementation review: continue the square-art/black/white language
into playlist and album hero slots and media actions, not Prism's accent-line hero.
Retain caller-owned play, shuffle, save/download, subtitle and secondary actions.
Use measured destination header height (including wrapped 1.8x titles), not a fixed
normal-type spacer. Home consolidates Search, Settings, Jam and Theme into one
circular menu to match the verified header silhouette without losing controls.
