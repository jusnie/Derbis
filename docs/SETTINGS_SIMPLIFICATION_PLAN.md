# Settings simplification — approved implementation

## Scope

The user approved the BitChord-inspired settings direction on 2026-10-30, explicitly without feature deletion. This first Android implementation simplifies navigation and the overview presentation. It does not retire features, migrate preferences, change defaults, copy BitChord code/assets, or change iOS.

## Navigation

The six overview entries preserve all fourteen existing destinations:

| Overview | Existing destination IDs |
| --- | --- |
| Playback & Audio | player, audio, lyrics |
| Appearance | skins, design, home |
| Downloads & Storage | downloads |
| Connections | youtube_music, integrations, jam |
| Backup & Privacy | backup |
| App & Support | system, network, app |

Single-destination entries open the existing page directly instead of adding an unnecessary one-row intermediate screen. Other entries open a compact list of existing pages. Language remains advertised on the overview under App & Support. Privacy here refers to existing backup/data controls, not a new privacy capability.

Search retains existing entry IDs, category IDs, aliases, build/device gates and original destination callbacks. Search navigation returns to the search results. Normal navigation returns to its parent overview section, then to Settings. The overview scroll state survives navigation; query changes reset it to the top.

## Presentation

- Two inset groups containing three overview rows each.
- Shared restrained icon slot, dividers, wrapping titles and at least 56dp row targets.
- Preserve skin colors and glass/pixel identity; remove decorative icon shapes only from the overview/category navigation rows.
- Root rows omit long feature inventories. App & Support retains a short language/preferences hint. Skin selection displays the current skin on its category row.
- Keep all existing detail-page controls, studios, defaults and preferences intact. The overview footer shows only the version; all existing support, source and exit actions remain on the existing App detail page.
- New overview labels follow the app-selected language, not merely the Android system locale.

## Validation

Add route-coverage and localization tests. Check the source diff for untouched preference/search/detail behavior and parse changed Kotlin. Run native unit tests if Java/Android tooling is available; otherwise explicitly report that compilation and device validation remain outstanding.

Manual acceptance before release: all remaining skins, narrow screens, large font scales, RTL, search-to-detail/back, root-to-section/detail/back, external audio/YouTube routes, single-destination sections, process recreation, downloads/backup actions and language changes. Native screenshots/performance are not established by static source tests.

## Deliberately separate follow-ups

Detailed control regrouping (including a unified Customize page), choice-page redesign and iOS alignment require a follow-up review of the first native result. This change does not duplicate existing studio routes or turn the feature-removal audit into deletion approval.
