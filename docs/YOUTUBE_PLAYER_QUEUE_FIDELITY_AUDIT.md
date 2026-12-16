# YouTube player and queue correction audit

## What the previous result did and did not prove

The previous 136 JVM / 32 native results established destination coverage and selected callbacks, **not** pixel fidelity. The follow-up identified real visual defects: an inset/custom-fill Material slider, square artwork in place of a rectangular reference frame, an off-centre header, excessive typography, an extra footer, and a queue with a second large transport plus persistent output-volume controls. The earlier whole-skin evidence is historical, not evidence that these details matched.

## Source boundary

Reference: https://github.com/sametdkmen/youtube_music_clone at `4c6b2f64ff036712828967a66bbc910b5b49e173`.

Inspected reference locations: `lib/features/player/view/player_view.dart`, `lib/features/player/widget/player_app_bar.dart`, `like_button.dart`, `shortcut_button.dart`, `lib/main.dart`, and `docs/screenshots/player.png`. These are inspection references, not imported source or assets. No source license was detected. Derbis independently implements the measured layout in Compose.

The reference repository supplies **Home and player, not a queue screen**. An exact queue comparison cannot honestly be claimed without a queue screenshot or another explicitly selected source. The corrected queue below is a complementary production implementation, not a fabricated source-exact replica.

## Corrected player contract

| Element | Reference target | Correction |
| --- | --- | --- |
| Field | Blue/teal/navy/black at 0.2/0.35/0.5/1 | Retained the dedicated YouTube gradient |
| Header | Independently centred 144×32dp pill; compact icon row | Centre no longer shifts to accommodate cast; output moved into overflow |
| Safe area | Actual system/cutout insets | Removed the added portrait top floor; other skins keep their existing safety policy |
| Artwork | Width minus 60dp; height 41% of viewport; 10dp corners | Rectangular stage, not a square bounded by the smaller dimension |
| Artwork decoration | No generic glass rim or drop shadow | YouTube-only suppression in shared artwork renderer; other skins unchanged |
| Metadata | 22sp bold title / 14sp light white54 artist | Reduced oversized 26sp / 16sp metadata, excess artist padding and artist contrast |
| Action shelf | Compact white12 capsules with 15dp horizontal spacing | Compact real action labels; no invented engagement counts or dead dislike button |
| Progress | 1dp line, 6dp thumb radius, 24dp track inset | Replaced Material Slider/custom-fill combination with one Canvas coordinate system |
| Time labels | 25dp inset, white 12sp | Corrected colour/inset/line height; clamped actual duration and elapsed values |
| Transport | Evenly spaced 25/38/40/38/25dp icons; 56dp play circle | Corrected control spacing, play diameter, sharp skip / filled play / outlined repeat variants and muted icon tint |
| Bottom | 8% viewport breathing room | Removed added Queue/Lyrics footer; both remain in the live overflow menu |

The 40dp visual header and 32dp action shelf retain expanded interaction regions. Large text can increase the content height and scroll; landscape is a Derbis adaptation because the source locks portrait orientation.

## Progress behavior contract

`YouTubeMusicSeekGeometry.kt` owns both pixel-to-fraction and fraction-to-pixel conversion, including the same inset at each end. Rendering, tap, drag, keyboard and accessibility actions use clamped fractions. The track and active segment meet at the thumb centre; there is no separate buffer stripe in the selected reference. Gesture preview is reset when track identity or duration changes. Cancellation clears the preview without committing. Unknown duration is disabled. Player callbacks retain the existing current-track guard.

Tests include inverse coordinate checks at every percentage across five widths, endpoints, out-of-bounds and non-finite inputs, unknown duration, negative position and long-running streams. Native probes use the actual production component, not a second mock slider, to tap 75%, drag to 90%, reset the track and disable unknown-duration seeking.

## Corrected queue contract

- Current-song context, one progress strip and a compact 48dp five-control transport precede the scrollable list.
- No duplicate large player at the bottom and no always-visible system-volume controls.
- Save stays visible. Clear, Listen Together, Undo and audio output remain in overflow; the real cast/volume controls open in a sheet.
- Unselected rows no longer display checked-circle actions. Long press enters the existing multi-selection flow; checked controls only appear while selecting.
- Shared entry keys, swipe removal, queue-index mapping, drag reorder, accessibility move actions, playlist/download selection and endless-radio continuation stay owned by the existing QueueOverlay.
- Default row overflow is labelled More, not Explicit.

## Intentional differences from the source

Derbis remains audio-only, so the header is a Song identity rather than a decorative Video switch. Reference like/comment counts and duration are mock data and are not copied. The source has a nonfunctional dislike action; Derbis keeps its real favourite/comments/save/share/download/radio actions instead. Fonts/icons are existing licensed Android/Material resources, not the source's assets. Artwork and labels in native evidence are original local fixtures.

These differences mean **full-image pixel identity is not claimed**. The auditable target is the source geometry and progress behavior, with explicit product adaptations rather than silently claiming an exact clone.

## Verification

### Defects exposed before the final run

