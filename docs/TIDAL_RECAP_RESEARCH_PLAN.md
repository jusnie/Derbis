# TIDAL-inspired recap inside Listening Receipt

## Status
Implementation approved for the TIDAL skin only. Production scrolling recap, calendar-month aggregation and native audit added; validation results are tracked separately.

## Verified reference
Use TIDAL Rewind **2025**, for which actual public screenshots were located. Do not label these as 2026 screenshots.

- First-hand review with five mobile-browser screenshots: https://www.androidpolice.com/i-realized-theres-only-one-thing-i-want-from-spotify-wrapped/
- Launch coverage: https://piunikaweb.com/2025/12/03/tidal-rewind-2025/
- Official landing page: https://rewind.tidal.com/ (a landing page, not a complete public personalized recap).
- Direct visual reference for the artist section: https://static0.anpoimages.com/wordpress/wp-content/uploads/2025/12/tidal-rewind-3.jpg

The verified design is a vertically scrolling, black-and-white recap with oversized headings, ranked music lists and artist imagery. Coverage documents top artists, tracks and albums, listening time, genres, monthly streams and a top-songs playlist. Do not describe TIDAL's reference as an animated, automatically advancing story: the reviewed experience is a single scrolling web page. Published accounts differ about sharing availability, so do not promise parity with a particular TIDAL share flow.

## Existing Derbis implementation
The user calls this Receiptify; the actual feature is named Listening Receipt in the repository.

- `ui/insights/ListeningReceiptSheet.kt`: existing receipt preview, style choice and share/save flows.
- `ui/insights/ListeningReceiptCard.kt`: existing image renderer/export implementation.
- `ui/insights/ListeningReceiptModel.kt`: receipt data and bounded text/artwork model.
- `ui/insights/ListeningWrappedStory.kt`: an existing year-selectable story with Intro, Minutes, Artist, Tracks, Albums, Rhythm, Day, Persona and Finale pages; empty sections are conditionally omitted.
- `ui/insights/ListeningInsightsScreen.kt`: already presents both receipt and Wrapped entries and hosts their overlays.
- `domain/ListeningInsights.kt`: shared insights models and calendar-year boundaries, including current-year-to-date ranges.

Use the current Listening Insights pipeline. Do not accidentally build a second feature on the separate legacy `domain/recap` and `ui/recap` implementation simply because its name contains “Recap.”

## Recommended experience
Keep the entry simple: **Receipt | Recap** in the listening-sharing area.

1. **Receipt** retains the existing compact printable/shareable card and its styles.
2. **Recap** opens an original Derbis year-in-review inspired by the reference: black background, large white typography, quiet dividers and real artist/album artwork.
3. Within Recap, retain the existing story as an optional **Watch your year** action rather than adding a third prominent mode or deleting it.

Proposed scroll order:

1. Year / “Your year in music”; mark the current year “so far.”
2. Listening minutes, counted plays and unique artists.
3. Top artist hero and ranked artist list.
4. Top tracks.
5. Top albums, if present.
6. January–December activity breakdown, distinguishing unavailable history from a measured zero.
7. Shareable summary; offer playback/save-playlist only through real existing playlist APIs.

This is our proposed Derbis adaptation, not a claim that TIDAL has this exact layout or navigation.

## Implementation sequence
1. Audit the existing insights history retention, ranking limits and year queries; preserve the current counting policy.
2. Add a testable recap presentation model using the same selected-year snapshot as the existing Wrapped story. Add monthly aggregation only where sufficient stored event history is available.
3. Implement the scroll view and connect it beside Receipt; retain story/year selection without duplicating analytics queries.
4. Reuse the proven share/save infrastructure, with an original summary-card layout and matching export preview.
5. Test partial years, no history, missing artwork, time zones, long names, large fonts, RTL and reduced motion. Capture actual native Android evidence before calling the preview implemented.

## Data and branding boundaries
- This uses listening history recorded by Derbis. It does not import a TIDAL account or claim TIDAL-wide statistics.
- Do not fabricate fan percentiles, genres, missing months or previous-year comparisons. Genre ranking needs trustworthy metadata and should be omitted otherwise.
- Preserve actual date coverage. A rolling 365-day window is not automatically a calendar-year recap.
- Keep TIDAL logos, third-party screenshots and other listeners' data out of production assets. Use the screenshots only as design references.
- Reuse existing valid sharing, URI permissions and local image caching. No new account/backend should be needed for a local-only recap.

## Approved implementation: TIDAL skin only
- Gate both the recap entry and overlay on `DerbisIsTidal`. Other skins retain their existing Receipt/Story UI.
- Use the current `ListeningWrappedState` and calendar-year query. Preserve the optional story above the recap and reuse the existing receipt preview/export for year-summary sharing.
- Retain unbucketed daily activity for year loads: existing HalfYear activity is grouped by week and cannot safely produce month boundaries. Missing months show no recorded activity, never fabricated listening.
- Offer recorded partial years in the TIDAL picker without changing other skins' existing story eligibility.
- Verify year/time-zone/month boundary logic, error/empty/loading states, non-TIDAL gating, share-year labels, native scrolling/year selection and large-font layout.
