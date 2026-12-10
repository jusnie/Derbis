# Shared music player visual audit

## Scope

Liquid Glass and Apple Music Style select the same Apple Music 13 player policy.
A selected Apple Music 13 deck on a layout-agnostic skin uses that same scoped
presentation. Pixel, the other layout-owning skins, Tidal and saved deck settings
retain their separate selection policies; preferences are not rewritten.

The normal portrait audio stage uses the production artwork-melt components:
30sp title, 20sp artist, optional real lyric preview, outline favorite action,
bare transport/dock glyphs, a square artwork layer dissolving at 58/82/100%,
28dp content gutters, a 9dp seek track and 15sp time labels. The top circles use
the existing player-backdrop frost renderer, independently of the app skin.
Artwork palette extraction retains hues instead of applying the old grayscale
conversion. Missing album data does not display a misleading album eyebrow.

The supplied comparison and `now-playing-player (3).html` are the target for this
follow-up; the later 4:5 override in the combined zip preview is not used here.
No HTML is embedded in the app and no mock screenshot is presented as native.

## Native capture method

`PlayerAuditActivity` is an opt-in, debug-source-only host of the full production
`DerbisNowPlaying` composable. It resolves the live Taylor Swift album and Blank
Space track using `YoutubeMusicRepository`, then supplies a paused rendering
snapshot at 1000ms to the normal `PlayerViewModel`. The snapshot does not observe
ongoing playback changes; this is a rendering audit, not playback/navigation E2E.
No synthetic lyrics, album name, duration or artwork is supplied.

The first capture attempt compiled but failed before rendering with a
`DerbisViewModel` DEX verifier error. The ordinary debuggable build disables R8
optimization even when minification is requested. The dedicated
`derbisPlayerVisualAudit` opt-in now enables release-like optimization on the
otherwise debug-signed, `.debug` audit APK. Normal debug/release configurations
are unchanged. The exported audit activity still requires `derbisVisualAudit`
and the `visualAudit` intent flag. No release or phone APK download is produced.

Capture uses ADB screenshots at 1080x2340 / density 420. Both skin captures assert
real track metadata and accessible controls, and reject logged fatal/verifier
errors. PNGs and allowlisted diagnostics are exported through GitHub Git blobs
without changing any branch tree. Artifacts remain under ignored `.report/`.

## Verification

- Revision `9772d00`, Android run `47879219095`: production player captures
  succeeded for both skins and were visually inspected. That inspection found
  the old grayscale rule, a mis-scaled chevron, and incomplete search metadata.
  Eight of nine isolated tests passed; the failure expected a stale dock symbol.
- Revision `8afcefe` corrects those findings, uses the live album track listing,
  and updates the stale assertion to the existing `AppleMusic13ReferenceDock`.
- Android run [47884029672](https://github.com/jusnie/Derbis/actions/runs/47884029672)
  succeeded on `8afcefe`: optimized app compilation, both native captures and the
  isolated player unit tests. Both fresh PNGs were retrieved and visually
  inspected under `.report/player-audit/final/`. The close chevron, frosted
  circles, live album title, duration, large metadata and bare transport/dock
  icons render in both skins; no logged fatal/verifier error occurred.
- The native captures are not pixel-perfect copies of the supplied comparison:
  the extracted artwork backdrop is warm brown rather than the target's blue,
  the crop/type positioning differs, and no lyrics are loaded in this
  catalog-only capture. These differences are visible in the delivered PNGs;
  no reference photo, lyric or blue recolor was substituted after capture.
- iOS run `47884029664`: simulator-target app compilation succeeded, including
  the shared deck selection and colored, dissolving artwork backdrop. No iOS
  simulator runtime screenshot or playback claim is made.
- Local Kotlin/Swift syntax checks and `git diff --check` passed. Full repository
  fast/full quality gates are not green: they stop on existing workspace-wide
  findings in unrelated reference/preview/agent assets. Those files were not
  staged or changed for this task. The workspace has no local Java/Android SDK
  or Xcode; native build results come from the hosted runs above.
