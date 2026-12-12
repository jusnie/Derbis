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
    return ET.fromstring(adb('exec-out', 'cat', '/sdcard/tidal-probe.xml'))

def center(node):
    x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds', '')))
    return (x1 + x2) // 2, (y1 + y2) // 2

def click(label):
    root = dump()
    nodes = [n for n in root.iter('node') if n.get('content-desc') == label and n.get('enabled') == 'true']
    assert nodes, f'Missing accessible control: {label}'
    node = max(nodes, key=lambda n: center(n)[1])  # bottom tab rather than header Search
    x, y = center(node)
    adb('shell', 'input', 'tap', str(x), str(y))
    return dump()

def has_text(root, text):
    return any(n.get('text') == text or n.get('content-desc') == text for n in root.iter('node'))

results = []
root = click('Play')
assert has_text(root, 'Pause') and has_text(root, 'Playing'), 'Play callback did not change state'
results.append('Play -> Pause and Playing state')
root = click('Pause')
assert has_text(root, 'Play') and has_text(root, 'Paused'), 'Pause callback did not change state'
results.append('Pause -> Play and Paused state')
root = click('Next')
assert has_text(root, 'Next') and has_text(root, 'Original fixture 2'), 'Next callback did not change metadata'
results.append('Next -> second fixture metadata')
for label in ('Search', 'Library', 'Explore', 'Home'):
    root = click(label)
    assert any(n.get('content-desc') == label and n.get('selected') == 'true' for n in root.iter('node')), f'{label} tab not selected'
    assert has_text(root, f'Tab: {label}'), f'{label} dispatch did not reach callback'
    results.append(f'{label} -> selected + dispatched')
(base / f'{name}-interactions.txt').write_text('\n'.join(results) + '\n')
print('Tidal home native controls passed:', name, ', '.join(results))
