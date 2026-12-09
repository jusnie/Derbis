# Native background playback runtime audit

## Purpose

Reproduce the report that music cuts in and out when the listener opens another app. The workspace itself has no Android SDK, Java, emulator or attached phone. This opt-in CI workflow runs the real MainActivity and PlaybackService on an API 35 Android emulator, rather than treating browser previews or JVM tests as playback evidence.

## Test setup

- A fresh, disposable emulator; no user account, library or credentials.
- Generated 440 Hz PCM WAV tone, played through the production MediaSession/ExoPlayer/AudioTrack path.
- One local-file pass and one paced, range-capable loopback HTTP pass. This exercises HTTP loading but does not simulate mobile Internet, YouTube resolution or network handover.
- In each pass: foreground (6s), Android Settings (20s), launcher/Home (8s), screen off (12s), return to Derbis (6s).
- Collect position/state/buffer/suppression samples every ~100ms, rebuffer events, errors and audio-underrun events. Assert no unexpected pause, rebuffer, error or stationary playhead of 750ms or longer in the observed phases.
- Capture emulator output to a host PulseAudio null sink; analyze 20ms RMS windows for unintended silence exceeding 100ms. Missing output is explicitly inconclusive, never a silent pass.
- Separately request temporary audio focus and check that Derbis suppresses playback and resumes when focus is returned. This intentional interruption is excluded from silence analysis.
- Capture native Derbis and Settings screenshots, structured results and audio-system/crash diagnostics.

## Running

The `Native background playback audit` workflow runs for a commit beginning `[background-audio-audit]` on the current working branch. It can also be dispatched once GitHub recognizes the workflow. It builds debug app/instrumentation APKs using `-PderbisVisualAudit=true -PderbisBackgroundPlaybackAudit=true`. These flags only add isolated instrumentation sources and audit-only ABI keep rules; production playback behavior, permissions and release configuration are not changed.

Small, generated screenshots/reports are exported as API-accessible Git blobs using the existing audit transport, without adding artifacts to a branch tree. The full recording and diagnostic archive remain short-lived Actions artifacts. No APK release is published.

## Limits

Even a successful run does not establish physical-phone, Bluetooth, OEM battery-manager, arbitrary competing-app or real-network behavior. Sub-100ms output interruptions may not fail the silence threshold. Emulator underruns and capture failures must be reported, not explained away. An observed failure is evidence to investigate, not automatically a production-code defect.

## Results

First run: https://github.com/jusnie/Derbis/actions/runs/48263218347 (`44d719a`). The app and instrumentation APKs built and installed, but MainActivity failed before playback with an Android VerifyError in DerbisViewModel (invalid invocation register count). No continuity/audio result was obtained. An audit-build optimization interaction was suspected; a retry uses the same non-debuggable, release-style optimization already enabled for the existing player visual audit. This is an audit-build change, not a claim that a production crash or background-audio defect has been fixed.

The analyzer was smoke-tested against a continuous tone and an injected ~146ms gap, which it correctly distinguishes. Preparation checks are not a native playback pass. Retry: https://github.com/jusnie/Derbis/actions/runs/48265818745 (`fbfaaa6`). The native app launched. All five local-file phases completed without unexpected pauses, player errors or rebuffers. One AudioTrack underrun was reported while opening Settings (500ms sink buffer, 623ms since last feed). That is not a clean audio pass even though sampled playback position continued. Local Home/screen-off/return phases reported no underruns. The HTTP fixture failed to start with error 2000 / Source error, so HTTP/focus coverage was incomplete. The first script did not analyze partial recordings after instrumentation failure; the next run fixes evidence collection, not the playback engine, and includes source-error stack traces. Audible continuity remains unverified.


### Latest outcome

Follow-up https://github.com/jusnie/Derbis/actions/runs/48269475333 (`b2a36f5`, two attempts) lost the instrumentation/ADB connection with exit 255 before any phase report was collected. Output analysis correctly reported **inconclusive**, not a pass. These attempts do not replace or invalidate the completed local-file measurements from run 48265818745, and they provide no new evidence about the playback engine. No additional production playback changes were made based on an unstable emulator run.

| Completed local phase (run 48265818745) | Unexpected pauses | Rebuffers | Underruns |
| --- | ---: | ---: | ---: |
| Derbis foreground ~6s | 0 | 0 | 0 |
| Opening/using Android Settings ~20s | 0 | 0 | **1** |
| Home ~8s | 0 | 0 | 0 |
| Screen off ~12s | 0 | 0 | 0 |
| Return to Derbis ~6s | 0 | 0 | 0 |

