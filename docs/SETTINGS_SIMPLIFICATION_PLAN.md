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

## Validation result

Implementation commits: `d31b25e` (layout/routes/tests) and `3be5652` (CI diagnostics).

- Production Android Kotlin and the bounded test sources compiled on GitHub Actions.
- All 7 new overview and localization tests passed, covering the six-entry route model, all 14 existing destinations and all 41 app languages.
- Combined settings/search run: **30 tests, 29 passed, 1 failed**. This is not a green regression run.
- The unchanged `SettingsSearchCatalogTest.eq and canvas queries stay inside their real sections` failed at line 46. Its top-four category restriction excludes the existing `network.data_saver` Canvas keyword, and its subsequent assertion expects `design.canvas_quality`, which is absent from the current catalog. Neither search behavior nor that test was changed to conceal this mismatch.
- The search index, catalog and existing search tests are byte-identical to the pre-implementation `fbb490d` versions. A native baseline rerun was not performed.
- Source comparison verified the original detail-control block, category metadata, search-result routing and full support/footer actions are unchanged. Kotlin parsing introduced no new diagnostics; `git diff --check` passed.
- No Android emulator/device visual, interaction or accessibility testing has been performed. No APK release or PR merge was requested or performed.

CI: https://github.com/jusnie/Derbis/actions/runs/48031160262

The Canvas search-test/catalog mismatch remains an explicit follow-up, separate from feature retirement.


---

# Settings decluttering plan

Request: simplify the contents of Settings sections, not just their landing page,
and show the result. Preserve every functional preference and its persistence.

1. Keep the existing six destinations and search/category IDs. Remove repeated
   category descriptions from detail headers.
2. Replace always-visible choice-chip walls with a compact current-value row;
   tapping it opens an accessible, scrollable single-choice dialog.
3. Put explanatory toggle paragraphs behind an explicitly labelled information
   button. Keep current values and status summaries visible. Full help must be
   readable, scrollable, and localized through existing copy, not discarded.
4. Use explicit, named collapsible subsections for specialized settings (ambient,
   notch, automation, smart downloads, performance, diagnostics, service setup,
   DNS/proxy/compatibility and audio labs). Common controls remain first. Do not
   arbitrarily hide every Nth row or delete preferences. Search opens sections
   expanded so existing results stay reachable.
5. Use reusable disclosure/help primitives for consistency; retain 48dp targets,
   RTL, TalkBack expansion/selection semantics, and large-font wrapping. Network
   drafts live outside disclosure content; validation errors/results stay visible.
6. Preserve unrelated dirty Home/i18n/ViewModel work. Test policy and source
   contracts, build Android, and capture actual production Settings screens with
   original fixture state and interactive disclosure/choice/help probes.
7. Show a clearly identified native gallery, not a claimed working web replica.
   Record precisely what passed and any remaining audit limitations.

## Follow-up: black and white Settings
- Keep the simplified layout and every callback unchanged.
- Desaturate the Settings and Audio surfaces locally, including help/choice/server/AutoEQ dialogs (separate Android windows). Preserve alpha, text, gestures, focus and accessibility semantics.
- Do not mutate the global skin, artwork files, player, or Home colors.
- Cache the rendering paint; balance every offscreen canvas save with a restore.
- Re-run regression tests and all 16 native scenes, checking captured Settings surfaces contain only neutral pixels. Refresh the gallery from these native captures.

## Follow-up: clearer Settings vectors
- Replace the six overview category glyphs with an original, consistent rounded SVG family on a 24×24 grid, using a 2.2-unit stroke and generous internal spacing.
- Match search, close and the RTL-aware navigation chevron to the same family. Use white primary glyphs and quieter gray chevrons; preserve all labels, routes and touch targets.
- Keep editable SVG sources in `design/settings-icons` and use their exact path data in cached native Compose ImageVectors (no bitmap scaling or icon-font dependency).
- Verify SVG/native path parity and native Settings rendering, then refresh the black-and-white gallery.

## Follow-up: substantial icon redesign
- Replace the subtle outline-only revision with recognizable solid silhouettes: headphones, swatch fan, download tray, interlocking links, shield and support bubbles.
- Give the family deliberate optical balance and real negative-space cutouts. Use selective neutral secondary layers rather than adding more decorative strokes. Keep the 24dp icon slots and all interaction/layout behavior unchanged.
- Make editable SVGs authoritative. Generate Compose vectors preserving fill rules and alpha; add a deterministic `--check` and retain SVG/native regression coverage.
- Inspect the vectors at actual 24px size as well as enlarged. Build/test on Android, capture the actual overview and refresh the live gallery; no recolored or composited screenshots presented as native evidence.

## Follow-up: apply the icon family inside every Settings category
- Scope confirmed: every Settings category, not the rest of the app.
- Extend the original solid SVG family to preference-row symbols, subsection entries, audio tools, disclosures, navigation and dialogs. Cover Skins/Design/Home, Player/Audio/Lyrics, Downloads/Vault, Integrations/Network/Preferences/App and account controls. Preserve recognizable brand artwork and real launcher-icon previews.
- Replace references only in Settings-owned code and the Settings blocks of DerbisApp; do not rewrite global Material icons or shared playback/navigation components.
- Preserve callbacks, labels, icon slots, touch targets, state and RTL directionality. Keep the monochrome treatment.
- Keep SVG-to-Compose generation deterministic; add coverage proving detail pages no longer reference the old Material family. Capture both collapsed and expanded native sections and refresh the preview.
