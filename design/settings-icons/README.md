# Settings icons — solid edition

Original Derbis vector artwork, not Apple or third-party icon assets.

71 editable SVGs share a 24×24 viewBox, smooth silhouettes, generous cutouts,
and `currentColor`. Category and preference glyphs use solid white foregrounds with
selective 45% gray secondary layers. This remains monochrome; opacity separates
parts without adding tiny outlines. Search, close and chevron use optically
matched 2.6-unit rounded strokes.

- Playback & Audio: headphones with a recessed waveform.
- Appearance: layered color-swatch cards rendered in monochrome.
- Downloads & Storage: a bold arrow over a separate recessed tray.
- Connections: diagonal interlocking links with distinct overlapping halves.
- Backup & Privacy: a solid shield with a true negative-space check.
- App & Support: stacked speech bubbles with a negative-space info mark.

Labels, routes, row sizes and touch targets are unchanged. Category images are
decorative; existing translated row labels remain their accessible names. Directional back/forward arrows, chevron, skip and logout icons auto-mirror in RTL. The filled symbols are not direction-sensitive.

## Edit and verify

SVG files are the source of truth. After an edit, run:

```sh
python3 design/settings-icons/generate.py
python3 design/settings-icons/generate.py --check
```

The generator preserves path data, alpha, fills, rounded strokes and even-odd
cutouts in cached native Compose ImageVectors. It adds no runtime dependencies.
`SettingsDetailTest` also checks SVG/native paths and rendering attributes;
the native Settings audit checks screens and dialogs remain monochrome.


## Coverage

The family is used throughout Settings: all fourteen category entries,
preference rows, audio tools, expanded controls, help and choice dialogs,
Skins/Theme Studio controls, and the YouTube Music account surface. It does not
replace Home/player/global navigation icons or provider logos. Network/device
forms without icon slots remain text controls, not new decorative icon rows.

Vectors are built lazily and cached per symbol, so the overview does not parse
the entire extended family during startup. Existing launcher-art previews and
skin/artwork previews remain actual previews, not substitutes from the icon set.
