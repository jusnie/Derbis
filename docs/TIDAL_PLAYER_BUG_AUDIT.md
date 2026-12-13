# TIDAL player bug audit

Scope: the TIDAL main player discussed by the user, including its artwork-derived background, portrait buttons, footer and progress state. Preserve other skins and unrelated dirty Home/i18n/ViewModel work. This is a bug-fix audit, not another visual redesign.

## Confirmed findings and fix plan

1. **Artwork palette bypassed.** `DerbisIsPrism` includes TIDAL, so `fixedAccents` disabled palette extraction (`paletteKey = ""`); the TIDAL scene also read `track.accentStart` directly. Use the existing decoded/cached artwork palette for TIDAL and pass it into the scene. Metadata accent remains a loading/failure fallback only. The earlier chat answer overstated this behavior.
2. **Insufficient bright-cover contrast.** The fixed 25% darkening branch neither guarantees readable white text nor handles alpha safely. Derive an opaque artwork-toned canvas with measured contrast requirements for white controls, muted text and translucent buttons. Add numerical tests, not just source-string checks.
3. **Wrong artist target / blank failed images.** Filtering out empty portrait URLs lost the index mapping, and both portraits shared `onArtist(0)`. Preserve artist indices, give each artist its own accessible target and show a neutral glyph behind loading/failed artwork.
4. **Footer clipping with taller content.** `portraitFits` budget predates the 48dp progress target and does not measure two-line metadata/error content. Replace the brittle fit gate with a scrollable, minimum-viewport-height column: keep footer bottom-aligned when content fits, let actual content scroll when it doesn't. Do not shrink text or artwork to conceal overflow.
5. **Narrow footer target overlap.** A centered 96dp selector and trailing 96dp actions overlap below 288dp of content width. Keep ordinary layout; use separate rows on narrower widths so touch targets don't collide.
6. **Seek state identity.** Duration alone doesn't identify a track. Key the TIDAL progress subtree to the track ID so same-duration track changes don't retain an in-flight scrub value.

## Verification plan

Expand the focused JVM suite for real contrast calculations, opaque backgrounds, all artwork color extremes, portrait index preservation, minimum-height/scroll structure, narrow-footer threshold and track-keyed progress. Run the existing Android player workflow with portrait, landscape, large type and seek-pointer probes. Add compact two-line and explicit artwork/fallback-mismatch fixtures. Inspect new native captures; don't treat green tests as visual parity or live-provider playback proof.

## Implementation details

- Artwork: the TIDAL-only `fixedAccents` override enables the existing `rememberArtworkPalette` extraction/cache path; the scene now accepts `Color(activePalette.start)`. Other skins retain their original branches.
- Readability: `tidalPlayerCanvas` makes its source opaque, then binary-searches the minimum black blend meeting 4.5:1 for the actual off-white TIDAL control color over the brightest button fill and for muted off-white content over the canvas. Readable dark covers are unchanged. Results are remembered by artwork color rather than recalculated on playback ticks.
- Layout: a scrollable column with minimum viewport height and `SpaceBetween` preserves ordinary bottom alignment without an estimated fit budget. Only a 4dp minimum control gap is reserved; genuinely taller content can scroll. Footer groups use separate rows below 288dp of content width.
- Artist buttons: each of the first two unfiltered artist entries owns a 48dp target and its own original index. An always-present neutral glyph remains visible while an image is absent, loading or failed.
- Seek identity: the progress subtree is keyed by track ID. A completion guard also compares the callback's track ID with the latest composed track ID, preventing a cancelled/disposed old gesture from seeking a new track. This guard has pure regression tests; live provider/audio switching is outside this audit's E2E coverage.

## Validation iteration record

Initial run [49141771822](https://github.com/jusnie/Derbis/actions/runs/49141771822) built the production APK and exported 146 evidence files. All thirteen native scene captures plus the seek and dock probes completed. The run correctly remained failed: one of 71 JVM tests still expected the old literal `Modifier.verticalScroll` source shape, and the new footer probe incorrectly demanded clickability from Android's already-selected Player tab. Both audit expectations were corrected, not suppressed. The first-run color fixtures already demonstrated identical rendered RGB `(80, 100, 113)` for identical covers despite intentionally different metadata fallback colors. Those captures are initial evidence, not final-HEAD verification.

Subsequent intermediate runs were superseded while tightening the actual off-white contrast requirement and making the guarded lambda explicit. The `c86d37f` run passed all 72 JVM tests but failed native scene identity checks because an unrelated Pixel Launcher ANR dialog covered every fixture. The captured system-window XML and screenshots identified the launcher, not Derbis. The disposable audit AVD now disables that unused launcher before launching fixtures directly; Derbis crash checks and scene assertions remain intact.


## Final verification

Run [49149413410](https://github.com/jusnie/Derbis/actions/runs/49149413410) at `963024c` **succeeded**:

- Production debug APK built; **72 JVM tests, zero failures/errors/skips**.
- All **13 native scene captures** passed identity/accessibility/crash checks, including compact long titles, large type, landscape and deliberately incorrect artwork metadata fallback.
- Native player probe passed compact footer target bounds and both original artist callback indices, including missing/failed portrait artwork.
- The actual full-player canvas sampled **RGB `(75, 95, 107)`**, not the deliberately magenta fallback. Rendered control/muted contrast checks measured **6.6701:1 / 4.8207:1** respectively.
- Native seek probe: 48dp-or-larger target; quarter tap produced exactly one callback (`0.23584905`); drag/release produced exactly one additional callback (`0.74136037`); unknown duration disabled seeking and dispatched none.
- Existing dock motion pointer probe passed. 154 bounded evidence files downloaded; screenshots visually reviewed for portrait, compact controls and large type. Compact controls use the separate-row footer as intended; large text remains scrollable instead of shrinking typography.
- Shared non-TIDAL body isolation checks passed for all five monitored files. Unrelated Home/i18n/ViewModel changes were not staged.

Evidence is fixture-based Android execution of production UI, **not live-provider/audio E2E or proof of exact TIDAL visual parity**. The stale-track completion guard is regression-tested policy/wiring, not live playback-switch testing. The local screenshot gallery is `.report/tidal-player-bug-audit/index.html`; generated evidence is not committed.
