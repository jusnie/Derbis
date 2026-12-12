"""Capture production Settings components and exercise compact controls on Android."""
import json
from PIL import Image, ImageChops
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

base = Path('audit-output/player-audit')
base.mkdir(parents=True, exist_ok=True)
package = 'com.derbis.app.debug'


def adb(*args):
    return subprocess.check_output(['adb', *map(str, args)], timeout=35)


def dump():
    # The accessibility bridge may return a null root just after the first launch.
    # Retry only hierarchy acquisition, never a failed control assertion, and never
    # reuse an earlier scene's XML when uiautomator fails to write a fresh dump.
    last_error = None
    for attempt in range(4):
        try:
            adb('shell', 'rm', '-f', '/sdcard/settings-cleanup.xml')
            adb('shell', 'uiautomator', 'dump', '/sdcard/settings-cleanup.xml')
            data = adb('exec-out', 'cat', '/sdcard/settings-cleanup.xml')
            hierarchy = ET.fromstring(data)
            if hierarchy.tag != 'hierarchy' or not hierarchy.findall('node'):
                raise ValueError('Accessibility hierarchy has no root node')
            return data
        except (ET.ParseError, ValueError, subprocess.SubprocessError) as error:
            last_error = error
            if attempt < 3:
                time.sleep(1)
    raise RuntimeError(f'Fresh accessibility hierarchy unavailable after four attempts: {last_error}')


def matches(n, label):
    return any(label == line.strip() for f in ('text', 'content-desc') for line in n.get(f, '').splitlines())


def visible(root, label):
    return any(matches(n, label) for n in root.iter('node'))


