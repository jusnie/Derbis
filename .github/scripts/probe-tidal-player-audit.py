"""Native regressions for narrow footer hit targets and original artist callback indices."""
from pathlib import Path
import re
import subprocess
import struct
import time
import xml.etree.ElementTree as ET

base = Path('audit-output/player-audit')
package = 'com.derbis.app.debug'

def adb(*args):
    return subprocess.check_output(['adb', *map(str, args)], timeout=30)

def bounds(node):
    return list(map(int, re.findall(r'\d+', node.get('bounds', ''))))

root = ET.parse(base / 'tidal-compact-long-window.txt').getroot()
parents = {child: parent for parent in root.iter() for child in parent}
targets = {}
for label in ('Queue', 'Player', 'Lyrics', 'Share song', 'More'):
    matches = [n for n in root.iter('node') if n.get('content-desc') == label]
    assert matches, f'Compact footer lost {label}'
    node = max(matches, key=lambda n: bounds(n)[1])
    while node.get('clickable') != 'true' and not (label == 'Player' and node.get('selected') == 'true') and node in parents:
        node = parents[node]
    assert node.get('clickable') == 'true' or (label == 'Player' and node.get('selected') == 'true'), f'No actionable/selected target for {label}'
    targets[label] = bounds(node)
for label, (x1, y1, x2, y2) in targets.items():
    assert x2 > x1 and y2 > y1, (label, targets)
    for other, (a1, b1, a2, b2) in targets.items():
        if label == other:
            continue
        assert min(x2, a2) <= max(x1, a1) or min(y2, b2) <= max(y1, b1), (label, other, targets)
(base / 'tidal-compact-hit-targets.txt').write_text(str(targets))

# The preceding capture is the full player with a magenta metadata fallback and
# a non-magenta generated cover. Raw screencap avoids adding an image dependency.
assert 'State=palette.' in (base / 'tidal-palette-source.txt').read_text()
raw = adb('exec-out', 'screencap')
width, height, pixel_format = struct.unpack_from('<III', raw)
assert (width, height) == (1080, 2340) and pixel_format in (1, 2), (width, height, pixel_format)
header = len(raw) - width * height * 4
assert header in (12, 16), f'Unexpected raw screenshot layout: {header}'
offset = header + (round(height * 0.15) * width + round(width * 0.05)) * 4
r, g, b = raw[offset:offset + 3]
assert not (r > g * 1.5 and b > g * 1.5), f'Player retained the magenta metadata fallback: {(r,g,b)}'
def luminance(rgb):
    def linear(x):
        x = x / 255
        return x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4
    return sum(linear(c) * w for c, w in zip(rgb, (0.2126, 0.7152, 0.0722)))
background = luminance((r, g, b))
white_contrast = 1.05 / (background + 0.05)
muted_contrast = (luminance(tuple(255 * 0.78 + c * 0.22 for c in (r,g,b))) + 0.05) / (background + 0.05)
assert white_contrast >= 4.5 and muted_contrast >= 4.45, (white_contrast, muted_contrast)
(base / 'tidal-palette-pixel-check.txt').write_text(
    f'Actual full-player background RGB: {(r,g,b)}. Non-magenta cover replaced magenta fallback.\n'
    f'White contrast: {white_contrast:.4f}; muted text contrast: {muted_contrast:.4f}.\n')

adb('shell', 'wm', 'size', '1080x2340')
adb('shell', 'settings', 'put', 'system', 'font_scale', '1.0')
adb('shell', 'am', 'force-stop', package)
adb('shell', 'am', 'start', '-W', '-n', f'{package}/com.yasuda.derbis.ui.PlayerAuditActivity',
    '--ez', 'visualAudit', 'true', '--es', 'skin', 'tidal', '--es', 'fixture', 'portraits')
time.sleep(6)
for index, name in enumerate(('First artist', 'Second artist')):
    adb('shell', 'uiautomator', 'dump', '/sdcard/tidal-portraits.xml')
    raw = adb('exec-out', 'cat', '/sdcard/tidal-portraits.xml')
    root = ET.fromstring(raw)
    target = next(n for n in root.iter('node') if n.get('content-desc', '').endswith(': ' + name))
    x1, y1, x2, y2 = bounds(target)
    assert x2 - x1 >= 126 and y2 - y1 >= 126, 'Artist target is smaller than 48dp'
    adb('shell', 'input', 'tap', (x1+x2)//2, (y1+y2)//2)
    time.sleep(0.7)
    adb('shell', 'uiautomator', 'dump', '/sdcard/tidal-portraits.xml')
    raw = adb('exec-out', 'cat', '/sdcard/tidal-portraits.xml')
    root = ET.fromstring(raw)
    assert any(n.get('text') == f'Selected artist: {index}' for n in root.iter('node')), f'Wrong artist opened: {name}'
    (base / f'tidal-artist-index-{index}-window.txt').write_bytes(raw)
    (base / f'tidal-artist-index-{index}.png').write_bytes(adb('exec-out', 'screencap', '-p'))
(base / 'tidal-player-audit-interactions.txt').write_text(
    'Native full-player cover/fallback mismatch and measured pixel contrast passed.\n'
    'Compact two-line player: Queue, Player, Lyrics, Share and More have reachable non-overlapping action/selected-tab bounds.\n'
    'Production TidalArtistPortraits with missing first URL and failed second image: both 48dp targets retained.\n'
    'First artist callback selected index 0; Second artist callback selected index 1. Local callback fixture, not provider navigation E2E.\n')
print('::notice::TIDAL_PLAYER_AUDIT_PASS compact hit targets and both artist callback indices')
