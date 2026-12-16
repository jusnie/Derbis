"""Actual production YouTube surfaces; generated fixtures, not provider/audio E2E."""
from pathlib import Path
import subprocess
import time
import re
import xml.etree.ElementTree as ET

base = Path('audit-output/player-audit')
base.mkdir(parents=True, exist_ok=True)
package = 'com.derbis.app.debug'

def adb(*args):
    return subprocess.check_output(['adb', *map(str, args)], timeout=45)

def dump():
    for attempt in range(5):
        try:
            adb('shell', 'uiautomator', 'dump', '/sdcard/youtube-whole.xml')
            raw = adb('exec-out', 'cat', '/sdcard/youtube-whole.xml')
            root = ET.fromstring(raw)
            assert any(n.get('package') == package for n in root.iter('node'))
            return raw
        except (AssertionError, ET.ParseError, subprocess.SubprocessError):
            if attempt == 4: raise
            time.sleep(2)

def capture(name):
    raw = dump()
    (base / f'youtube-{name}.txt').write_bytes(raw)
    (base / f'youtube-{name}.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    return ET.fromstring(raw)

def click(label):
    root = ET.fromstring(dump())
    for n in root.iter('node'):
        if label in (n.get('text', ''), n.get('content-desc', '')) and n.get('enabled') == 'true':
            x1,y1,x2,y2 = map(int, re.findall(r'\d+', n.get('bounds', '')))
            if x2 > x1 and y2 > y1:
                adb('shell', 'input', 'tap', (x1+x2)//2, (y1+y2)//2)
                time.sleep(1)
                return
    raise AssertionError('Missing enabled control: ' + label)

def events():
    return adb('logcat', '-d', '-s', 'YouTubeSkinEvent').decode(errors='replace')

def start(scene, large=False, landscape=False):
    adb('shell', 'am', 'force-stop', package)
    adb('shell', 'wm', 'size', '1680x840' if landscape else '840x1680' if large else '1080x2340')
    adb('shell', 'wm', 'density', 420)
    adb('shell', 'settings', 'put', 'system', 'font_scale', '1.8' if large else '1.0')
    adb('logcat', '-c')
    adb('shell', 'am', 'start', '-W', '-n', f'{package}/com.yasuda.derbis.ui.PlayerAuditActivity',
        '--ez', 'visualAudit', 'true', '--ez', 'localFixture', 'true', '--es', 'skin', 'youtube', '--es', 'fixture', 'youtube-' + scene)
    time.sleep(6)
    source = adb('exec-out', 'cat', f'/sdcard/Android/data/{package}/files/player-audit-source.txt')
    assert b'YouTube whole-skin production destinations' in source and f'State=youtube-{scene}.'.encode() in source
    (base / f'youtube-{scene}-source.txt').write_bytes(source)
    return capture(scene + ('-landscape' if landscape else '-large' if large else ''))

failures = []
total = 0
def run(name, action):
    global total
    total += 1
    try:
        action()
        logs = adb('logcat', '-d', '-s', 'AndroidRuntime').decode(errors='replace')
        assert 'FATAL EXCEPTION' not in logs and 'VerifyError' not in logs, logs
        (base / f'youtube-{name}-events.txt').write_text(events())
        print('::notice::YOUTUBE_WHOLE_PASS ' + name, flush=True)
    except Exception as e:
        failures.append(f'{name}: {e}')
        print('::error::YOUTUBE_WHOLE_FAIL ' + failures[-1], flush=True)
        try: capture(name + '-failure')
        except Exception: pass

def marker(root, name):
    assert any(n.get('resource-id', '').endswith('youtube-whole-' + name) for n in root.iter('node')), 'Wrong destination: ' + name

def navigation():
    marker(start('home'), 'home')
    click('Library')
    marker(capture('navigation-library'), 'library')
    click('Home')
    marker(capture('navigation-home'), 'home')
    click('Search')
    marker(capture('navigation-search'), 'search')

def chip():
    start('home')
    click('Workout')
    assert 'Chip:workout' in events()
    capture('home-chip-workout')

def retry():
    start('home-failure')
    click('Try again')
    assert 'Retry' in events()

def queue_radio():
    root = start('queue')
    switches = [n for n in root.iter('node') if n.get('checkable') == 'true']
    assert switches, 'Radio switch missing'
    x1,y1,x2,y2 = map(int, re.findall(r'\d+', switches[0].get('bounds', '')))
    adb('shell', 'input', 'tap', (x1+x2)//2, (y1+y2)//2)
    time.sleep(1)
    assert 'onToggleRadio' in events()
    capture('queue-radio')

def lyric_seek():
    start('lyrics')
    click('We watch the morning find us')
    assert 'LyricSeek' in events()
    capture('lyrics-seek')

for scene in ['home','home-empty','home-failure','home-loading','search','search-results','search-artists','explore',
              'library','library-empty','library-songs','album','playlist','artist','player','queue','lyrics']:
    run(scene, lambda scene=scene: start(scene))
for scene in ['home','search-results','library','album','artist','player','queue','lyrics']:
    run(scene + '-large', lambda scene=scene: start(scene, large=True))
for scene in ['player','lyrics']:
    run(scene + '-landscape', lambda scene=scene: start(scene, landscape=True))
for name, action in [('navigation', navigation), ('home-chip', chip), ('home-retry', retry), ('queue-radio', queue_radio), ('lyric-seek', lyric_seek)]:
    run(name, action)
(base / 'youtube-whole-summary.txt').write_text(f'{total - len(failures)}/{total} native scene and interaction checks passed.\n' + '\n'.join(failures) + '\nProduction fixtures, not live provider/account/persistence/audio E2E.\n')
raise SystemExit(1 if failures else 0)
