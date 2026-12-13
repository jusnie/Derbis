# Single-reference Android player correction

The user rejected the screenshot from `aac478b`. This supersedes that pass for the main player only; it does not claim the rejected design is accepted or pixel-exact.

## One target
Use only the Android phone shown in `tidal-new-android-ui.webp`, reproduced in https://piunikaweb.com/2026/05/06/tidal-ios-music-player-redesign-rolling-out/ . Re-fetched and visually inspected for this correction. Do not combine its layout with the iOS announcement collage or older lyric/desktop screens. The article describes versions 2.189.0 / 2.190.0; it is not evidence of every later current release.

## Measurable differences from rejected Derbis screen
- Android target has no visible gray drag handle and no large initial-letter avatar. Use actual resolved artist images, otherwise a small neutral artist glyph. System Back retains collapse.
- Target artwork begins farther down and uses slightly narrower side gutters. Metadata is separated from the artwork by more breathing room.
- Target controls and footer sit toward the bottom, not in a short wrap-content stack followed by a large empty bottom third.
- Target uses separate small circular queue/share/more surfaces, a small centered player/lyrics page selector, and an Android three-node share glyph—not the grouped iOS share tray.
- Target seek rail is very restrained with a short rectangular scrubber, and its title/artist have a compact hierarchy. Keep real duration/position/buffering; no invented 24-bit/FLAC badges.
- Use actual cover hue without blindly darkening every track by 38%; retain a contrast guard for unusually bright cover colors.

## Implementation boundary
TIDAL main-player files and the TIDAL call site only. Keep queue, Search, expanded lyrics, all other skins and unrelated dirty Home/i18n/ViewModel work unchanged. Keep favorite, playback, seeking, output, queue, lyric, share and More actions. Existing download/visual-mode actions remain in More. The centered lyrics selector must invoke the actual lyrics route, not be a static decorative two-dot indicator.

## Responsive behavior and verification
Use explicit portrait-fit geometry and bottom anchoring at ordinary font scale. Compact/large-text and landscape remain scrollable; never shrink text to force the screenshot. Add numerical geometry/source contracts. Run the focused production Android player workflow, inspect portrait and large/landscape output, then expose the native captures. Browser-only images must never be represented as Android proof.
