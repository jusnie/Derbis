"""Capture production SwiftUI Now Playing screens on the iOS Simulator."""
import json
from pathlib import Path
import shutil
import subprocess
import time
import traceback

output = Path('audit-output')
player_audit_dir = output / 'player-audit'
player_audit_dir.mkdir(parents=True, exist_ok=True)


def sim(*args, timeout=90):
    result = subprocess.run(['xcrun', 'simctl', *args], stdout=subprocess.PIPE,
                            stderr=subprocess.STDOUT, text=True, timeout=timeout)
    if result.returncode:
        raise RuntimeError(f'simctl {args!r} exited {result.returncode}: {result.stdout[-6000:]}')
    return result.stdout.strip()


devices = json.loads(sim('list', 'devices', 'available', '-j'))['devices']
phones = [device for runtime, entries in devices.items() if 'iOS' in runtime
          for device in entries if device['name'].startswith('iPhone') and device['isAvailable']]
if not phones:
    raise RuntimeError('No available iPhone simulator')
preferred = [p for p in phones if '16' in p['name'] or '15' in p['name']]
device = preferred[0] if preferred else phones[0]
udid = device['udid']
print(f"Using iOS simulator: {device['name']} ({udid})")

skins = ['deck-apple13', 'deck-apple13-lyrics', 'default', 'poster']
failed = []

try:
    if device['state'] != 'Booted':
        sim('boot', udid)
    sim('bootstatus', udid, '-b', timeout=180)
    sim('status_bar', udid, 'override', '--time', '9:41', '--batteryState', 'charged', '--batteryLevel', '100')
    sim('ui', udid, 'appearance', 'dark')

    app_path = 'build_derived/Build/Products/Debug-iphonesimulator/Derbis.app'
    print(f"Installing {app_path} onto simulator {udid}...")
    sim('install', udid, app_path)

    for idx, skin in enumerate(skins):
        print(f"::group::capture iOS {skin}")
        try:
            if idx > 0:
                try:
                    subprocess.run(['xcrun', 'simctl', 'terminate', udid, 'com.derbis.ios'],
                                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=5)
                except Exception:
                    pass
                time.sleep(1)

            print(f"Launching com.derbis.ios with --player-visual-audit --skin {skin}...")
            sim('launch', udid, 'com.derbis.ios', '--player-visual-audit', '--skin', skin)
            time.sleep(2)

            container = None
            try:
                container = Path(sim('get_app_container', udid, 'com.derbis.ios', 'data')) / 'Documents'
                container.mkdir(parents=True, exist_ok=True)
            except Exception as ce:
                print(f"Container retrieval notice: {ce}")

            # Try to fetch real album art into container Documents if not already present
            if container:
                art_file = container / 'audit-art.jpg'
                if not art_file.exists() or art_file.stat().st_size < 1000:
                    try:
                        subprocess.run([
                            'curl', '--fail', '--location', '--max-time', '20',
                            'https://yt3.googleusercontent.com/gj8tAERbPzlAoLI6knG2Yv1JiB9kv_pFwckfFHWUS6RcnQonszeMyxTdDEdOxCRNFmMezvwEBeRPwNSy3Q=w720-h720-l90-rj',
                            '-o', str(art_file)
                        ], timeout=25, check=False)
                    except Exception:
                        pass

            status = 'loading'
            if container:
                status_file = container / 'player-audit-status.txt'
                for _ in range(40):
                    if status_file.exists():
                        try:
                            status = status_file.read_text().strip()
                        except Exception:
                            pass
                    if status == 'ready' or status.startswith('error:'):
                        break
                    time.sleep(1)

            print(f"Status for {skin}: {status}")
            time.sleep(4)  # Allow SwiftUI layout and blur shaders to stabilize

            dest = player_audit_dir / f'ios-{skin}-player.png'
            sim('io', udid, 'screenshot', str(dest))
            print(f"Captured iOS screenshot for {skin}: {dest} ({dest.stat().st_size} bytes)")

            if container:
                source_file = container / 'player-audit-source.txt'
                if source_file.exists():
                    shutil.copyfile(source_file, player_audit_dir / f'ios-{skin}-source.txt')

            if status != 'ready':
                print(f"::warning::iOS player reported status for {skin}: {status}")
        except Exception as e:
            print(f"::warning::Failed to capture iOS {skin}: {e}")
            failed.append(f"{skin}:exception")
            (player_audit_dir / f'ios-{skin}-error.txt').write_text(traceback.format_exc())
            traceback.print_exc()
        finally:
            print("::endgroup::")

    (player_audit_dir / 'ios-device-info.txt').write_text(
        f"Simulator: {device['name']}\nUDID: {udid}\nCaptured skins: {skins}\nFailed: {failed}\n"
    )

except Exception:
    (output / 'ios-player-audit-error.txt').write_text(traceback.format_exc()[-16000:])
    raise
finally:
    subprocess.run(['xcrun', 'simctl', 'shutdown', udid], timeout=30, check=False)

if failed:
    print(f"::warning::iOS player capture had issues with skins: {failed}")
