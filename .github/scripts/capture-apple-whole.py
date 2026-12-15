"""Whole Apple skin: actual production destinations with original local state, not audio/provider E2E."""
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

base = Path('audit-output/player-audit')
base.mkdir(parents=True, exist_ok=True)
package = 'com.derbis.app.debug'

def adb(*args):
    return subprocess.check_output(['adb', *map(str, args)], timeout=40)

def dump():
    for attempt in range(5):
        try:
            adb('shell', 'rm', '-f', '/sdcard/apple-whole.xml')
            adb('shell', 'uiautomator', 'dump', '/sdcard/apple-whole.xml')
            raw = adb('exec-out', 'cat', '/sdcard/apple-whole.xml')
            root = ET.fromstring(raw)
            assert any(n.get('package') == package for n in root.iter('node')), 'Production app is covered or absent'
            return raw
        except (AssertionError, ET.ParseError, subprocess.SubprocessError):
            if attempt == 4:
                raise
            time.sleep(2)

def capture(name):
    raw = dump()
    (base / f'apple-whole-{name}.txt').write_bytes(raw)
    (base / f'apple-whole-{name}.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    return ET.fromstring(raw)

def marker(root, scene):
    assert any(n.get('resource-id', '').endswith('apple-whole-' + scene) for n in root.iter('node')), f'Wrong production destination: {scene}'

def click(label, scroll=False):
    for attempt in range(14 if scroll else 1):
        root = ET.fromstring(dump())
        nodes = [n for n in root.iter('node') if label in (n.get('text', ''), n.get('content-desc', '')) and n.get('enabled') == 'true']
        for n in nodes:
            x1,y1,x2,y2 = map(int, re.findall(r'\d+', n.get('bounds', '')))
            if x2 > x1 and y2 > y1:
                adb('shell', 'input', 'tap', (x1+x2)//2, (y1+y2)//2)
                time.sleep(1.5)
                return
        if scroll:
            adb('shell', 'input', 'swipe', 980, 1740, 980, 620, 500)
    raise AssertionError('Missing enabled control: ' + label)

def events():
    return adb('logcat', '-d', '-s', 'AppleSkinEvent').decode(errors='replace')

configuration = None
def start(scene, large=False, light=False):
    global configuration
    requested = (large, light)
    if configuration != requested:
        adb('shell', 'wm', 'size', '840x1680' if large else '1080x2340')
        adb('shell', 'wm', 'density', 420)
        adb('shell', 'settings', 'put', 'system', 'font_scale', '1.8' if large else '1.0')
        adb('shell', 'cmd', 'uimode', 'night', 'no' if light else 'yes')
        configuration = requested
    adb('shell', 'am', 'force-stop', package)
    adb('logcat', '-c')
    adb('shell', 'am', 'start', '-W', '-n', f'{package}/com.yasuda.derbis.ui.PlayerAuditActivity',
        '--ez', 'visualAudit', 'true', '--ez', 'localFixture', 'true', '--ez', 'lightTheme', str(light).lower(),
        '--es', 'skin', 'apple', '--es', 'fixture', 'apple-' + scene)
    time.sleep(6)
    source = adb('exec-out', 'cat', f'/sdcard/Android/data/{package}/files/player-audit-source.txt')
    assert b'Apple whole-skin production destinations' in source and f'State=apple-{scene}.'.encode() in source
    suffix = '-large' if large else '-light' if light else ''
    (base / f'apple-whole-{scene}{suffix}-source.txt').write_bytes(source)
    root = capture(scene + suffix)
    marker(root, scene)
    if scene in ('home', 'library', 'search', 'explore') and not large:
        texts = [n.get('text', '') for n in root.iter('node')]
        assert all(label in texts for label in ('Home', 'Browse', 'Radio', 'Library', 'Search')), 'Reference five-tab navigation absent'
        if scene == 'search':
            assert 'Browse Categories' in texts and 'Pop' in texts and 'Rock' in texts, 'Search is not the reference category landing page'
        if scene == 'library':
            assert all(label in texts for label in ('Playlist', 'Artist', 'Album', 'Songs', 'Recently Added')), 'Library reference rows/shelf absent'
            assert 'Quick Picks' not in texts and 'Offline' not in texts, 'Old generic Library overview still visible'
        if scene == 'explore':
            assert 'Fresh currents' not in texts, 'Browse still uses the generic Explore feed'
        if scene == 'home':
            assert 'Top Picks For You' in texts and 'United States' not in texts, 'Home reference title/cards not applied'
    if scene == 'home-empty':
        assert any(n.get('text') == 'Try again' for n in root.iter('node')), 'Empty Home has no reload affordance'
    if scene == 'home-loading':
        assert any(n.get('resource-id', '').endswith('apple-home-loading') for n in root.iter('node')), 'Home editorial loading is invisible'
    if scene == 'queue' and large:
        texts = [n.get('text', '') for n in root.iter('node')]
        assert any('Derbis Studio · 3:30' == text for text in texts), 'Large Queue lost its combined artist/duration subtitle'
        assert '3:30' not in texts, 'Large Queue still renders the narrow standalone duration column'
    return root

failures = []
def run(name, action):
    try:
        action()
        (base / f'apple-whole-{name}-events.txt').write_text(events())
        logs = adb('logcat', '-d', '-s', 'AndroidRuntime').decode(errors='replace')
        (base / f'apple-whole-{name}-runtime.txt').write_text(logs)
        assert 'FATAL EXCEPTION' not in logs and 'VerifyError' not in logs, logs
        print('::notice::APPLE_WHOLE_PASS ' + name, flush=True)
    except Exception as e:
        failures.append(f'{name}: {e}')
        print('::error::APPLE_WHOLE_FAIL ' + failures[-1], flush=True)
        try:
            capture(name + '-failure')
        except Exception:
            pass

def navigation():
    start('home')
    for label, scene in [('Search','search'), ('Browse','explore'), ('Library','library'), ('Home','home')]:
        click(label)
        marker(capture('navigation-' + scene), scene)
    click('Radio')
    assert 'Radio:true' in events(), 'Apple Radio tab did not dispatch existing radio route'
    root = capture('navigation-radio')
    marker(root, 'explore')
    assert any(n.get('text') == 'Derbis Radio 1' for n in root.iter('node')), 'Radio page reference station card absent'
    click('Play')
    assert 'RadioPlay:original-radio-0' in events(), 'Radio card did not dispatch playback'
    capture('radio-play-callback')
    click('Browse')
    assert 'Radio:false' in events(), 'Browse did not leave the Radio subroute'
    click('Home')
    click('Next')
    assert 'MiniNext' in events(), 'Mini next callback absent'
    click('Play')
    assert 'MiniToggle:true' in events(), 'Mini playback callback absent'
    capture('mini-playing')
    click('More')
    marker(capture('home-to-settings'), 'settings')

def collection():
    start('collection')
    click('More', scroll=True)
    assert 'TrackActions:' in events(), 'Overflow routed to play rather than independent menu callback'
    capture('collection-menu-callback')

def search():
    start('search-results')
    click('Artists')
    assert 'Filter:Artists' in events(), 'Search artist filter not dispatched'
    capture('search-filter-artists')
    click('Songs')
    assert 'Filter:Songs' in events(), 'Search songs filter not dispatched'
    capture('search-filter-songs')

def queue():
    start('queue')
    root = ET.fromstring(dump())
    switches = [n for n in root.iter('node') if n.get('checkable') == 'true' and n.get('enabled') == 'true']
    assert switches, 'No accessible queue radio toggle'
    n = switches[0]
    x1,y1,x2,y2=map(int,re.findall(r'\d+',n.get('bounds','')))
    assert y2-y1 >= 125, 'Queue radio target is shorter than 48dp (1px rounding tolerance)'
    adb('shell','input','tap',(x1+x2)//2,(y1+y2)//2)
    time.sleep(1.5)
    assert 'onToggleRadio=' in events(), 'Queue radio callback absent'
    capture('queue-radio-changed')

def scrolling():
    start('home', large=True)
    before = dump()
    for _ in range(6):
        adb('shell', 'input', 'swipe', 750, 1100, 750, 360, 500)
    time.sleep(1)
    root = capture('home-large-bottom')
    marker(root, 'home')
    assert ET.tostring(ET.fromstring(before)) != ET.tostring(root), 'Scrollable Home state did not update'
    assert any(n.get('selected') == 'true' and any(c.get('text') == 'Home' or c.get('content-desc') == 'Home' for c in n.iter('node')) for n in root.iter('node')), 'Selected Home tab missing'

normal = ['home','explore','genre','search','search-results','search-artists','library','library-songs',
          'playlist','collection','album','queue','lyrics','settings','settings-audio',
          'home-empty','home-loading','home-failure','collection-loading','collection-failure','library-empty']
large_scenes = ['home','library','collection','search-results','queue','settings','album']
light_scenes = ['home','library','search-results','settings','queue']
interactions = [('navigation-and-mini', navigation), ('collection-menu', collection),
                ('search-filters', search), ('queue-toggle', queue), ('large-home-scroll', scrolling)]
for scene in normal:
    run(scene, lambda s=scene: start(s))
for scene in large_scenes:
    run(scene+'-large', lambda s=scene: start(s, large=True))
for scene in light_scenes:
    run(scene+'-light', lambda s=scene: start(s, light=True))
for name, action in interactions:
    run(name, action)
# Keep the reproducible artist renderer failure from preventing other destinations' evidence.
# These remain required checks, not quarantined passes.
run('artist', lambda: start('artist'))
run('artist-large', lambda: start('artist', large=True))
total = 2 + len(normal) + len(large_scenes) + len(light_scenes) + len(interactions)
(base / 'apple-whole-summary.txt').write_text(f'{total - len(failures)}/{total} scene and interaction checks passed.\n' + '\n'.join(failures) + '\nProduction UI fixtures; not live provider/account/persistence/audio E2E.\n')
raise SystemExit(1 if failures else 0)
