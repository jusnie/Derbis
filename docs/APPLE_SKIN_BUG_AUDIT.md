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