def click(label):
    for attempt in range(5):
        root = ET.fromstring(dump())
        nodes = [n for n in root.iter('node') if matches(n, label) and n.get('enabled') == 'true']
        if nodes:
            n = nodes[-1]
            x1, y1, x2, y2 = map(int, re.findall(r'\d+', n.get('bounds')))
            adb('shell', 'input', 'tap', (x1+x2)//2, (y1+y2)//2)
            return ET.fromstring(dump())
        # Only bounded navigation to an off-screen setting, never ignored click errors.
        adb('shell', 'input', 'swipe', 820 if large else 1060, 1300 if large else 1900,
            820 if large else 1060, 450, 500)
    raise AssertionError(f'Missing enabled setting: {label}')


def capture(route, large):
    name = 'settings-' + (route or 'overview') + ('-large' if large else '')
    adb('shell', 'wm', 'size', '840x1680' if large else '1080x2340')
    adb('shell', 'wm', 'density', 420)
    adb('shell', 'settings', 'put', 'system', 'font_scale', '1.8' if large else '1.0')
    adb('shell', 'am', 'force-stop', package)
    adb('logcat', '-c')
    mode = 'settings' + ('-' + route if route else '')
    adb('shell', 'am', 'start', '-W', '-n', f'{package}/com.yasuda.derbis.ui.PlayerAuditActivity',
        '--ez', 'visualAudit', 'true', '--es', 'skin', 'tidal', '--es', 'fixture', mode)
    time.sleep(6)
    raw = dump()
    root = ET.fromstring(raw)
    assert any(n.get('text') or n.get('content-desc') for n in root.iter('node')), 'Empty native page'
    source = adb('exec-out', 'cat', f'/sdcard/Android/data/{package}/files/player-audit-source.txt')
    assert b'SettingsOverlay production settings and AudioSettingsPanel' in source
    assert f'State={mode}.'.encode() in source, 'Wrong fixture source'
    (base / f'{name}-source.txt').write_bytes(source)
    (base / f'{name}-identity.txt').write_bytes(raw)
    (base / f'{name}-top.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    labels = json.loads(adb('exec-out', 'cat', f'/sdcard/Android/data/{package}/files/settings-audit-labels.txt'))
    results = []
    if route == 'player' and not large:
        assert not visible(root, labels['clock']), 'Ambient section should start collapsed'
        root = click(labels['ambient'])
        assert visible(root, labels['clock']), 'Ambient section did not reveal its original controls'
        (base / f'{name}-expanded.png').write_bytes(adb('exec-out', 'screencap', '-p'))
        root = click(labels['ambient'])
        assert not visible(root, labels['clock']), 'Ambient did not collapse'
        root = click(f"{labels['more']}: {labels['haptic']}")
        assert visible(root, labels['close']), 'Help dialog did not open'
        (base / f'{name}-help.png').write_bytes(adb('exec-out', 'screencap', '-p'))
        click(labels['close'])
        results.append('Ambient expand/collapse; full Haptic help dialog open/close')
    if route == 'design' and not large:
        root = click(labels['more'])
        (base / f'{name}-expanded.png').write_bytes(adb('exec-out', 'screencap', '-p'))
        results.append('Appearance More expanded to review new preference icons')
    if route == 'downloads' and not large:
        root = click(labels['quality'])
        assert any(n.get('checkable') == 'true' for n in root.iter('node')), 'Missing single-choice semantics'
        (base / f'{name}-choices.png').write_bytes(adb('exec-out', 'screencap', '-p'))
        root = click(labels['dataSaver'])
        assert visible(root, labels['dataSaver']), 'Selected value was not updated'
        (base / f'{name}-selected.png').write_bytes(adb('exec-out', 'screencap', '-p'))
        results.append('Quality picker retains options, selects Data saver and updates compact row')
    if route == 'network' and not large:
        root = click(labels['dns'])
        assert visible(root, 'Cloudflare'), 'DNS form did not expand'
        root = click('Custom')
        assert visible(root, labels['doh']), 'Custom DNS field was lost'
        (base / f'{name}-expanded.png').write_bytes(adb('exec-out', 'screencap', '-p'))
        results.append('DNS expansion -> Custom -> original DoH field')
    if route == 'audio' and not large:
        root = click(labels['equalizer'])
        assert visible(root, labels['preset']), 'Equalizer preset controls not reachable after expansion'
        (base / f'{name}-expanded.png').write_bytes(adb('exec-out', 'screencap', '-p'))
        results.append('Equalizer section opens original editor')
    runtime = adb('logcat', '-d', '-s', 'AndroidRuntime')
    (base / f'{name}-runtime.txt').write_bytes(runtime)
    assert b'FATAL EXCEPTION' not in runtime and b'VerifyError' not in runtime
    (base / f'{name}-interactions.txt').write_text('\n'.join(results or ['Native production scene rendered; full content review still required.'])+'\n')
    # Separate dialog windows must be neutral too, not only the underlying page.
    for screenshot in base.glob(f'{name}-*.png'):
        image = Image.open(screenshot).convert('RGB')
        image = image.crop((0, 80, image.width, image.height - 80))
        red, green, blue = image.split()
        chroma = max(ImageChops.difference(red, green).getextrema()[1],
                     ImageChops.difference(green, blue).getextrema()[1],
                     ImageChops.difference(red, blue).getextrema()[1])
        assert chroma <= 2, f'{screenshot.name}: colored Settings pixels remain (chroma={chroma})'
    results.append('Native screenshots verified monochrome, including any captured dialogs')
    (base / f'{name}-interactions.txt').write_text('\n'.join(results) + '\n')
    print(f'::notice::SETTINGS_SCENE_PASS {name}', flush=True)


adb('install', '-r', 'app/build/outputs/apk/debug/app-debug.apk')
failures = []
scenes = [(r, False) for r in ('', 'player', 'design', 'home', 'downloads', 'lyrics', 'backup', 'system', 'network', 'integrations', 'audio', 'skins', 'jam', 'app',
    'overview_playback', 'overview_appearance', 'overview_connections', 'overview_app')]
scenes += [(r, True) for r in ('player', 'design', 'downloads', 'network', 'audio')]
for route, large in scenes:
    try:
        capture(route, large)
    except Exception as error:
        failures.append(f'{route or "overview"} large={large}: {error}')
        print('::error::SETTINGS_SCENE_FAIL '+failures[-1], flush=True)
        (base / f'settings-{route or "overview"}-failure.txt').write_text(str(error))
        try:
            (base / f'settings-{route or "overview"}-failure.png').write_bytes(adb('exec-out', 'screencap', '-p'))
            (base / f'settings-{route or "overview"}-failure-window.txt').write_bytes(dump())
        except Exception:
            pass  # The original scene failure is retained and makes the script fail.
if failures:
    raise SystemExit('\n'.join(failures))
