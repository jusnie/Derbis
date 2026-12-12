"""Real library/Explore local navigation, deterministic catalog, no audio/network E2E claim."""
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

name, fixture = sys.argv[1:]
base = Path('audit-output/player-audit')

def adb(*args):
    return subprocess.check_output(['adb', *args], timeout=30)

def dump():
    adb('shell', 'uiautomator', 'dump', '/sdcard/tidal-destination-probe.xml')
    data = adb('exec-out', 'cat', '/sdcard/tidal-destination-probe.xml')
    (base / f'{name}-probe-window.txt').write_bytes(data)
    return ET.fromstring(data)

size = adb('shell', 'wm', 'size').decode().splitlines()[-1]
w, h = map(int, re.search(r'(\d+)x(\d+)', size).groups())

def matches(n, label):
    return any(label == line.strip() for f in ('text', 'content-desc') for line in n.get(f, '').splitlines())

def has(root, label):
    return any(matches(n, label) for n in root.iter('node'))

def scroll(down=True):
    adb('shell', 'input', 'swipe', str(w - 10), str(h * (78 if down else 30) // 100),
        str(w - 10), str(h * (30 if down else 78) // 100), '500')

def click(label, bottom=False):
    for attempt in range(10):
        root = dump()
        nodes = [n for n in root.iter('node') if matches(n, label) and n.get('enabled') == 'true']
        points = []
        for n in nodes:
            x1, y1, x2, y2 = map(int, re.findall(r'\d+', n.get('bounds', '')))
            if x2 > x1 and y2 > y1 and 0 < (y1+y2)//2 < h:
                points.append(((x1+x2)//2, (y1+y2)//2))
        if points:
            x,y = sorted(points, key=lambda p:p[1], reverse=bottom)[0]
            adb('shell', 'input', 'tap', str(x), str(y))
            return dump()
        scroll()
    raise AssertionError('Missing real destination control: ' + label)

def back():
    adb('shell', 'input', 'keyevent', '4')
    return dump()

# Return after the capture's reachability scroll.
for _ in range(5):
    scroll(False)
results=[]
if fixture == 'collection':
    root=click('Songs')
    assert has(root, 'Original fixture 1'), 'Songs category did not render fixture catalog'
    (base/f'{name}-songs.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    root=back()
    assert any(n.get('resource-id','').endswith('tidal-collection-overview') for n in root.iter('node')), 'Category back did not restore overview'
    results.append('Actual Library controller: Songs -> original catalog -> Android back -> overview')
    root=click('Favorites')
    assert has(root, 'Original fixture 1'), 'Favorites did not render real collection tracks'
    (base/f'{name}-favorites.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    root=back()
    assert any(n.get('resource-id','').endswith('tidal-collection-overview') for n in root.iter('node')), 'Favorites back did not restore overview'
    results.append('Actual Library controller: Favorites -> original tracks -> Android back -> overview')
    root=click('Explore', bottom=True)
    assert any(n.get('resource-id','').endswith('tidal-explore') for n in root.iter('node')), 'Dock did not route to actual Explore controller'
    results.append('Production dock Library -> actual Explore controller')
else:
    root=click('Show all')
    assert has(root, 'Back'), 'New releases did not open real destination overlay'
    (base/f'{name}-releases.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    root=back()
    assert any(n.get('resource-id','').endswith('tidal-explore') for n in root.iter('node')), 'Releases back lost Explore'
    results.append('Actual Explore controller: Show all -> new releases overlay -> Android back')
    root=click('Library', bottom=True)
    assert any(n.get('resource-id','').endswith('tidal-collection-overview') for n in root.iter('node')), 'Dock did not route to actual Library controller'
    results.append('Production dock Explore -> actual Library controller')
(base/f'{name}-interactions.txt').write_text('\n'.join(results)+'\n')
print('Tidal real destination controller checks:', name, results)
