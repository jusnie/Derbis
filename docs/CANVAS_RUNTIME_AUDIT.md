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