**Conclusion:** native app-switching was actually exercised, and a sink starvation event was observed while opening Settings. State/playhead continuity is insufficient to call this fixed. The emulator event may reflect scheduling/load and is not proof of the user's physical-device root cause. The HTTP fixture, intentional-focus check and captured audible-output continuity remain unverified. The next useful evidence is a stable native run with the source-error cause and/or the affected phone's AudioTrack/system trace while reproducing the problem. Do not increase buffers, disable settings or remove audio features merely to make this audit green.

## Output-reserve fix (follow-up)

The observed 623ms feed interval exceeded Media3 1.11.1's default 500ms PCM output reserve. This is a decoded-output starvation risk, not a compressed-data rebuffer. `PlaybackAudioOutput` now configures a bounded 1,000ms PCM target on `AudioTrackAudioOutputProvider` itself. It is shared by both decks and every recovery/AAudio provider rebuild. Upstream passes that configured provider into the Oboe wrapper as its AudioTrack delegate; F-Droid returns it directly. Setting the deprecated buffer option on `DefaultAudioSink` alongside a custom output provider would be invalid and would not fix the wrapper's delegate.

This is a targeted resilience fix, not proof of the original phone's root cause. PCM data, processors, enabled effects, user buffer profiles, focus handling, crossfade and output routing remain intact. Encoded passthrough/offload retain Media3 sizing. The tradeoff is up to 500ms more queued decoded audio (~192KB total at 48kHz stereo PCM16); audible responses to DSP changes can therefore take longer, while Media3's normal pause/seek/flush semantics remain in place. Delays longer than the reserve can still underrun.

Six new regression checks cover the observed feed gap, mono/sample rates, platform minimum, playback speed/frame alignment, unchanged encoded/offload sizing, and both-deck/rebuild/flavor wiring. Native audit now runs these plus the previous 110 checks. Emulator RAM is bounded to 2GB, capture resolution to 720x1560, with live crash/audio logging and early JSON checkpoints so a disconnected emulator cannot erase all evidence. These infrastructure adjustments mean native before/after timing comparisons are not controlled benchmarks. Production compile and all **116/116 JVM regression tests passed** on `a793355`: https://github.com/jusnie/Derbis/actions/runs/48361401485. The six new output-reserve checks all passed, with no skipped tests. Both app and instrumentation APKs built. Emulator bootstrap then exited 1 in approximately ten seconds, before instrumentation produced any output. Native playback validation is still pending; a directly logged SDK/AVD/emulator launcher replaces the opaque wrapper for the retry. No production source has changed since that passing compile/test run.

API reference checked against the pinned version:
- https://github.com/androidx/media/blob/1.11.1/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/audio/DefaultAudioTrackBufferSizeProvider.java
- https://github.com/androidx/media/blob/1.11.1/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/audio/AudioTrackAudioOutputProvider.java

### Fixed-build native results

Run https://github.com/jusnie/Derbis/actions/runs/48365896100 (`34c9f74`; production playback source unchanged from `a793355`):

- **116/116 JVM regression tests passed**, zero failures/errors/skips, and both APKs built.
- The direct emulator launcher booted successfully and ran the real MainActivity/PlaybackService.
- **All five local-file phases completed with zero underruns, unexpected pauses, rebuffers and player errors.** Settings ran for 20.126s and advanced 20.084s; the longest sampled stationary interval was 135ms. Home/screen-off/return also completed. This is bounded local-engine evidence, not a controlled performance comparison or physical-phone acceptance.
- AudioFlinger's native log confirms `frameCount 48000` at 48kHz (one-second reserve), so the new provider configuration reached the actual output, not just the JVM policy test.
- The HTTP fixture's precise cause is now known: `IOException: Cleartext HTTP is only allowed for live radio`, from the production routing data source. This is expected security enforcement, not evidence that the fix broke ordinary HTTPS streaming. The audit's generic loopback-HTTP fixture was invalid. Do **not** loosen production security to make it play; future streaming validation needs a permitted HTTPS fixture. The subsequent focus check was not reached.
- The captured PulseAudio stream contained no usable signal. The analyzer correctly returned **inconclusive**, not a continuity pass. Native output telemetry is available, but audible gaps, Bluetooth and OEM/device behavior are not validated.

**Overall Actions status remains failed** because of the unsupported HTTP fixture and unavailable captured signal. The successful compile/JVM results and completed local native checks must not be reported as a fully green end-to-end audit. The output-reserve fix is implemented and locally exercised; validation on the affected phone remains required before declaring the original symptom resolved.
