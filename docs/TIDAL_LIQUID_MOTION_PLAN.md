# Tidal dock liquid motion — corrected scope

User correction: **only the gray selection circle/pill animates, not the buttons.**
This supersedes the initial glyph and mini-player wave scope.

- Keep the traveling, deforming gray navigation selection background.
- Remove all wave/displacement from navigation glyphs, including custom icons,
  and from the mini-player's white Play/Pause surface and Next glyph.
- Keep the glyphs stationary, with their existing instantaneous selected color
  and Play/Pause state changes. No replacement ripple, pop or fade effects.
- Preserve synchronous callbacks, accessibility semantics, >=48dp targets,
  custom dock ordering/scrolling, RTL-relative selection placement and radio policy.
- Keep app/system reduced-motion gating on the remaining gray-background effect.
- Remove the now-unused touch-wave lifecycle helper. Add a regression contract
  asserting the sole wave modifier belongs to the gray selection background.
- Rerun the Android build/tests and native probes. Previous motion recordings
  showing wavy icons/buttons are historical and must not be shown as this revision.
