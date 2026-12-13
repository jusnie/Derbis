"""Native production skin coverage and live theme switching; not provider/history E2E."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

base = Path('audit-output/player-audit')
base.mkdir(parents=True, exist_ok=True)
package = 'com.derbis.app.debug'

def adb(*args):
    return subprocess.check_output(['adb', *map(str, args)], timeout=35)

def dump():
    for attempt in range(4):
        try:
            adb('shell', 'rm', '-f', '/sdcard/recap-audit.xml')
            adb('shell', 'uiautomator', 'dump', '/sdcard/recap-audit.xml')
            data = adb('exec-out', 'cat', '/sdcard/recap-audit.xml')
            root = ET.fromstring(data)
            assert root.findall('node'), 'Empty accessibility root'
            return data
        except (ET.ParseError, AssertionError, subprocess.SubprocessError):
            if attempt == 3:
                raise
            time.sleep(1)

def has(root, label):
    return any(label in (n.get('text', ''), n.get('content-desc', '')) for n in root.iter('node'))

def capture(name):
    raw = dump()
    (base / f'tidal-coverage-{name}.txt').write_bytes(raw)
    (base / f'tidal-coverage-{name}.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    return ET.fromstring(raw)

def swipe():
    adb('shell', 'input', 'swipe', 700, 1300, 700, 450, 450)

def click(label, scroll=False):
    for attempt in range(22 if scroll else 1):
        root = ET.fromstring(dump())
        nodes = [n for n in root.iter('node') if label in (n.get('text', ''), n.get('content-desc', '')) and n.get('enabled') == 'true']
        if nodes:
            x1, y1, x2, y2 = map(int, re.findall(r'\d+', nodes[-1].get('bounds')))
            adb('shell', 'input', 'tap', (x1+x2)//2, (y1+y2)//2)
            time.sleep(1)
            return
        if scroll:
            swipe()
    raise AssertionError(f'Missing enabled control: {label}')

def select_skin(label):
    # Use the real debug palette buttons, including horizontal navigation. Pixel intentionally
    # replaces the root typography provider, so ephemeral fixture counters are not a skin oracle.
    for attempt in range(8):
        root = ET.fromstring(dump())
        nodes = [n for n in root.iter('node') if n.get('text') == label]
        if nodes:
            x1, y1, x2, y2 = map(int, re.findall(r'\d+', nodes[-1].get('bounds')))
            adb('shell', 'input', 'tap', (x1+x2)//2, (y1+y2)//2)
            time.sleep(1)
            return
        anchors = [n for n in root.iter('node') if n.get('text') in ('TIDAL','Spotify','Apple','YouTube','Glass','Pixel','Default') ]
        assert anchors, 'Skin selector row not accessible'
        _, y1, _, y2 = map(int, re.findall(r'\d+', anchors[-1].get('bounds')))
        y = (y1+y2)//2
        adb('shell', 'input', 'swipe', 100 if label == 'TIDAL' else 950, y, 950 if label == 'TIDAL' else 100, y, 450)
    raise AssertionError('Missing skin selector: ' + label)

def start(mode, large=False):
    adb('shell', 'wm', 'size', '840x1680' if large else '1080x2340')
    adb('shell', 'wm', 'density', 420)
    adb('shell', 'settings', 'put', 'system', 'font_scale', '1.8' if large else '1.0')
    adb('shell', 'am', 'force-stop', package)
    adb('logcat', '-c')
    adb('shell', 'am', 'start', '-W', '-n', f'{package}/com.yasuda.derbis.ui.PlayerAuditActivity',
        '--ez', 'visualAudit', 'true', '--es', 'skin', 'tidal', '--es', 'fixture', mode)
    time.sleep(5)
    source = adb('exec-out', 'cat', f'/sdcard/Android/data/{package}/files/player-audit-source.txt')
    assert f'State={mode}.'.encode() in source, 'Wrong production fixture'
    (base / f'tidal-{mode}-source.txt').write_bytes(source)

failures = []
def run(name, action):
    try:
        action()
        print('::notice::COVERAGE_SCENE_PASS ' + name, flush=True)
    except Exception as error:
        failures.append(f'{name}: {error}')
        print('::error::COVERAGE_SCENE_FAIL ' + failures[-1], flush=True)
        try:
            capture(name + '-failure')
        except Exception:
            pass

def scene(mode, large=False):
    start(mode, large)
    root = capture(mode + ('-large' if large else ''))
    assert any(n.get('text') or n.get('content-desc') for n in root.iter('node')), 'Empty page'
    if mode.startswith('coverage-'):
        marker = 'skin-' + mode
        assert any(n.get('resource-id', '').endswith(marker) for n in root.iter('node')), 'Wrong actual production host: ' + marker
    if mode == 'coverage-queue' and large:
        assert all(has(root, label) for label in ('Previous', 'Play', 'Next')), 'Large-text queue transport inaccessible'
    if mode == 'coverage-queue' and not large:
        assert has(root, 'Next Up'), 'Missing TIDAL next-up list'
        assert has(root, 'Derbis Jam'), 'Jam button missing beside Next Up'
        assert has(root, 'Endless listening'), 'Endless switch missing beside Next Up'
        click('Derbis Jam')
        assert 'onOpenJam' in adb('logcat', '-d', '-s', 'TidalCoverageEvent').decode(), 'Jam callback did not run'
        def endless_checked():
            root = ET.fromstring(dump())
            parents = {child: parent for parent in root.iter('node') for child in parent}
            controls = [n for n in root.iter('node') if n.get('content-desc') == 'Endless listening']
            assert len(controls) == 1, 'Missing or duplicate Endless switch'
            control = controls[0]
            # Compose exports the label as a child of the checkable/clickable switch row.
            while control.get('checkable') != 'true' and control in parents:
                control = parents[control]
            assert control.get('checkable') == 'true', 'Endless control is not checkable'
            return control.get('checked')
        before = endless_checked()
        click('Endless listening')
        assert endless_checked() != before, 'Endless switch did not reflect controller state'
        assert 'onToggleRadio=' in adb('logcat', '-d', '-s', 'TidalCoverageEvent').decode(), 'Endless callback did not run'
        capture('queue-endless-toggled')
        click('Endless listening')
        assert endless_checked() == before, 'Endless switch did not toggle back'
        click('Remove')
        assert 'onRemove' in adb('logcat', '-d', '-s', 'TidalCoverageEvent').decode(), 'Remove callback did not run'
        click('More')
        capture('queue-menu')
        click('Save')
        assert 'onPrepareQueuePlaylist' in adb('logcat', '-d', '-s', 'TidalCoverageEvent').decode(), 'Save queue callback did not run'
        click('More')
        click('Clear')
        assert 'onRemoveSelected' in adb('logcat', '-d', '-s', 'TidalCoverageEvent').decode(), 'Clear callback did not run'
        capture('queue-actions')
    if mode in ('coverage-search-results', 'coverage-search-artists'):
        assert has(root, 'Derbis'), 'Missing live search field state'
        assert has(root, 'Derbis Studio'), 'Search fixture results not rendered'
        click('More')
        capture(mode + '-utilities')
        assert has(ET.fromstring(dump()), 'Voice'), 'Voice search removed rather than moved to menu'
    if mode == 'fullscreen-synced' and not large:
        assert not has(root, 'Volume'), 'Generic lyric volume panel still visible'
        click('Options')
        capture('lyrics-menu')
        assert has(ET.fromstring(dump()), 'Share lyrics'), 'Verse sharing no longer accessible'
        adb('shell', 'input', 'keyevent', '4')
    if mode == 'coverage-chrome' and not large:
        click('Artists')
        assert has(ET.fromstring(dump()), 'Event: Filter Artists'), 'Real shared filter callback did not run'
        capture('filter-selected')
        for label in ('Spotify', 'Apple', 'YouTube', 'Glass'):
            click('Next skin')
            root = capture('switch-' + label.lower())
            assert has(root, 'Event: Selected ' + label), 'Theme switch callback did not run'
            assert has(root, 'TIDAL shapes: ' + ('true' if label == 'TIDAL' else 'false')), 'Cached shapes leaked across skin switch: ' + label
        # Pixel's font provider deliberately recreates its content subtree. Validate the actual
        # palette and applied Material shapes, not resettable fixture-local event/index state.
        click('Next skin')
        root = capture('switch-pixel')
        assert has(root, 'Pixel') and has(root, 'TIDAL shapes: false')
        for label, caption, tidal in [('TIDAL', 'TIDAL Style', True), ('Default', 'Linear Glass', False), ('TIDAL', 'TIDAL Style', True)]:
            select_skin(label)
            root = capture('switch-' + label.lower())
            assert has(root, caption), 'Wrong active palette after ' + label
            assert has(root, 'TIDAL shapes: ' + str(tidal).lower()), 'Cached shapes after ' + label
    # Each independent scene is checked for native fatal errors.
    logs = adb('logcat', '-d', '-s', 'AndroidRuntime').decode(errors='replace')
    assert 'FATAL EXCEPTION' not in logs and 'VerifyError' not in logs, logs
    (base / ('tidal-coverage-' + mode + ('-large' if large else '') + '-runtime.txt')).write_text(logs)

adb('install', '-r', 'app/build/outputs/apk/debug/app-debug.apk')
scenes = [(mode, False) for mode in ('coverage-chrome', 'coverage-artist', 'coverage-album', 'coverage-search', 'coverage-search-results', 'coverage-search-artists', 'coverage-queue',
    'fullscreen-synced', 'home', 'collection', 'explore', 'playlist', 'synced', 'settings', 'settings-audio', 'recap', 'recap-empty')]
scenes += [(mode, True) for mode in ('coverage-chrome', 'coverage-artist', 'coverage-search', 'coverage-search-results', 'coverage-queue', 'fullscreen-synced')]
for mode, large in scenes:
    run(mode + ('-large' if large else ''), lambda mode=mode, large=large: scene(mode, large))
(base / 'tidal-coverage-results.txt').write_text(f'{len(scenes)} native fixture scenarios; failures={len(failures)}\n' + '\n'.join(failures) + '\nNot provider/account/persistence/playback E2E.')
if failures:
    raise SystemExit('\n'.join(failures))
