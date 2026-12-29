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

skins = [
    'deck-apple13',
    'deck-apple13-lyrics',
    'app-home-light',
    'app-home-light-mid1',
    'app-home-light-mid2',
    'app-home-light-bottom',
    'app-home-dark',
    'app-home-dark-mid1',
    'app-home-dark-mid2',
    'app-home-dark-bottom',
    'app-library',
    'app-explore',
    'app-settings',
    'app-album',
    'app-artist',
    'app-queue',
    'app-receipt',
    'app-wrapped',
    'app-import',
    'app-lyric-share'
]
failed = []

try:
    if device['state'] != 'Booted':
        sim('boot', udid)
    sim('bootstatus', udid, '-b', timeout=180)
    time.sleep(5)
    sim('status_bar', udid, 'override', '--time', '9:41', '--batteryState', 'charged', '--batteryLevel', '100')
    sim('ui', udid, 'appearance', 'dark')

    app_path = 'build_derived/Build/Products/Debug-iphonesimulator/Derbis.app'
    print(f"Installing {app_path} onto simulator {udid}...")
    sim('install', udid, app_path)

    # Initial simulator warm-up launch
    print("Warming up simulator SpringBoard and app services...")
    try:
        sim('launch', udid, 'com.derbis.ios', '--player-visual-audit', '--skin', 'warmup', timeout=60)
        time.sleep(3)
        subprocess.run(['xcrun', 'simctl', 'terminate', udid, 'com.derbis.ios'], timeout=10)
    except Exception as we:
        print(f"Warm-up notice: {we}")
    time.sleep(2)

    for idx, skin in enumerate(skins):
        print(f"::group::capture iOS {skin}")
        try:
            try:
                if 'light' in skin:
                    sim('ui', udid, 'appearance', 'light', timeout=20)
                else:
                    sim('ui', udid, 'appearance', 'dark', timeout=20)
            except Exception as ae:
                print(f"Appearance switch notice for {skin}: {ae}")

            launched = False
            for attempt in range(1, 4):
                try:
                    subprocess.run(['xcrun', 'simctl', 'terminate', udid, 'com.derbis.ios'],
                                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=10)
                    time.sleep(1)
                    print(f"Launching com.derbis.ios with --player-visual-audit --skin {skin} (attempt {attempt})...")
                    sim('launch', udid, 'com.derbis.ios', '--player-visual-audit', '--skin', skin, timeout=60)
                    launched = True
                    break
                except Exception as le:
                    print(f"Launch attempt {attempt} notice ({le}). Retrying...")
                    time.sleep(3)
            if not launched:
                raise RuntimeError(f"Failed to launch com.derbis.ios for {skin} after 3 attempts")
            time.sleep(2)

            container = None
            try:
                container = Path(sim('get_app_container', udid, 'com.derbis.ios', 'data')) / 'Documents'
                container.mkdir(parents=True, exist_ok=True)
                (container / 'player-audit-status.txt').unlink(missing_ok=True)
                (container / 'player-audit-source.txt').unlink(missing_ok=True)
            except Exception as ce:
                print(f"Container retrieval notice: {ce}")

            # Pre-populate bundled art into container Documents
            if container:
                for img_path in Path('ios/Derbis/Resources').glob('*.*'):
                    if img_path.suffix.lower() in ('.jpg', '.png', '.jpeg'):
                        dest_file = container / img_path.name
                        if not dest_file.exists() or dest_file.stat().st_size < 1000:
                            try:
                                shutil.copyfile(img_path, dest_file)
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

    try:
        light_shots = [
            player_audit_dir / 'ios-app-home-light-player.png',
            player_audit_dir / 'ios-app-home-light-mid1-player.png',
            player_audit_dir / 'ios-app-home-light-mid2-player.png',
            player_audit_dir / 'ios-app-home-light-bottom-player.png'
        ]
        if all(s.exists() for s in light_shots):
            subprocess.run([
                'montage', '-geometry', '480x+10+10', '-tile', '4x1',
                *[str(s) for s in light_shots],
                str(player_audit_dir / 'ios-home-light-full-composite.png')
            ], check=False)

        dark_shots = [
            player_audit_dir / 'ios-app-home-dark-player.png',
            player_audit_dir / 'ios-app-home-dark-mid1-player.png',
            player_audit_dir / 'ios-app-home-dark-mid2-player.png',
            player_audit_dir / 'ios-app-home-dark-bottom-player.png'
        ]
        if all(s.exists() for s in dark_shots):
            subprocess.run([
                'montage', '-geometry', '480x+10+10', '-tile', '4x1',
                *[str(s) for s in dark_shots],
                str(player_audit_dir / 'ios-home-dark-full-composite.png')
            ], check=False)
    except Exception as ce:
        print(f"Composite generation notice: {ce}")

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
