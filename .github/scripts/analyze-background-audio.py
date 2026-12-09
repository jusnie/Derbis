"""Measure sustained silence in host-captured emulator output during native audit phases.

The generated fixture has no intended silence. Intentional audio-focus interruption is excluded.
This is an emulator output measurement, not a physical speaker/Bluetooth listening test.
"""
import array
import json
import math
from pathlib import Path
import sys
import wave

root = Path(sys.argv[1] if len(sys.argv) > 1 else 'audit-output')
report_path = root / 'background-playback-audit/results.json'
summary_path = root / 'background-playback-audit/audio-output-summary.json'
summary_path.parent.mkdir(parents=True, exist_ok=True)
summary = {'status': 'inconclusive', 'silenceThresholdRms': 0.0015, 'gapLimitMs': 100, 'phases': []}
exit_code = 2
try:
    report = json.loads(report_path.read_text())
    capture_start_ms = float((root / 'capture-start-ms.txt').read_text())
    with wave.open(str(root / 'emulator-output.wav'), 'rb') as recording:
        assert recording.getsampwidth() == 2, 'Capture must be signed 16-bit PCM'
        rate, channels, frames = recording.getframerate(), recording.getnchannels(), recording.getnframes()
        assert frames > 0, 'No emulator audio frames captured'
        for phase in report['phases']:
            if phase['name'].startswith('intentional-'):
                continue
            start = int((phase['startWallMs'] - capture_start_ms) * rate / 1000)
            end = int((phase['endWallMs'] - capture_start_ms) * rate / 1000)
            assert 0 <= start < end <= frames, f"Capture does not cover {phase['name']}"
            recording.setpos(start)
            block_frames = max(1, rate // 50)  # 20ms blocks
            silence_frames = longest_silence = signal_blocks = total_blocks = 0
            remaining = end - start
            while remaining:
                count = min(block_frames, remaining)
                pcm = array.array('h', recording.readframes(count))
                if sys.byteorder != 'little':
                    pcm.byteswap()
                rms = math.sqrt(sum(value * value for value in pcm) / max(1, len(pcm))) / 32768
                if rms < summary['silenceThresholdRms']:
                    silence_frames += count
                    longest_silence = max(longest_silence, silence_frames)
                else:
                    signal_blocks += 1
                    silence_frames = 0
                total_blocks += 1
                remaining -= count
            result = {
                'name': phase['name'], 'longestSilenceMs': round(longest_silence * 1000 / rate, 2),
                'signalBlockFraction': round(signal_blocks / max(1, total_blocks), 4),
                'audioUnderruns': phase['audioUnderruns'], 'playheadStationaryMs': phase['longestStationaryMs'],
            }
            summary['phases'].append(result)
    assert summary['phases'], 'No measured playback phases'
    assert all(phase['signalBlockFraction'] > 0.25 for phase in summary['phases']), 'Missing/mostly silent emulator output; cannot validate audible continuity'
    gaps = [phase for phase in summary['phases'] if phase['longestSilenceMs'] > summary['gapLimitMs']]
    summary['status'] = 'gaps_detected' if gaps else 'no_silence_over_100ms'
    summary['nativeTestStatus'] = report['status']
    summary['underrunsObserved'] = sum(phase['audioUnderruns'] for phase in summary['phases'])
    exit_code = 1 if gaps or summary['underrunsObserved'] or report['status'] != 'passed' else 0
except (AssertionError, OSError, ValueError, KeyError, wave.Error) as error:
    summary['reason'] = str(error)
finally:
    summary_path.write_text(json.dumps(summary, indent=2))
    print('::notice::BACKGROUND_AUDIO_OUTPUT ' + json.dumps(summary))
sys.exit(exit_code)
