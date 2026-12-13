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
