# Android playback stability fixes

## Scope

User report: music unexpectedly stops or sounds laggy. No affected device, diagnostic log or reproducible stream was supplied. These changes address concrete source-level risks, not a claim that every reported interruption has been reproduced or resolved. They affect the shared Android playback engine across skins; iOS is unchanged.

## Changes

1. **Do not discard a stream that is still buffering successfully.** The service watchdog previously measured only playhead movement. While buffering, a stationary playhead is normal; fresh stream resolution after 15 seconds could discard a slowly filling buffer. It now observes significant buffer progress below six seconds of buffered audio before treating playback as stuck. Stopped downloads and sufficiently buffered frozen output still reach the existing bounded recovery path. Connectivity checks, startup/rebuffer preferences and recovery limits are unchanged.
2. **Keep delayed recovery attached to the request that started it.** Retry plans now identify the queue generation/index, track, media ID, URI and audio/video mode. They are checked after retry backoff. Async resolution is checked again before either queue replacement or player replacement, and is discarded if the playhead has moved significantly. A user skip, seek, mode change or naturally resumed stream wins over an older recovery. The requested resume position is kept separate from the observed position so deferred UI recovery can still resume from its intended point. Stale jobs do not release wake protection owned by newer playback. Existing pause, sleep-timer, audio-focus and headphone-disconnect behavior is retained.
3. **Reduce waveform work on the audio thread.** Waveform allocation/extraction/publication is limited to at most 30 updates per second instead of occurring for every decoder buffer. Every PCM buffer still passes through unchanged. Publication deliberately remains available with no StateFlow collectors because WaveSeek polls the current value; waveform capture is not removed.

## Automated coverage

New tests cover slow-but-advancing buffering, real stalled downloads, sufficiently buffered stuck output, READY-state output stalls, track/reset baselines, accumulating small progress, stale queue/track/URI/mode recovery, seek and natural progress during resolution, sticky restore, restore/write ordering, requested-vs-observed position wiring, waveform throttling, WaveSeek polling, PCM16/float byte transparency and flush/end-of-stream behavior.

The opt-in `playback-stability-check.yml` workflow compiles production Kotlin and runs these tests plus the existing recovery coordination, network resilience, adaptive stability, buffer policy, DSP, automation and offload policy tests. It uses the repository's existing isolated test-source mechanism rather than modifying unrelated legacy tests. The initial CI run compiled production Kotlin and passed all 22 new tests; the combined run passed 109/110. Its one failure was an existing 8D offload assertion comparing a Set directly to AudioOffloadDecision. The test now checks the actual blockers field and also asserts that offload is not allowed. No offload-policy behavior was changed for this assertion correction. The bounded rerun is now green: **110 selected tests passed**, including all 22 new tests. Production Android Kotlin compiled successfully.

Validated source revision: `115911a` (production fixes in `3cdd716`). CI: https://github.com/jusnie/Derbis/actions/runs/48257982624

This is a bounded JVM/production-compilation check, not a complete repository test run, APK release or device listening/performance test. Physical-device acceptance remains outstanding.

## Device acceptance still needed

- Play for 30+ minutes with the screen locked, including a low-memory phone.
- Stream over slow Wi-Fi/mobile, switch networks and briefly lose connectivity.
- Pause, seek, skip and switch audio/video mode while recovery is resolving.
- Test local/offline tracks and track-to-track transitions/crossfade.
- Verify wired/Bluetooth disconnection pauses and phone calls retain audio focus.
- Test with EQ/normalization/effects on and off, and visualizers visible/hidden.
- Verify WaveSeek continues learning an envelope without a visible visualizer.

For remaining reports, collect app build/version, device/Android version, streaming vs downloaded track, speaker vs Bluetooth, screen-lock behavior, effects in use and a playback diagnostic captured close to the interruption. Do not collect account tokens or signed stream URLs in public reports.
