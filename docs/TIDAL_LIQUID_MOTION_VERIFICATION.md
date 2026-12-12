# Tidal liquid dock motion — verification

> **Superseded behavior:** the user subsequently requested animation on the gray
> selection pill only. The current correction removes glyph, Play/Pause and Next
> waves, preserves the gray-background motion, and adds a scope regression test.
> The results and recordings below describe the previous revision, **not** the
> corrected gray-only behavior. A fresh Android audit is required for the correction.

## Delivered

App implementation: `830674a83576f0390a8cd595718089dbce4f6e74`.
Final audit/probe revision: `cd6a6c391cb246b4211a5b1012e8b1f906049698`.

- A finite 560ms traveling displacement through the actual glyph/surface, not a
  whole-button scale, opacity animation, idle effect or Android-only shader.
- A single selection capsule flows between slots in 420ms while its shape waves.
- Navigation icons, including custom glyphs, plus mini-player Play/Pause's white
  surface and Next. This is **not** a global effect on every white app element.
- Touch/semantic activation starts motion; action callbacks run synchronously,
  without awaiting it. Cancellation settles, and repeated presses restart safely.
- Layout/hit regions are independent of visual displacement. Existing RTL-relative
  placement, custom ordering, horizontal scrolling, labels, tab selection,
  minimum 48dp targets and live-radio Next policy are preserved in code.
- The app/system animation composition local gates the effects; the mini-player
  also respects its model's animation preference. Disabled motion draws statically.

## Android verification

[Run 48976054844](https://github.com/jusnie/Derbis/actions/runs/48976054844)
completed **SUCCESS**.

- Debug APK assembly and **58/58 isolated JVM tests** passed, zero failures,
  errors or skipped tests. Four new tests cover the wave's endpoints, bound,
  continuity, changing glyph parts and source-level lifecycle/callback contracts.
- **12/12 native checks** passed: the previous 11 independent destination/player
  scenes plus the new real-pointer liquid-dock probe. Home, Collection and Explore
  normal/large-font interaction probes still pass.
- Motion recording taps Explore, Search, Library, Home, Play, Next, Explore and
  Library in the actual production Compose components. Final Library selection,
  callback output and Pause state were asserted. Runtime logs contain no fatal
  exception or VerifyError.
- App-off and system Animator scale-zero cases independently retain functional
  Library selection. Their settled dock crops `(0,1878)-(1080,2260)` are pixel
  identical. These settled screenshots do not independently prove absence of
  every transient frame; gating is additionally covered by code/test review.
- Recorded transition frames were reviewed: the compass, collection glyph and
  Play/Pause surface deform and settle, the capsule travels, and Next still
  updates metadata. The close-up is only a spatial crop of native video, at
  unchanged playback speed; no simulated web animation or generated frames.

The first audit, run `48973295013`, built successfully with 58 passing tests and
11 passing native scenes but failed the new recording probe: the probe incorrectly
required `clickable=true` on selected Home and on label descendants. The app code
was unchanged by the fix. The corrected probe was tested against the actual
exported accessibility XML and a local Python regression test, then rerun green.

## Evidence and delivery

Ignored local evidence: `.report/tidal-home/native-cd6a6c3/` (123 files).
Full video: `tidal-dock-liquid.mp4`. Native interaction report:
`tidal-liquid-interactions.txt`. Normal workflow artifacts retain the archive.

Preview: `.report/tidal-home/liquid-preview/`, served by Live Preview
**Tidal liquid animation**, port **4198**. Includes full native video, a cropped
close-up, and `tidal-liquid.gif`. Browser delivery checked at 390px and 1440px:
videos advance, Replay/full-video controls work, no overflow or page errors.
Reduced-motion browser preference pauses the initial autoplay.

Limits: production component host with generated original content and stateful
callbacks, not full app-router, provider, audio-engine or physical-device E2E.
RTL/custom-dock behavior is preserved by implementation review, not newly
exercised on a native RTL/custom configuration in this audit.
