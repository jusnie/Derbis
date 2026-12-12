# Settings icons — solid edition

Original Derbis vector artwork, not Apple or third-party icon assets.

Nine editable SVGs share a 24×24 viewBox, smooth silhouettes, generous cutouts,
and `currentColor`. The six category glyphs use solid white foregrounds with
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
decorative; existing translated row labels remain their accessible names. Only
the chevron auto-mirrors in RTL. The filled symbols are not direction-sensitive.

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
