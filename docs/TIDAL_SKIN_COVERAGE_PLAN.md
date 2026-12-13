# TIDAL-only whole-app skin coverage audit

## Request and boundary
Audit the app when TIDAL is selected; fix remaining visual fallbacks only for TIDAL. Preserve all other skins, user configuration, and the unrelated dirty Home/i18n/ViewModel work. This is consistency work, not an exact clone of undocumented TIDAL screens.

## Source audit findings (before implementation)
- Home, Explore, Collection, playlist hero, dock, Now Playing, Settings and annual Recap already have dedicated TIDAL routes.
- Shared Material theme still selects Liquid Glass's Anton display typography and generic cyan-derived dialog/sheet containers for TIDAL.
- Shared Prism corners, asymmetric cuts, purple accent gradient/wash and translucent glass-color fallback do not exclude TIDAL. These reach search, categories, forms, sheets and utility screens.
- Material shape caching keys do not distinguish TIDAL from other non-Spotify Prism-family skins, allowing stale corners during a live switch.
- Shared filter pills and icon tiles fall through to Prism's cyan-tinted material rather than TIDAL's neutral controls.
- Artist portrait framing and atmospheric background retain generic facet/immersive treatments. Queue paints a hardcoded blue/artwork wash.
- Expanded default lyrics preserve Apple-specific fonts/backdrop/blur despite TIDAL selection. Keep the existing timing, translations, verse selection, calibration and transport engine; adapt presentation only.
- Media detail color generation must be checked alongside hero routing: replacing a hero alone does not restyle its surrounding rows/actions.

## Implementation sequence
1. Add explicit TIDAL Material colors, bundled Inter typography and shapes; key shape caching on TIDAL selection. Keep original branches/defaults byte-for-byte where practical.
2. Add TIDAL-first branches to shared surface, gradient, corner, filter and icon policies. Keep active playback cyan where already intentionally used by the dedicated TIDAL player; no global recoloring of artwork.
3. Neutralize TIDAL-only artist/detail/queue/lyrics backgrounds and typography while preserving original controllers and callbacks.
4. Add regression tests for palette/skin isolation and source gates, and a native audit fixture covering common chrome and actual production descendants. Check normal/large text and switching TIDAL to other skins and back.
5. Run an optimized native build plus isolated regressions, retrieve/review actual Android captures, and publish a coverage matrix distinguishing source-audited paths from runtime-tested scenes. Do not claim provider/account/playback/persistence E2E or exhaustive runtime coverage of every optional integration.
