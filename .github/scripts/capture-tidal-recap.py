"""Real native interaction on production recap with local fixtures; not provider/history E2E."""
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
    (base / f'tidal-recap-{name}.txt').write_bytes(raw)
    (base / f'tidal-recap-{name}.png').write_bytes(adb('exec-out', 'screencap', '-p'))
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

def start(mode, large=False):
    adb('shell', 'wm', 'size', '840x1680' if large else '1080x2340')
    adb('shell', 'wm', 'density', 420)
    adb('shell', 'settings', 'put', 'system', 'font_scale', '1.8' if large else '1.0')
    adb('shell', 'am', 'force-stop', package)
    adb('shell', 'am', 'start', '-W', '-n', f'{package}/com.yasuda.derbis.ui.PlayerAuditActivity',
        '--ez', 'visualAudit', 'true', '--es', 'skin', 'tidal', '--es', 'fixture', mode)
    time.sleep(5)
    source = adb('exec-out', 'cat', f'/sdcard/Android/data/{package}/files/player-audit-source.txt')
    assert b'TidalListeningRecap production' in source and f'State={mode}.'.encode() in source
    (base / f'tidal-{mode}-source.txt').write_bytes(source)

failures = []
def run(name, action):
    try:
        action()
        print('::notice::RECAP_SCENE_PASS ' + name, flush=True)
    except Exception as error:
        failures.append(f'{name}: {error}')
        print('::error::RECAP_SCENE_FAIL ' + failures[-1], flush=True)
        try:
            capture(name + '-failure')
        except Exception:
            pass

def main_flow():
    start('recap-entry')
    root = capture('entry')
    year = next(n.get('text').split()[-1] for n in root.iter('node') if n.get('text', '').startswith('Recap '))
    assert has(root, 'Receipt')
    click('Recap ' + year)
    root = capture('top')
    assert has(root, 'SO FAR') and has(root, year)
    click(str(int(year)-1))
    root = capture('past-year')
    assert not has(root, 'SO FAR'), 'Past year mislabeled YTD'
    click(year)
    for section in ('Top Artists', 'Top Tracks', 'Month by month'):
        for attempt in range(20):
            if has(ET.fromstring(dump()), section):
                capture(section.lower().replace(' ', '-'))
                break
            swipe()
        else:
            raise AssertionError('Missing scrolling section: ' + section)
    click('Share summary', scroll=True)
    time.sleep(4)
    root = capture('share-summary')
    # Receipt composer belongs to selected year; the year is rendered in the actual card bitmap.
    assert has(root, 'Share') or has(root, 'Save'), 'Year-summary composer not opened'
    adb('shell', 'input', 'keyevent', '4')
    click('Watch your year', scroll=True)
    capture('watch-story')
    adb('shell', 'input', 'keyevent', '4')
    capture('back-from-story')

def receipt_flow():
    start('recap-entry')
    click('Receipt')
    time.sleep(3)
    capture('receipt-original')

def states(mode):
    start(mode)
    root = capture(mode)
    if mode == 'recap-empty':
        assert has(root, 'No listening recorded for this year yet.')
    if mode == 'recap-error':
        click('Try again')
        root = capture('retry-success')
        assert not has(root, 'Try again')

def large_flow():
    start('recap', True)
    capture('large-top')
    for i in range(3):
        swipe()
    capture('large-rankings')
    click('Share summary', scroll=True)
    time.sleep(4)
    capture('large-share')

adb('install', '-r', 'app/build/outputs/apk/debug/app-debug.apk')
run('entry-years-scroll-share-story', main_flow)
run('existing-receipt', receipt_flow)
for mode in ('recap-empty', 'recap-loading', 'recap-error'):
    run(mode, lambda mode=mode: states(mode))
run('large-font', large_flow)
(base / 'tidal-recap-results.txt').write_text(f'6 native fixture scenarios; failures={len(failures)}\n' + '\n'.join(failures) + '\nNot provider/account/persistence/playback E2E.')
if failures:
    raise SystemExit('\n'.join(failures))