The first refreshed native run, [49697962459](https://github.com/jusnie/Derbis/actions/runs/49697962459) at `c9136975`, passed 144 isolated JVM tests but only **18/21 native checks**. A drag targeting 90% committed **86.821014%**: the old detector committed the last MOVE coordinate, not the final UP coordinate. The replacement gesture loop commits the release coordinate, arbitrates vertical scrolling, and resets preview in `finally`.

The other two failures were audit selectors: the pill's tagged inner bounds are 138dp (144dp outer width minus 3dp padding on each side), and the first checkable queue node was Shuffle rather than continuous radio. The audit now measures the correct inner width and targets the radio switch explicitly. These changes are not presented as visual fixes.

### Fresh build and native inspection

- [Run 49701434531](https://github.com/jusnie/Derbis/actions/runs/49701434531), production revision `8037ecea93adaf9d6f7ffafe466672e16040a6c9`: **SUCCESS**. Freshly compiled production APK, not an old APK reused for a new source revision.
- Isolated JVM regression suite: **144 tests, 0 failures, 0 errors, 0 skipped**. This includes 5 pure seek-geometry tests; source/routing contract tests supplement rather than replace native testing.
- Native production-component fixtures: **21/21 scene/interaction checks**, **31 PNG/native XML pairs**. Player/queue normal, 1.8× font and landscape captures; reference-sized player geometry; seek endpoints, midpoint, tap, drag, track reset and disabled semantics; queue layout, menu, long-press selection and radio callback; player menu; other destination smoke checks/navigation and lyric-seek callback.
- All 31 native rasters are from this fresh build. Local evidence: `.report/youtube-whole-skin/fidelity-final/`. The gallery at `.report/youtube-whole-skin/index.html` now shows these corrections, not the historical screenshots. It also shows the pinned player reference for direct comparison.
- Actual player/queue and responsive screenshots were visually inspected. Large text wraps/truncates metadata and can scroll; short landscape queue viewports require scrolling the list past the radio row. These adaptations are not additional source-exact reference layouts.

### Independent raster measurements

`.github/scripts/verify-youtube-fidelity.py` reads the **native PNGs and native XML**, not Kotlin source strings. All **seven seek states pass**. It measures the thumb away from the hairline, so a white active segment cannot fake the thumb centre; measures line ink/coverage separately; compares layout landmarks and the unobstructed background against the pinned source screenshot.

| Check | Actual result |
| --- | --- |
| 75% tap callback | `0.7494759` (74.94759%; coordinate rounding) |
| 90% drag callback | `0.9004203` (90.04203%; coordinate rounding), corrected from 86.821014% |
| Thumb centre vs rendered progress | About 0.5 native pixel error across all seven states |
| Thumb white-core diameter | 11.429dp; antialiasing excluded, within 1dp of the 12dp target |
| 1dp track raster | 4 native pixels including antialiased edges at density 2.625; integrated coverage 0.998–1.100dp |
| Artwork left/right margins | 30.095dp / 29.714dp (integer native bounds rounding) |
| Artwork height / viewport | 0.41019 vs target 0.41 |
| Header identity horizontal centre | 0 native pixels error |
| Artwork top, normalized 390×740 | 63.984 vs reference 63 |
| Seek centre Y, normalized 390×740 | 538.909 vs reference 538 |
| Transport centre Y, normalized 390×740 | 628.981 vs reference 629 |
| Unobstructed gradient, every reference row | Maximum per-channel difference 1/255; mean 0.264/255 |

Negative controls: the verifier **rejects** a deliberately shifted thumb raster and a deliberately thickened 8px track. It is not just an always-passing screenshot export. Results: `.report/youtube-whole-skin/fidelity-verification.json` and `fidelity-verifier-negative-controls.json`.

Reproduce after downloading the run's exported evidence (Pillow required; the reference image is inspection-only and is not bundled):

```sh
python3 .github/scripts/verify-youtube-fidelity.py \
  .report/youtube-whole-skin/fidelity-final \
  --reference .report/youtube-music-reference-search/samet-player.png \
  --output .report/youtube-whole-skin/fidelity-verification.json
```

### Preservation and evidence presentation

- All **8/8 protected player files** remain SHA-256/byte-identical to `f364e9f5`: `AppleMusicPlayer.kt`, `AppleSkinReferencePlayer.kt`, `AppleSkinArtworkPalette.kt`, `MeltPlayer.kt`, `LiquidGlassPlayer.kt`, `PlayerDeck.kt`, `PlayerDeckSheet.kt`, `PrismPlayer.kt`. Hashes: `.report/youtube-whole-skin/protected-player-check.json`. Shared artwork/routing changes are YouTube-skin guarded.
- The four unrelated dirty production files were left untouched by this correction: `GlassMusicHomeScreen.kt`, `DerbisGlassHomeStrings.kt`, `DerbisStrings.kt`, `YouTubeMusicHomeViewModel.kt`.
- Evidence gallery browser smoke check passed at **390px and 1280px**: all 19 displayed comparison/native images decode, measurement details open, no horizontal overflow and no page errors. This browser check validates the evidence viewer, not Android playback.
- No source assets/fonts/Dart were imported into the application. Generated native screenshots and reference inspection files remain ignored local audit evidence, not repository/application payloads.

**Scope limit:** these are production-component fixture, geometry and selected callback checks. They are not live-provider/account/persistence/download-success/audio-playback E2E, a full gesture-cancellation/accessibility interaction suite, or full-image pixel identity. The selected source still has no queue screen. An exact queue-reference claim would require an actual queue reference, not more superficial green tests.

## Owner-requested branding follow-up

After the verified revision above, the owner requested replacing the top Song label and white pill with Derbis. The header now displays a plain, centered white `Derbis` wordmark with no pill background; collapse and overflow remain unchanged. The historical native evidence above depicts the prior Song pill, not this subsequent branding-only change. A source contract guards the new wordmark and absence of a header background; the Android suite has not been rerun for this label/style-only follow-up.
