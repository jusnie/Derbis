"""Pointer-driven tap/drag tests of the production APPLE progress component, not audio E2E."""
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

base = Path('audit-output/player-audit')
package = 'com.derbis.app.debug'

def adb(*args):
    return subprocess.check_output(['adb', *map(str, args)], timeout=30)

def dump(name):
    adb('shell', 'uiautomator', 'dump', '/sdcard/apple-progress.xml')
    raw = adb('exec-out', 'cat', '/sdcard/apple-progress.xml')
    (base / f'apple-seek-{name}-window.txt').write_bytes(raw)
    return ET.fromstring(raw)

def bounds(node):
    return list(map(int, re.findall(r'\d+', node.get('bounds', ''))))

def events():
    raw = adb('exec-out', 'cat', f'/sdcard/Android/data/{package}/files/apple-seek-events.txt').decode()
    return [float(x) for x in raw.splitlines() if x.strip()]

adb('shell', 'wm', 'size', '1080x2340')
adb('shell', 'wm', 'density', '420')
adb('shell', 'settings', 'put', 'system', 'font_scale', '1.0')
adb('shell', 'am', 'force-stop', package)
adb('shell', 'am', 'start', '-W', '-n', f'{package}/com.yasuda.derbis.ui.PlayerAuditActivity',
    '--ez', 'visualAudit', 'true', '--ez', 'localFixture', 'true', '--es', 'skin', 'apple', '--es', 'fixture', 'seek')
time.sleep(6)
root = dump('initial')
sliders = [n for n in root.iter('node') if n.get('class', '').endswith('SeekBar')]
assert len(sliders) == 1, 'Production accessible slider missing'
slider = sliders[0]
assert slider.get('enabled') == 'true'
x1, y1, x2, y2 = bounds(slider)
assert y2 - y1 >= 126, f'Seek touch target smaller than 48dp at density 420: {slider.attrib}'
y = (y1 + y2) // 2
x25 = round(x1 + (x2 - x1) * 0.25)
x75 = round(x1 + (x2 - x1) * 0.75)
assert events() == []
adb('shell', 'input', 'tap', x25, y)
time.sleep(1)
after_tap = events()
assert len(after_tap) == 1 and abs(after_tap[-1] - 0.25) < 0.02, after_tap
(base / 'apple-seek-quarter.png').write_bytes(adb('exec-out', 'screencap', '-p'))
adb('shell', 'input', 'swipe', x25, y, x75, y, 1000)
time.sleep(1)
after_drag = events()
assert len(after_drag) == 2 and abs(after_drag[-1] - 0.75) < 0.02, after_drag
(base / 'apple-seek-three-quarters.png').write_bytes(adb('exec-out', 'screencap', '-p'))
root = dump('after-drag')
unknown = next(n for n in root.iter('node') if n.get('text') == 'Unknown duration')
b = bounds(unknown)
adb('shell', 'input', 'tap', (b[0] + b[2]) // 2, (b[1] + b[3]) // 2)
time.sleep(1)
root = dump('unknown')
slider = next(n for n in root.iter('node') if n.get('class', '').endswith('SeekBar'))
assert slider.get('enabled') == 'false', 'Unknown duration still seekable'
b = bounds(slider)
adb('shell', 'input', 'tap', (b[0] + b[2]) // 2, (b[1] + b[3]) // 2)
time.sleep(1)
assert events() == after_drag, 'Disabled seek dispatched a callback'
(base / 'apple-seek-unknown.png').write_bytes(adb('exec-out', 'screencap', '-p'))
(base / 'apple-seek-interactions.txt').write_text(
    'Production AppleMusicSeekbar pointer probe, not audio playback E2E.\n'
    f'48dp-or-larger native touch target: {x2-x1}x{y2-y1}px.\n'
    f'Tap 25% -> one callback: {after_tap}.\n'
    f'Drag to 75% -> exactly one additional release callback: {after_drag}.\n'
    'Unknown duration -> accessible slider disabled; pointer tap dispatched no callback.\n')
print('::notice::APPLE_PROGRESS_PASS tap, drag, release callback count, accessible target, unknown-duration disabled')
