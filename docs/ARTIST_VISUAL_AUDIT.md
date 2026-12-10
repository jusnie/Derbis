# Native artist visual audit

## Scope and evidence

The hosted audits render the **production Android composable / iOS SwiftUI view**
inside isolated app entry points, using live catalog, album-track and artwork
services. They are not HTML recreations, fixture snapshots or full-app navigation
E2E. Android playback/library callbacks are inert. No account/user library is
used, no APK/IPA is published and no release is created. All builds/downloads
happen on GitHub rather than on the user's phone.

Reference: `google_drive/All albums preview.png` and its supplied native Kotlin /
Swift handoff. Real catalog photography, text, order and durations can differ
from the reference. Missing data is not replaced with demo artists or artwork.

## Latest revision: white glass / Derbis AI

- Android run https://github.com/jusnie/Derbis/actions/runs/47857908347 **passed**:
  real native capture, carousel selection, Derbis AI section visibility and all
  four focused contracts (0 failures/errors/skips). No app crash was recorded.
- Fresh captures were retrieved and visually inspected under
  `.report/artist-audit/white-glass/`. Neutral white glass controls remain neutral
  across KIDS SEE GHOSTS / ye, while album backgrounds change. Artistpedia is
  absent; the white Derbis AI card explicitly discloses its not-connected state.
- The three-release audit restriction is **removed**. Live metadata confirms the
  full 16-album profile is used. Production was never restricted to three albums.
- iOS compile-only run https://github.com/jusnie/Derbis/actions/runs/47858093506
  **passed** for the complete simulator app with the new material/replacement.
  Simulator boot/capture was intentionally skipped, not claimed passing.
- The local screenshot Live Preview now serves only the updated captures in its
  main page. The earlier reference comparison remains historical evidence.
- Derbis AI is a clearly unavailable UI destination, **not an implemented AI
  generation service**. No Wikipedia or catalog facts are presented as AI output.

## Earlier established results (before white-glass revision)

### Android

Runs https://github.com/jusnie/Derbis/actions/runs/47837094597 and
https://github.com/jusnie/Derbis/actions/runs/47840510335 **passed**:

- APK compiled and ran on an API 35 emulator.
- Live Kanye West profile returned 16 albums. For reference comparison **only
  the audit host** restricts its profile to Graduation, Late Registration and
  Yeezus when all three exist in the live response. Production is unfiltered.
- Native screenshots were retrieved and visually inspected under
  `.report/artist-audit/final/`: `01-artist-top.png`,
  `03-artist-carousel.png`, `02-artist-tracks.png`.
- Tapping the real carousel changed Graduation to Yeezus, along with selected
  artwork, backdrop color and the corresponding live tracks. Vertical scrolling
  exposed more numbered tracks and the collapsed app bar.
- Focused artist contracts: **4 tests, 0 failures, 0 errors, 0 skipped**.

**Not a full visual-match pass:** the hero has no photograph. Independent hosted
fetches and visual inspection established that **both** the live YouTube header
and resolved Apple fallback are black images. Original files are preserved at
`.report/artist-audit/ios/source-portrait.jpg` and
`source-portrait-apple.jpg`; these are source probes, not app screenshots. A
successful image decode is not proof of a usable portrait. The final static
render-path change did not alter that source-data limitation. No reference photo
was substituted. Typography, metadata wording and carousel neighbor order also
differ from the supplied screenshot; pixel-perfect equivalence is not claimed.

The final native screenshots and a clearly labeled side-by-side comparison are
under `.report/artist-audit/final/`. The comparison only resizes/crops the supplied
reference and the actual emulator capture; it does not redraw the app. Focused
contracts passed again (4/4); no AndroidRuntime crash was recorded in the final
capture diagnostics.

Earlier runs `47828877184` and `47832421471` successfully captured populated
native views but their subsequent unit step failed to compile unrelated tests.
The broader existing suite still references removed APIs in matcher, Samples,
AOD and TrackStory tests; it is **not** claimed passing. The focused audit uses
`-PderbisArtistContractTestsOnly=true` to compile a copy of the unchanged canonical
NativeArtistProfileTest alone. Ordinary test source sets are unchanged.

### iOS

Hosted simulator workflow is implemented. Initial complete-app builds exposed
compiler blockers: Artistpedia's view-builder/String helper, biography cache /
static constant typing, font-case exhaustiveness, iOS 16 onChange compatibility,
missing forwarding of the existing viewport height to the Now Playing lens, and
a ListeningStatsStore type-check timeout. Targeted compile repairs were made;
these are not Home/Now Playing redesigns.

Runs `47840510381` and `47843931351` **successfully compiled the complete
simulator app**, but capture failed because `simctl bootstatus -b` timed out after
180 seconds, before app installation/launch. The final traceback is preserved at
`.report/artist-audit/ios/simulator-failure.txt`. **No iOS screenshot or runtime
pass is claimed.** Further hosted runs were stopped after identifying this
runner-level blocker. Intel macOS runner was selected to avoid GitHub's reported
arm64 capacity queue; simulator boot on Intel remains unresolved.

## How to run

- Android: commit message starts with `[audit]` on `arena/b05b2e2f-derbis`.
  Other pushes skip the job. Manual dispatch is configured, subject to GitHub's
  default-branch workflow availability.
