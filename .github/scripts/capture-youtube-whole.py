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
    adb('shell', 'wm', 'size', '1024x1943' if scene == 'player-reference' else '1680x840' if landscape else '840x1680' if large else '1080x2340')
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
    switches = [n for n in root.iter('node') if n.get('resource-id', '').endswith('youtube-queue-radio')]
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

def tagged(root, name):
    nodes = [n for n in root.iter('node') if n.get('resource-id', '').endswith(name)]
    assert nodes, 'Missing production geometry marker: ' + name
    return nodes[0]

def bounds(node):
    return list(map(int, re.findall(r'\d+', node.get('bounds', ''))))

def player_geometry():
    root = start('player-reference')
    art = bounds(tagged(root, 'youtube-player-artwork'))
    header = bounds(tagged(root, 'youtube-player-header'))
    pill = bounds(tagged(root, 'youtube-song-pill'))
    density = 420 / 160
    assert abs(art[0] / density - 30) < 1, art
    assert abs((1024 - art[2]) / density - 30) < 1, art
    assert abs((art[3] - art[1]) - 1943 * .41) < 4, art
    assert abs((pill[0] + pill[2]) / 2 - 1024 / 2) < 2, pill
    assert abs((pill[2] - pill[0]) / density - 138) < 1, pill
    assert not any(n.get('text') in ['UP NEXT', 'LYRICS'] for n in root.iter('node')), 'Extra footer still visible'
    assert bounds(tagged(root, 'youtube-seek'))[1] < bounds(tagged(root, 'youtube-player-transport'))[1]
    capture('player-reference-geometry')

def seek_geometry():
    root = start('seek')
    click('Start'); capture('seek-start')
    click('Middle'); root = capture('seek-middle')
    click('End'); capture('seek-end')
    b = bounds(tagged(root, 'youtube-seek'))
    edge = 24 * 420 / 160
    y = (b[1] + b[3]) // 2
    x = b[0] + edge + (b[2] - b[0] - 2 * edge) * .75
    adb('shell', 'input', 'tap', round(x), y)
    time.sleep(1)
    values = re.findall(r'Seek:([0-9.]+)', events())
    assert values and abs(float(values[-1]) - .75) < .005, values
    capture('seek-tap-75')
    x1 = b[0] + edge + (b[2] - b[0] - 2 * edge) * .2
    x2 = b[0] + edge + (b[2] - b[0] - 2 * edge) * .9
    adb('shell', 'input', 'swipe', round(x1), y, round(x2), y, 500)
    time.sleep(1)
    values = re.findall(r'Seek:([0-9.]+)', events())
    assert abs(float(values[-1]) - .9) < .01, values
    capture('seek-drag-90')
    click('Switch track'); capture('seek-switch-reset')
    click('Unknown duration')
    root = capture('seek-disabled')
    assert tagged(root, 'youtube-seek').get('enabled') == 'false', 'Unknown duration remains seekable'

def queue_layout():
    root = start('queue')
    assert bounds(tagged(root, 'youtube-seek'))[1] < bounds(tagged(root, 'youtube-queue-transport'))[1]
    transport = bounds(tagged(root, 'youtube-compact-transport'))
    assert (transport[3] - transport[1]) / (420 / 160) <= 49, transport
    assert not any(n.get('text') == 'Select track' for n in root.iter('node')), 'Unselected rows still show checks'
    click('More')
    root = capture('queue-menu')
    labels = [n.get('text') for n in root.iter('node')]
    assert 'Clear' in labels and 'Listen Together' in labels, labels

def queue_select():
    root = start('queue')
    node = next(n for n in root.iter('node') if n.get('text') == 'Original track 2')
    b = bounds(node); x=(b[0]+b[2])//2; y=(b[1]+b[3])//2
    adb('shell', 'input', 'swipe', x, y, x, y, 1000)
    time.sleep(1)
    root = capture('queue-selection')
    checks = [n for n in root.iter('node') if n.get('checkable') == 'true']
    assert len(checks) >= 5 and any(n.get('checked') == 'true' for n in checks), 'Long press did not expose queue selection controls'

def player_menu():
    start('player')
    click('More')
    root = capture('player-menu')
    labels = [n.get('text') for n in root.iter('node')]
    assert 'Queue' in labels and 'Lyrics' in labels and 'Options' in labels, labels

for scene in ['home','search-results','library','artist','album','playlist','player','queue','lyrics']:
    run(scene, lambda scene=scene: start(scene))
for scene in ['player','queue']:
    run(scene + '-large', lambda scene=scene: start(scene, large=True))
for scene in ['player','queue']:
    run(scene + '-landscape', lambda scene=scene: start(scene, landscape=True))
for name, action in [('player-reference', player_geometry), ('seek-geometry', seek_geometry),
                     ('queue-layout', queue_layout), ('queue-select', queue_select), ('player-menu', player_menu),
                     ('navigation', navigation), ('queue-radio', queue_radio), ('lyric-seek', lyric_seek)]:
    run(name, action)
(base / 'youtube-whole-summary.txt').write_text(f'{total - len(failures)}/{total} native scene and interaction checks passed.\n' + '\n'.join(failures) + '\nProduction fixtures, not live provider/account/persistence/audio E2E.\n')
raise SystemExit(1 if failures else 0)
