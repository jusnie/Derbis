# Existing Apple skin audit

User chose to repair the existing Apple-inspired skin, not adopt a new iOS/Android reference. Preserve its full-bleed artwork, existing typography and controls. Do not alter TIDAL or unrelated Home/i18n/ViewModel work.

## Confirmed player findings and plan

1. The portrait controls are bottom-aligned without a bounded scrolling viewport. Tall metadata, large fonts and short windows can push the beginning above the screen/header. Bound the controls viewport and allow content-driven scrolling, while retaining bottom alignment on ordinary screens.
2. The dock forces a 46dp row around 48dp targets and ignores `PlayerDockAction.enabled` / `busy`. Allocate the full target height, honor disabled/busy states and expose active/state semantics.
3. Apple seek state is remembered by duration alone and its completion directly seeks the view model. Key it by track ID and reject completions from an old track, independently of TIDAL's equivalent guard.
4. The seek slider requests only 36dp minimum height. Make its native touch target at least 48dp without thickening the visible rail.
5. Inline lyric transitions ignore reduced-motion settings. Use no enter/exit transitions when animations are disabled.

## Verification plan

Add focused policy/source regression tests; build the production UI APK and run isolated tests. Capture actual Android portrait, compact long-title, large-font, landscape and expanded-lyrics fixtures using generated local artwork (no live-provider dependency). Pointer-test the production Apple seek control for callback count and disabled duration. This is UI fixture execution, not live audio/provider E2E. Review captures before reporting completion. Audit of surrounding screens remains separate from these verified player findings.


## Active-route tracing

The initial file inspection found valid fallback-deck bugs, but the router shows ordinary Apple portrait playback now uses the shared **artwork-melt** stage in `DerbisNowPlaying`, not `AppleMusic13ReferencePortraitDeck`. Do not describe fallback-deck fixes as proof of repairing the active portrait player.

The active stage uses `LgSeekbar`, a 20dp custom pointer strip without slider accessibility or disabled-duration handling. The Apple-only branch now uses the production Material-backed `AppleMusicSeekbar`, retaining the melt rail thickness and timestamp styling (without the fallback deck's codec badge). It is track-keyed and completion-guarded. Other skins retain `LgSeekbar` unchanged. The Apple melt route also gets a minimum-viewport-height scroll column with bottom-aligned controls based on actual content rather than the shared estimated `fitsViewport` flag. Existing shared layouts remain in the else branch unchanged.


The active melt dock also reserves 92dp of decorative horizontal padding around 200dp of fixed groups, exceeding a compact portrait's available 232dp. Apple now yields that padding before squeezing targets and uses 48dp dock targets. The shared `MeltDock` accepts parameters with the original defaults; only the Apple caller opts in. Added numerical regression checks for the 208dp minimum group budget and native target bounds.


## Native iteration

Run 49234035866 caught missing imports during compilation, corrected in d46a234. Run 49234651769 built the APK and ran 90 tests with two stale lyrics-source expectations: earlier TIDAL work added `!tidalLyrics` to blur gating and `|| fullscreen` to compact seek visibility. Updated those contracts to assert the actual existing behavior, without modifying production lyrics.

Initial native captures showed the current portrait design, but also compact Queue/Repeat squeezing and large-font header clipping. The active Apple route now opts into adaptive header height and compact transport sizes that retain 48dp targets (248dp minimum group width; 20dp gutters at 288dp window width). Other callers keep the original Melt defaults. The first seek probe measured a 16dp semantic slider despite a 48dp outer modifier; the transparent thumb slot now reserves 48dp, as already verified in TIDAL. Audit XML capture now deletes/retries failed dumps instead of risking stale scene XML. Final native verification is still required.

The width-sensitive transport/dock choices are calculated from an outer captured `appleMeltControlsWidth`: Compose's layout DSL disallows implicitly reaching `BoxWithConstraints.maxWidth` from inside the controls' `ColumnScope`. Run 49238254754 caught this compile error; e884122 captures that width before entering the nested scope. No runtime success is claimed for that failed build.

## Final verified player pass

[Android run 49239048770](https://github.com/jusnie/Derbis/actions/runs/49239048770), production changes at `e884122`, **succeeded**:

- Production APK built; **92 JVM tests, zero failures/errors/skips**, including Apple player/lyrics/audio-badge contracts and the existing TIDAL/Spotify/shared suites.
- Five fresh native scene checks passed: portrait, compact long title (288dp-wide window), large text (1.8×), landscape, expanded lyrics. No logged fatal exceptions. The captures use local original artwork and paused fixture state; expanded lyrics are regression coverage, not a new visual design.
- The real production seek component exposes a **1006×126px native target** (48dp tall at density 420). Tap produced exactly one callback (`0.23584905`); drag/release produced exactly one further callback (`0.7379117`); unknown duration disabled the slider and dispatched no callback.
- Reviewed portrait/compact/large-type screenshots: the compact Repeat and Queue controls are visible, header text ellipsizes horizontally rather than clipping vertically, and all controls remain reachable. All five transport and three dock targets were checked from native XML: nominal 48dp or larger with **one physical pixel of coordinate-rounding tolerance** at density 420. The compact Repeat width and one adjacent dock edge require that tolerance; there is no remaining multi-dp compression/overlap seen in the first pass.
- 38 evidence files downloaded to `.report/apple-skin-audit/native-e884122`; eight-view screenshot gallery at `.report/apple-skin-audit/index.html`. Generated evidence is not committed.
- No TIDAL production files changed. Shared Melt component parameters retain their original defaults; only Apple opts into the new responsive dimensions. Repairs in the shared Apple-style fallback component also apply when that explicit Apple-style player presentation is used outside the Apple skin. The four unrelated dirty Home/i18n/ViewModel files were not staged.

**Coverage limits:** this pass verifies the Apple player and expanded-lyrics regression fixtures, not the entire Apple Home/Search/Library/Queue router, real account/catalog navigation, persistence, live audio, or live track-switch E2E. Initial source inspection of surrounding Apple components is not runtime sign-off. The existing Apple-inspired design was preserved; no claim of exact current Apple Music parity is made.