- iOS: commit message contains `[artist-ios-audit]` on that branch. The separate
  simulator-only workflow never invokes the IPA/release workflow.
  `[artist-ios-build]` runs compilation only and skips known-blocked simulator boot.
- Job-level concurrency prevents an unrelated platform's skipped push from
  cancelling an active capture. Both jobs have explicit timeouts.

Android launches debug-only ArtistAuditActivity directly through adb, requiring
an audit-property build and a `visualAudit=true` intent. This avoids the failed
instrumentation runner's Kotlin shared-runtime ABI. The retained androidTest
source is not compiled/run by this workflow. Live artist-ID browsing uses an
identity observed in a previous successful fetch, with bounded retries. Both
catalog and selected-release tracks must be ready. The script then waits for
bounded portrait resolution, captures the top, selects another album, and scrolls.
It captures a PNG even on failure, so a PNG alone never proves readiness.

The production hero reuses existing identity-checked Spotify/Apple portrait
repositories already used by Explore, with YouTube artwork as fallback. No
Wikipedia image policy is changed and no reference portrait is injected.

The SwiftUI audit entry override/status writer compile only with
`ARTIST_VISUAL_AUDIT` and require `--artist-visual-audit`. Ordinary builds retain
RootView. The script boots an iPhone simulator, installs the complete app,
requires live albums/tracks, and captures actual simulator pixels. It currently
captures only the initial view, not iOS gesture/playback E2E.

## Build isolation and limitations

`-PderbisVisualAudit=true` disables Compose source/trace metadata to avoid the
existing monolithic DerbisApp debug class-size limit and enables audit-only R8.
Ordinary build settings are unchanged. ArtistRenderState is the small production
artist input, adapted from global state. Shared chrome helpers/composition locals
live outside DerbisAppKt so artist rendering does not load unrelated player
bytecode. This is **not** a fix/verification of the PlayerScreen verifier error
observed in an earlier optimized audit build. Full-app navigation still needs
separate runtime verification. No full suite or playback E2E pass is claimed.

## Artifact retrieval

Workflow artifacts `android-artist-audit` / `ios-artist-audit` retain screenshots,
source/status diagnostics and build logs for seven days. Raw artifact redirects
are unavailable in this sandbox, so the exporter additionally stores small,
explicitly allowlisted images/diagnostics as Git blobs and emits notices:

```
ARTIST_AUDIT_BLOB filename SHA
```

Retrieve exact bytes with:

```sh
gh api repos/jusnie/Derbis/git/blobs/SHA --jq .content | base64 -d > filename
```

This transport changes no branch tree or commit. Source-image probes are clearly
named `source-portrait.jpg`; they are **not app screenshots**. Generated evidence
stays outside Git under `.report/`. Diagnostics are collected before emulator /
simulator shutdown, with bounded subprocess calls.

## White glass / Derbis AI follow-up

This revision removes the three-release audit restriction and uses the full
live artist catalog. Artist action pills and top circular controls now sample a
screen-owned Android backdrop through the vendored blur/refraction renderer,
with desaturated samples and fixed white film/rims. This is independent of skin;
unsupported/reduced-effects/high-contrast configurations keep an explicit safe
fallback. iOS uses native ultra-thin material and white film, respecting Reduce
Transparency. Album-art backgrounds remain album-reactive; control/AI styling is
neutral white.

Artistpedia's biography, facts, timeline and related-artist content are removed
from both native artist views, including the options-sheet destination. They
are replaced by Derbis AI with an explicit not-connected state: no generation
backend exists, and no Wikipedia/catalog text is relabeled as AI output. The
Android audit now also finds/captures the Derbis AI section. Fresh Android runtime
and screenshot verification passed in run 47857908347; iOS compilation passed in
47858093506. See the latest-revision results above.

## Floating top controls (follow-up)

The Android artist bar no longer draws the scroll-dependent full-width black
scrim or bottom hairline. Its two white-glass controls remain outside LazyColumn,
aligned to TopCenter with explicit overlay z-order. A screen-local inset reserves
the status-bar slot even when the app's immersive scroll policy hides the system
bar, preventing an additional vertical jump. Only the center title fades in as
the hero scrolls away. iOS already keeps its top controls outside ScrollView
without a scroll-triggered dark bar, so no iOS behavior change was needed.

The native audit now records the Back/Options accessibility bounds before and
after scrolling and asserts they are identical, exporting `chrome-bounds.json`.
The assertion helper has local positive/moved/missing-target tests. Hosted Android
run [47864099924](https://github.com/jusnie/Derbis/actions/runs/47864099924)
passed compilation, native capture, the fixed-position assertion and the isolated
artist unit contracts on revision `7248995`. Back remained at
`[32,84][158,210]` and Options at `[922,84][1048,210]` before/after scrolling.
The fresh top and scrolled screenshots were visually inspected: the white-glass
circles remain fixed and no full-width dark scroll bar is present. Evidence is
under `.report/artist-audit/pinned-controls/`; the local screenshot viewer uses
these new captures. The bounds check tests position, not opacity; the no-scrim
observation comes from screenshot inspection. This remains a direct native
artist-host audit, not full navigation/playback E2E or an iOS runtime test.
