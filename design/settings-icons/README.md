# Settings icons

Original Derbis vector artwork, not Apple or third-party icon assets.

Nine editable SVGs share a 24×24 viewBox, 2.2-unit rounded strokes, rounded joins,
and `currentColor`. Six describe the overview categories; search, close and
chevron complete the navigation controls. The category images are decorative:
the existing translated row labels remain their accessible names. Compose's
chevron is auto-mirrored for RTL; the non-directional symbols do not flip.

`app/src/main/java/com/yasuda/derbis/ui/settings/SettingsIcons.kt` contains the
same path data as cached native `ImageVector` values. When editing, update both
sources; `SettingsDetailTest` checks SVG/native path parity.
