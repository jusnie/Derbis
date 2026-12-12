"""Exercise production dock callbacks in the original Home fixture, at both font scales."""
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

name = sys.argv[1]
base = Path('audit-output/player-audit')

def adb(*args):
    return subprocess.check_output(['adb', *args], timeout=25)

def dump():
    # No dismissals, retrying launches, or ignored runtime failures.
    adb('shell', 'uiautomator', 'dump', '/sdcard/tidal-probe.xml')
    data = adb('exec-out', 'cat', '/sdcard/tidal-probe.xml')
    (base / f'{name}-probe-window.txt').write_bytes(data)
    return ET.fromstring(data)

def center(node):
    x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds', '')))
    return (x1 + x2) // 2, (y1 + y2) // 2

def click(label, bottom=True):
    root = dump()
    nodes = [n for n in root.iter('node') if node_has_label(n, label) and n.get('enabled') == 'true']
    assert nodes, f'Missing accessible control: {label}'
    node = (max if bottom else min)(nodes, key=lambda n: center(n)[1])  # bottom tab rather than header Search
    x, y = center(node)
    adb('shell', 'input', 'tap', str(x), str(y))
    return dump()

def node_has_label(node, label):
    # Compose merges metadata title/artist into separate lines of one accessible node.
    return any(label == line.strip() for field in ('text', 'content-desc')
               for line in node.get(field, '').splitlines())

def has_text(root, text):
    return any(node_has_label(n, text) for n in root.iter('node'))

def mini_has_text(root, text):
    mini = next(n for n in root.iter('node') if n.get('resource-id', '').endswith('tidal-mini-player'))
    return has_text(mini, text)

results = []
root = click('Play')
assert has_text(root, 'Pause') and has_text(root, 'Playing'), 'Play callback did not change state'
results.append('Play -> Pause and Playing state')
root = click('Pause')
assert has_text(root, 'Play') and has_text(root, 'Paused'), 'Pause callback did not change state'
results.append('Pause -> Play and Paused state')
root = click('Next')
assert has_text(root, 'Next') and mini_has_text(root, 'Original fixture 2'), 'Next callback did not change metadata'
results.append('Next -> second fixture metadata')
for label in ('Search', 'Library', 'Explore', 'Home'):
    root = click(label)
    assert any(n.get('content-desc') == label and n.get('selected') == 'true' for n in root.iter('node')), f'{label} tab not selected'
    assert has_text(root, f'Tab: {label}'), f'{label} dispatch did not reach callback'
    results.append(f'{label} -> selected + dispatched')
# Return the feed to its top before exercising the collection browser.
size = adb('shell', 'wm', 'size').decode().strip().splitlines()[-1]
width, height = map(int, re.search(r'(\d+)x(\d+)', size).groups())
for _ in range(2):
    adb('shell', 'input', 'swipe', str(width - 8), str(height // 3), str(width - 8), str(height * 85 // 100), '500')
root = click('More', bottom=False)
assert has_text(root, 'Settings') and has_text(root, 'Search'), 'Home menu lost real actions'
(base / f'{name}-menu.png').write_bytes(adb('exec-out', 'screencap', '-p'))
root = click('Settings', bottom=False)
assert has_text(root, 'Settings'), 'Settings callback was not dispatched'
results.append('Circular Home menu -> retained Search/Settings -> settings callback')
root = click('Derbis Collections', bottom=False)
assert any(n.get('selected') == 'true' and node_has_label(n, 'Derbis Collections') for n in root.iter('node')), 'Collections pill not selected'
root = click('For you', bottom=False)
assert any(n.get('selected') == 'true' and node_has_label(n, 'For you') for n in root.iter('node')), 'For you pill not selected'
results.append('Home Collections / For you selected-state callbacks')
root = click('Show all', bottom=False)
assert has_text(root, 'Close') and has_text(root, 'Original collection 1'), 'Show all did not open the collection browser'
root = click('Original collection 1')
assert has_text(root, 'Collection: fixture-1'), 'Collection browser did not dispatch its real ID'
assert not has_text(root, 'Close'), 'Collection browser did not dismiss'
results.append('Show all -> real collection browser -> collection ID -> dismiss')
(base / f'{name}-interactions.txt').write_text('\n'.join(results) + '\n')
print('Tidal home native controls passed:', name, ', '.join(results))
