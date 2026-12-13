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

## Implemented and verified

- Production change: `d270ad5`; source-contract correction: `82d5171` (same production UI).
- Android run: https://github.com/jusnie/Derbis/actions/runs/49129166684 — **success** at `82d517176f59441cbb435ca2d445800c35bb0f96`.
- Production debug APK built. All **63 focused JVM tests** passed, with zero failures/errors/skips. This is a narrower suite than the earlier whole-skin audit; do not represent it as that 120-test suite.
- Successful native workflow includes eleven scene configurations plus the existing dock motion/callback probe. Exported 123 bounded evidence files, including 32 PNGs. Main player was captured in portrait (1080×2340), landscape (1920×1080), and large type (840×1680, font scale 1.8).
- Visually reviewed the new portrait, landscape, large-type top and scrolled controls captures. Portrait artwork begins farther down, metadata has the reference's breathing room, and footer reaches the bottom instead of leaving the former empty bottom region. Landscape remains two-column; enlarged text scrolls to reach all controls without reducing its font size.
- Native XML confirms Queue, Lyrics, Play, Share and More remain accessible in all three player configurations; no fatal exception in their post-capture runtime logs. This is reachability evidence, not end-to-end verification of every live-provider action.
- SVG/vector generation check passed (including the new original Android share glyph). Kotlin syntax checks and `git diff --check` passed. Shared-file reverse/isolation checks passed for DerbisApp, DerbisNowPlaying, PlayerProgress, AlbumNowPlayingDock and SearchDiscography; other skins' bodies are unchanged. Pre-existing unrelated Home/i18n/ViewModel edits were excluded from these commits.
- New native-only gallery: `.report/tidal-android-player/index.html`. All four image tabs decode, fit a 390px-wide browser viewport and produce no page errors. The gallery is only a viewer for native screenshots, not an interactive implementation of the Android app.

### Limits

The original audit artwork intentionally stays the same so layout changes can be compared; the fixture has no resolved artist portrait, so its small neutral artist icon exercises the honest fallback. The production path accepts resolved artist artwork instead of fabricating a letter avatar. No authenticated TIDAL session, imported TIDAL code/assets, verified latest-release parity, live-account playback or pixel-exact claim is implied. The reference's codec badge is not fabricated. The centered tabs expose the actual lyrics action; this pass does not claim a TIDAL-equivalent swipe pager.

The previous `aac478b` screenshot remains rejected by the user. This correction is a new result, not a claim of user acceptance.

## Follow-up: progress bar alignment fix

User requested fixing the progress bar after the single-reference player correction. Production commits `c496eb2` and `ebd36d9` only change TIDAL progress rendering and add pure geometry helpers; the scene and other skins are not restyled.

- Replaced the separately positioned Material thumb/default track and external buffer overlay with one Canvas for the 2dp rail, buffered portion, played portion and 3×10dp rectangular handle. All share a centerline. Material retains pointer, keyboard and accessible slider behavior; its transparent thumb slot reserves a measured 48dp target without drawing an extra handle or dot.
- Drag display is synchronized on release as well as playback ticks. Fractions/timestamps are clamped; unknown/nonpositive duration disables seeking and hides the scrubber. No invented duration or quality indicator.
- Added JVM checks for negative/unknown/overflow times, exact endpoint containment, handle/played-edge alignment, matching buffer coordinates, and tiny/non-finite drawing measurements.
- Added a debug-only host of the actual `TidalPlayerProgress` component plus an adb pointer probe. This checks its local seek callback, not audio playback or a live provider. The full player captures still use the production `DerbisNowPlaying` scene.
- Android run https://github.com/jusnie/Derbis/actions/runs/49134273737 **succeeded** at `ebd36d99cb1c286e3b33d4b004cc7b361ed0a1a1`: production APK built; **66 JVM tests, zero failures/errors/skips**. Exported 130 evidence files, including 35 PNGs. Workflow includes portrait/landscape/large-text player captures, existing destination/dock checks, and the new seek pointer probe.
- Pointer evidence: measured accessible target **1006×126px** at density 420 (48dp high). A tap near 25% produced one callback (`0.23584905`); dragging near 75% produced exactly one additional release callback (`0.74160916`). Fractions are within 0.02 of the requested fractions of the expanded accessible bounds. Unknown duration disabled the native slider and dispatched no callback when tapped.
- Actual portrait PNG pixel check: rail center **62.5px**, scrubber center **62.5px** within the native slider crop; **0.0px centerline difference**. Visually reviewed the full player, native close-up and post-drag component capture.
- New viewer `.report/tidal-progress-fix/index.html`: seven real native images, including an unretouched main-player crop. All tabs decode, mobile page fits, no page errors. It is a screenshot viewer, not an interactive Android emulator. Prior gallery remains prior evidence, not this fix.
- Kotlin parser, Python/shell syntax, shared-file isolation and `git diff --check` passed. Unrelated Home/i18n/ViewModel work was preserved. No claim that every playback/backend state or assistive input has been exercised end-to-end.
