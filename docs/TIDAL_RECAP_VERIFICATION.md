# TIDAL scrolling recap

## Scope
Implemented only for the TIDAL skin. Open Listening Insights, then **Recap** beside **Receipt**, or use the header recap control. Other skins retain the original share-entry cards, Wrapped story routing and receipt defaults.

The recap is an original Derbis adaptation of the verified TIDAL Rewind 2025 scrolling pattern, not a claim of exact 2026 UI parity or a TIDAL account integration.

## Production behavior
- Black background, large year/listening totals, ranked artists/tracks/albums, biggest listening day and a January–December breakdown.
- Current-year label is “so far.” Calendar-year/YTD data comes from the existing `yearSnapshot` pipeline, not a rolling 365-day replacement.
- The TIDAL year picker includes recorded partial past years. Existing story-only callers keep their minimum-active-day rule. The optional **Watch your year** action respects that rule.
- Recap stays reachable even when the currently selected Insights period has no listening. Reopening it refreshes the current year; the cached year list is invalidated when changing between partial-year and story-only modes.
- Month totals use raw daily activity, not the weekly activity chart buckets. Future months and months without recorded activity are distinct. Missing records are never presented as proof of zero listening.
- **Share summary** uses the existing receipt image renderer, preview, share URI and gallery export with an explicit selected-year date range. Its generated furniture is monochrome; real artwork retains source colors. Ordinary Receipt and story export retain their default styles.
- Existing counting thresholds and 1,095-day detailed event retention are unchanged. No genres, global fan percentiles, account imports or playlist-generation claims were added.
- Missing-artwork initials, loading, empty, failed/retry and large-text states are supported. New action/disclosure copy has English fallback and Filipino translation; existing ranking/metric labels use the app's localization bundles.

## Validation
### First implementation
- Code revision: `058c3d0`.
- Native workflow: https://github.com/jusnie/Derbis/actions/runs/49016734020 — success.
- 95 isolated JVM regression tests, zero failures/errors.
- Six native fixture scenarios, zero failures: entry/year/scroll/share/story navigation; original Receipt; empty; loading; error/retry; narrow large-text layout.

### Final refinements
- Code revision: `94862ba`.
- Native workflow: https://github.com/jusnie/Derbis/actions/runs/49019219217.
- **Success:** 96 isolated JVM regression tests, zero failures/errors; all six native fixture scenarios passed.
- 44 bounded evidence files retrieved, including screenshots, accessibility hierarchies, native source descriptions and test results.
- Native screenshots reviewed for regular and large text, selected-year summary labels and the neutral summary-card treatment. Regular recap fixture has zero RGB channel difference; summary controls retain the existing near-black share-button foreground (maximum channel difference 5). Real artwork is intentionally not desaturated.

### Boundaries
Native captures host the production recap, Receipt composer and existing story with original local calendar-year fixtures and stateful navigation callbacks. They validate native layout and local interaction, not provider authorization, live catalog fetching, playback, database-history persistence, gallery-write success or delivery to another app. Pure tests cover month boundaries in Asia/Manila, calendar-year/YTD ranges, missing/future activity, non-overflowing play sums, localization fallback and source-level skin/routing contracts.

No release was created and nothing was installed on the user's phone. Native captures and the browser evidence gallery are generated under the ignored `.report/tidal-recap/` directory, not checked-in production assets.
