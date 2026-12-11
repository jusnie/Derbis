# Canvas and animated artwork runtime check

## Scope

User requested checking the app's Canvas / animated artwork, including the new
Spotify Classic player. Code inspection confirms its portrait immersive branch
uses `MotionArtworkLayer` and its normal/wide stage routes through the shared
`PlayerArtworkHero`. Video loops use Media3 ExoPlayer with muted audio and repeat
one. The animated-artwork preference is off by default; animations, Lite Mode,
video mode, lifecycle, network policy, battery saver and low-RAM gates also apply.
No Spotify login is required for non-Spotify artwork providers. A miss/error
must retain the static cover, not animate a fabricated fallback.

Previous Classic visual fixtures explicitly disabled motion. Their screenshots
were **not evidence that Canvas playback works**.

## New native audit

`canvas-runtime-audit.yml` builds the current branch and runs the existing
Classic, motion-layer, scaling, static-cover, network-policy and identity tests.
Its emulator runs the production `DerbisNowPlaying`/Spotify Classic scene with
generated local fixtures injected through the debug-only audit activity:

- portrait MP4 → immersive Canvas; square HLS → animated artwork in the hero;
- assert real Media3 first-frame callback, nonblank surface and changed pixels
  between settled screenshots (not just successful preparation);
- background/resume → lifecycle gate closes and another first frame on resume;
- preference disabled / Lite Mode / no match → no decoder preparation;
- invalid file → actual player error and stable/nonblank cover fallback;
- retain original native screenshots, logs and a six-second screen recording.

The audit does not change production gates, use a fake player, weaken network
security, or claim that local fixtures came from Spotify/Apple. **Live provider
lookup, matching and external stream reachability are a separate concern and are
not certified by generated local video playback.** The environment's outbound
allowlist does not permit directly probing those provider hosts here.

Status: local Kotlin/shell/YAML/whitespace checks pass. Hosted native check pending.

## First hosted attempt

Run `48799994209` at `39875ff` compiled/assembled and passed **57/57 selected
unit tests**. Native verification was inconclusive: the full-system logcat dump
returned exit 255 with only a partial startup log; no first-frame result or
screenshot was obtained. Do not count this as either working playback or an app
crash (the AndroidRuntime crash file was empty).

Narrow/retry runtime log retrieval to the app PID and pull fixture configuration
before polling. Source review also identified that the cache's upstream factory
was HTTP-only; a `file:` fixture cannot exercise that input. Wrap the *same*
secured OkHttp upstream in Media3 `DefaultDataSource.Factory`, the standard
scheme dispatcher, retaining the cache, HTTPS client and all policy gates.
This permits local artwork inputs without a cleartext exception or replacement
player. It is a transport-compatibility change for local media, **not evidence of
a problem/fix with live HTTPS Canvas**. Added a regression contract for the
wrapper and preserved HTTP factory. Native rerun pending.

## Second hosted attempt

Run `48805551622` at `7e8c8f3`: build/assemble and **58/58 selected tests pass**.
Native MP4 preparation hit `EACCES` reading the fixture: source diagnostics show
`fileExists=false`, with `enabled=true`, `lite=false`, network/local policy both
true. The fixture directory had been created by adb shell after clearing app
data, rather than by its owning app. This is a scoped-storage fixture problem,
not evidence that provider HTTPS playback is broken. The app's error fallback
ran; no AndroidRuntime fatal was recorded. The run did not certify MP4/HLS video.

A second harness issue: visual-audit APKs intentionally use release optimization
(`DEBUG=false`) to avoid the oversized state-copy DEX bridge, so application
startup does not plant a Timber debug tree. The explicitly opted-in debug audit
host now installs the diagnostic tree and creates its own fixture directory;
the script initializes that host **before** pushing media. Production startup
and scoped-storage permissions remain unchanged. Native rerun pending.

## Third hosted attempt

Run `48809595981` at `0163fc1`: **58/58 tests pass** and Media3 now emits real
MP4 `FIRST_FRAME` callbacks (including another after a loop). The file exists
and network/local gates are open. However, screenshots show an emulator **Pixel
Launcher isn't responding** system modal obscuring/dimming the app; the native
pixel assertion correctly fails rather than declaring the decoded frames to be
visible animation. No app fatal is recorded. This is not a successful native
visual audit, and HLS/gate/lifecycle checks have not yet run.

Keep the failed screenshots. Add an XML-guarded dismissal for that exact launcher
ANR only; any app ANR/error dialog still fails. Strengthen the image check to
require the generated video pattern's strong colours, not merely pixel changes
from a modal. Do not loosen the brightness/variation assertion or hide dialogs
with system-wide settings. Runtime rerun pending.

## Verified result — `bca2765`

[Run 48814026110](https://github.com/jusnie/Derbis/actions/runs/48814026110), job
`150084748405`, is **green**: compiled/assembled and **58/58 targeted tests pass**.
All seven runtime checks pass on the production Spotify Classic scene:

| Check | Native result |
| --- | --- |
| Portrait MP4 Canvas | First frame, visible generated pattern, frame delta 2.549/255; nonblank stddev 93.117 |
| Square HLS animated artwork | First frame, visible generated pattern, frame delta 19.431/255; stddev 119.207 |
| Background → resume | Lifecycle gate closed; first-frame count increased 6 → 7 after resume |
| Animated artwork disabled | No decoder preparation; stable cover (delta 0) |
| Lite Mode | No decoder preparation; stable cover (delta 0) |
| No match | No decoder preparation; stable cover (delta 0) |
| Invalid local media | Real player error, no first frame; stable nonblank cover (delta 0) |

Downloaded 48 evidence files (12 PNGs, logs, results, and an actual six-second
native screen recording) to ignored `.report/canvas-runtime/native-bca2765/`.
Reviewed MP4 immersive Canvas, square HLS hero and invalid-file fallback captures:
the generated pattern is visibly rendered; the line-only seekbar is also present.
No launcher-dialog dismissal was needed on this successful run, and no native app
fatal was logged. The separate evidence page is the `canvas-check-bca2765/`
subdirectory of the local 4184 preview, labeled with this exact revision.

**Conclusion:** MP4/HLS decoding, visible rendering, looping, lifecycle behavior
and the tested gates/fallbacks work in this Android emulator check. The generated
fixtures deliberately bypass provider lookup; **live Spotify/Apple matching,
HTTP cache/network playback and coverage for individual songs remain unverified**.
The native checks do not certify every skin/device or song-audio playback. This
58-test targeted suite also does not erase the known failures in the broader
lyrics-clock suite. Settings must have Animations + Animated artwork enabled and
Lite Mode off; no-match tracks intentionally remain static.
