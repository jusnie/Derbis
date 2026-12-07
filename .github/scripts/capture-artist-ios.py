"""Actual simulator pixels from the production SwiftUI artist view, using live services."""
import json
from pathlib import Path
import shutil
import subprocess
import time
import traceback

output = Path('audit-output')
(output / 'artist-audit').mkdir(parents=True, exist_ok=True)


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
device = phones[0]
udid = device['udid']
container = None
try:
    if device['state'] != 'Booted':
        sim('boot', udid)
    sim('bootstatus', udid, '-b', timeout=180)
    sim('status_bar', udid, 'override', '--time', '9:41', '--batteryState', 'charged', '--batteryLevel', '100')
    sim('ui', udid, 'appearance', 'dark')
    sim('install', udid, 'build_derived/Build/Products/Debug-iphonesimulator/Derbis.app')
    container = Path(sim('get_app_container', udid, 'com.derbis.ios', 'data')) / 'Documents'
    sim('launch', udid, 'com.derbis.ios', '--artist-visual-audit')
    status = 'loading'
    for _ in range(90):
        status_file = container / 'artist-audit-status.txt'
        if status_file.exists():
            status = status_file.read_text().strip()
        if status == 'ready' or status.startswith('error:'):
            break
        time.sleep(2)
    time.sleep(10)  # Let live artwork settle; visual inspection is still required.
    sim('io', udid, 'screenshot', str(output / 'artist-audit' / 'ios-01-artist-top.png'))
    (output / 'direct-capture.txt').write_text(
        f'Actual iOS simulator: {device["name"]}\nProduction GlassArtistView, live catalog.\nStatus: {status}\n')
    if status != 'ready':
        raise RuntimeError(f'Live artist screen not ready: {status}')
except Exception:
    (output / 'direct-capture.txt').write_text(traceback.format_exc()[-16000:])
    raise
finally:
    if container:
        source = container / 'artist-audit-source.txt'
        if source.exists():
            shutil.copyfile(source, output / source.name)
    subprocess.run(['xcrun', 'simctl', 'shutdown', udid], timeout=30, check=False)
