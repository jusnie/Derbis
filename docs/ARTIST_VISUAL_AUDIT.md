# Artist visual audit

The `Artist UI visual audit` workflow builds an audit-only Android debug APK,
boots an API 35 emulator, and mounts the **production artist composable** using
live ArtistRepository / YoutubeMusicRepository data for Kanye West. It is a
rendering audit, **not full-app navigation or playback E2E**: playback/library
callbacks are inert in the debug host. No account or user library is used.
Missing catalog/track data fails the audit; there is no demo-data fallback.

## Running

Use a commit message beginning `[audit]` on `arena/b05b2e2f-derbis`. Other pushes
skip the expensive job. Workflow dispatch is also configured, subject to GitHub's
default-branch workflow availability. No APK/release is published. All downloads,
builds, data fetching and capture happen on GitHub, not the user's phone.

The host launches directly with adb, requiring both an audit-property build and
an explicit `visualAudit=true` intent. It is debug-only, never in release. This
avoids the failed instrumentation runner's shared Kotlin runtime ABI. The old
instrumentation source is retained but is not compiled/run by this workflow.

The host browses a real artist ID observed in a previous live run and retries
catalog lookup up to three times. When Graduation, Late Registration and Yeezus
are all present in the real response, it restricts **only the audit host's**
profile to those releases for reference comparison. Production remains
unfiltered. Release ordering/initial selection are still production behavior.
`artist-audit-source.txt` records the full catalog count and audit release names.
Tracks and images remain live, not bundled reference assets.

## Build isolation

`-PderbisVisualAudit=true` disables Compose source/trace metadata to avoid the
existing monolithic DerbisApp debug class-size limit and enables audit-only R8
optimization. Ordinary build settings are unchanged. `ArtistRenderState` is the
small production artist input, with an adapter from global state. Shared chrome
layout helpers/composition locals live outside DerbisAppKt so artist rendering
does not load unrelated monolithic player bytecode.

This isolation is **not** a fix or verification of the unrelated PlayerScreen
verifier failure observed in an earlier optimized audit build. Normal full-app
navigation still needs its own runtime verification.

## Outputs and retrieval

`android-artist-audit` workflow artifact (7-day retention) contains captures,
source metadata, build log and available test diagnostics. Raw artifact-storage
redirects are unavailable in this sandbox, so the exporter additionally stores
small images/diagnostics as Git blobs and emits `ARTIST_AUDIT_BLOB filename SHA`
notices. This changes no branch tree or commit. Retrieve exact bytes with:

```sh
gh api repos/jusnie/Derbis/git/blobs/SHA --jq .content | base64 -d > filename
```

The single-shell script collects diagnostics before emulator shutdown and bounds
adb calls with timeouts. It captures `01-artist-top.png` **even on failure**; a PNG
alone is never success evidence. It requires live catalog **and selected-release
tracks** before reporting ready. A ready run then swipes vertically and captures
`02-artist-tracks.png`. Artwork gets an additional eight-second settling period;
image loading must still be checked visually. Generated images stay outside Git
(e.g. `.report/`). Unit contracts run after successful capture.

## Observed status

- `47823710732`: app compiled; live Kanye West profile returned 16 albums.
  Artist rendering then triggered an unrelated PlayerScreen VerifyError through
  a shared layout helper. No visual pass.
- `47826641419`: app compiled; no verifier crash was recorded, but live artist
  search returned no albums. Capture failed its data guard. No visual pass.
- `47828877184`: **capture step passed** with a live 16-album catalog and
  selected Graduation tracks. Retrieved and visually inspected both native PNGs
  under `.report/artist-audit/success/`. Source metadata and private status say
  ready; numbered tracks and album covers are visibly populated. The job still
  failed at the subsequent unit-test step (reason not yet retrieved).

## First visual comparison

The supplied reference is `google_drive/All albums preview.png` (Android bottom
row). The captured screen has the stacked name, overlapping carousel, selected
artwork backdrop, equal action pills and numbered tracks. Scrolling visibly moves
the hero/name away and reveals more tracks. However, **the artist portrait is
missing**, so this is not a visual-match pass. Status-bar icons are also dark in
the isolated host. The live source metadata points to a wide Google-hosted
portrait/banner, whereas the production renderer had rewritten it as square.

Follow-up changes preserve the original provider URL for local cropping, try
sourced biography artwork on image failure, add portrait-load diagnostics, use
light system-bar icons in the audit host and correct cover corner radius to the
handoff's 14dp. These fixes are pending a fresh capture. They do not substitute
the reference portrait or any bundled image. The real provider may return a
different artist photo from the handoff, which is expected.

No unit-contract pass or iOS capture has been established. No full-app navigation
or playback E2E pass is claimed. Compilation alone is not a visual audit pass.

## iOS simulator audit

`[artist-ios-audit]` commits start the separate `Artist iOS simulator audit`
workflow on macOS. It generates the existing Xcode project, builds the complete
production SwiftUI app for simulator and launches GlassArtistView directly with
`--artist-visual-audit`. The entry override and status writer exist only when
compiled with `ARTIST_VISUAL_AUDIT`; ordinary builds retain RootView. It uses live
InnerTubeService artist/album fetching, existing playback/library services and
real artwork. No reference image or mock catalog is injected.

The script requires live albums/tracks, captures real simulator pixels even on
readiness failure, records source metadata and uses the same Git-blob transport.
It does not navigate the complete app or test playback, and currently captures
only the initial iOS view (no gesture automation). This workflow never packages
an IPA or publishes a release. Initial build/capture result is pending.

## Follow-up evidence

Android run `47832421471` captured both populated views again and confirmed Coil
successfully decoded the provider header. Native status-bar icon contrast is
corrected, but the hero still looked empty. A hosted fetch of the exact live
source URL (`47835198446`) established the image itself is entirely black. This
was a **source-artwork problem**, not proof of a Compose rendering failure.

The next revision reuses existing identity-checked Spotify/Apple portrait
repositories (already used by Explore), with bounded lookups and the original
YouTube image as fallback. No Wikipedia image policy is changed, and no handoff
portrait is injected. The audit now waits for portrait-source resolution and
also taps another album before scrolling. Results pending.

Unit compilation failed before executing the artist contracts because unrelated
existing tests reference removed APIs (CanonicalTrackMatcher, Samples surface,
AOD and TrackStoryModel). The next audit uses an explicit audit-only property to
compile just a copy of NativeArtistProfileTest from its unchanged canonical test
source. Ordinary test source sets and the broader suite are not changed or
claimed passing.

The initial iOS runs found full-app compiler blockers. Fixes preserve iOS 16
onChange compatibility, repair Artistpedia's view-builder expression and String
helper, biography cache/static-member typing, font classification and forwarding
of the existing viewport height to the Now Playing lens helper. These are compile
repairs, not a Home/Now Playing redesign. No iOS screenshot exists yet.
