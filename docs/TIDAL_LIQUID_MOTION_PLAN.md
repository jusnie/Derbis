# Tidal dock liquid touch plan

Scope: the bottom navigation's white glyphs, traveling selection highlight, and
mini-player white Play/Pause surface and Next glyph. Not a global animation of
all white text/artwork elsewhere. Keep the approved static Tidal layout.

- Touch starts a finite traveling wave through horizontal bands of the actual
  glyph/surface. No whole-button scale, opacity transition or endless idle loop.
- Selection flows between slots as a deforming capsule, including RTL, narrow
  screens, custom ordering/icons and repeated taps. Touch targets remain >=48dp.
- Pointer press starts movement; semantic clicks also animate. Cancellation
  settles; quick release finishes; rapid taps cancel/restart safely.
- Dispatch all navigation/playback actions synchronously on click, never after
  awaiting an animation. Keep existing radio/disabled policies and semantics.
- App animation setting, system Animator scale zero and reduced-motion mode
  cancel/snap the effects to the static approved appearance.
- Verify pure wave math and callback/routing contracts, build Android, retain
  native navigation probes, and record actual tapped production dock motion.
  Deliver a moving native preview, not an animated HTML reconstruction.
