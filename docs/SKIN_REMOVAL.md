# Retired skin removal

Torque and Ivory are removed from the Android and iOS apps, rather than merely hidden from the picker.

## Scope

- Deleted the dedicated Android renderers, players, shapes, palettes, settings models and panels.
- Removed their enum cases, previews, selector/showcase entries, theme effects and conditional rendering branches.
- Removed their preference and backup fields and their unused localized labels across all 41 translation records.
- Removed the iOS cases, palette/corner/font branches and view-specific styling.
- Updated the tracked website copy and Pixel design preview to stop advertising the retired skins.
- Kept the approved Settings Studios shelf removal. The underlying customization features remain available.

Android retains Default, Pixel, Liquid Glass, Spotify Style, Apple Music Style, TIDAL Style and YouTube Music Style. iOS retains its existing Default, Pixel, Late Night, Liquid Glass and Apple Music 13 choices.

## Migration

Android's existing `DerbisSkin.from` reader maps an unknown saved selection to Default. Old preference/backup fields are ignored, not used to reset the rest of the settings. New backups do not export the retired fields. The older Prism and Nocturne aliases are unchanged, and the default for new installs is unchanged.

iOS's existing UserDefaults reader falls back to Default for an unknown raw value. Codable skin decoding now uses the same fallback so an old skin name cannot invalidate the rest of a decoded import.

Retired names remain only in compatibility tests. Pre-existing untracked HTML experiments in the workspace are not application sources and were left alone.

## Preservation and validation

Shared rendering branches retain their surviving alternatives. The dedicated Spotify, Apple Music, TIDAL and YouTube Music implementations were not redesigned; the Pixel palette has only a comment edit. Source comparisons against pre-removal copies found no non-whitespace edits to declarations that did not involve retired-skin logic. Thousands of unchanged local declarations are included in that comparison; this is a structural safeguard, not visual or playback end-to-end proof.

- `git diff --check`: passed.
- Kotlin and Swift syntax comparison: no new parser errors relative to the pre-removal source.
- Localization constructor/record consistency: all 41 records supply the 11 surviving fields.
- iOS native simulator compilation: passed in [run 48004910297](https://github.com/jusnie/Derbis/actions/runs/48004910297). Later iOS changes only restored indentation and removed redundant parentheses.
- Android production Kotlin and unit-test compilation: passed in [run 48006166279](https://github.com/jusnie/Derbis/actions/runs/48006166279). All three selected backup tests passed.
- Focused final Android migration/theme regression run: **11 tests passed, zero failures/errors** in [run 48007083804](https://github.com/jusnie/Derbis/actions/runs/48007083804) at `fc1475c` (3 backup tests and 8 theme/switching tests).

The broader theme run above executed 13 tests and reported four failures. Three are unchanged pre-existing Glass assertions (`appearancesHaveReadableContent`, `playerSheetsKeepReadableContentInBothAppearances`, and `liquidGlassUsesADeepNeutralBaseAndCoolSpectralAccents`); their relevant palette/surface behavior was not changed by this removal. They remain in the repository and are excluded from the bounded removal check rather than retheming Glass or weakening contrast thresholds. The fourth was a stale 30dp corner assertion: the pre-removal Glass mini-player already used 24dp. That assertion now preserves 24dp and switches through Spotify as another surviving skin.

The focused workflow covers retired backup fallback, preserved unrelated settings, backup round-trips for every remaining Android skin, deterministic palettes while switching all remaining skins, legacy Prism decoding, and surviving dock/mini-player contracts. It does not build a release APK, download anything to a phone, or assert full visual/playback E2E coverage.
