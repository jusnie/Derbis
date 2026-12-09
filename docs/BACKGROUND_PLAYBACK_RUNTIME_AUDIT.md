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
