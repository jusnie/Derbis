"""Record real pointer taps in the production dock; no HTML animation or synthetic frames."""
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

base = Path('audit-output/player-audit')
package = 'com.derbis.app.debug'

def adb(*args):
    return subprocess.check_output(['adb', *args], timeout=30)

def launch(fixture, system_scale):
    adb('shell', 'settings', 'put', 'global', 'animator_duration_scale', str(system_scale))
    adb('shell', 'am', 'force-stop', package)
    adb('shell', 'am', 'start', '-W', '-n', f'{package}/com.yasuda.derbis.ui.PlayerAuditActivity',
        '--ez', 'visualAudit', 'true', '--es', 'skin', 'tidal', '--es', 'fixture', fixture)
    time.sleep(6)
    adb('shell', 'uiautomator', 'dump', '/sdcard/tidal-liquid.xml')
    raw = adb('exec-out', 'cat', '/sdcard/tidal-liquid.xml')
    (base / f'tidal-{fixture}-scale-{system_scale}-identity.txt').write_bytes(raw)
    return ET.fromstring(raw)

def center(node):
    x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds', '')))
    return (x1 + x2) // 2, (y1 + y2) // 2

def controls(root):
    result = {}
    for label in ('Explore', 'Search', 'Library', 'Home', 'Play', 'Next'):
        # Selected tabs expose clickable=false; descriptions may also live on a
        # child of a clickable node. Their centers are still valid pointer targets.
        nodes = [n for n in root.iter('node') if n.get('content-desc') == label and n.get('enabled') == 'true']
        assert nodes, f'Missing pointer target {label}'
        result[label] = center(max(nodes, key=lambda n: center(n)[1]))
    return result

def main():
    adb('shell', 'wm', 'size', '1080x2340')
    adb('shell', 'wm', 'density', '420')
    adb('shell', 'settings', 'put', 'system', 'font_scale', '1.0')
    adb('logcat', '-c')
    try:
        targets = controls(launch('dock-motion', 1))
        # Keep the clip bounded and under the evidence export's 4MiB cap.
        remote = subprocess.Popen(['adb', 'shell', 'screenrecord', '--size', '540x1170',
            '--bit-rate', '650000', '--time-limit', '14', '/sdcard/tidal-dock-liquid.mp4'])
        time.sleep(1)
        for label in ('Explore', 'Search', 'Library', 'Home', 'Play', 'Next', 'Explore', 'Library'):
            adb('shell', 'input', 'tap', *map(str, targets[label]))
            time.sleep(0.8)
        remote.wait(timeout=20)
        adb('pull', '/sdcard/tidal-dock-liquid.mp4', str(base / 'tidal-dock-liquid.mp4'))
        adb('shell', 'uiautomator', 'dump', '/sdcard/tidal-liquid.xml')
        final = ET.fromstring(adb('exec-out', 'cat', '/sdcard/tidal-liquid.xml'))
        assert any(n.get('content-desc') == 'Library' and n.get('selected') == 'true' for n in final.iter('node'))
        assert any(n.get('text') == 'Tab: Library' for n in final.iter('node'))
        assert any(n.get('content-desc') == 'Pause' for n in final.iter('node'))
        # Verify the two independent off policies still dispatch and reach static output.
        for fixture, scale in (('dock-static', 1), ('dock-motion', 0)):
            targets = controls(launch(fixture, scale))
            adb('shell', 'input', 'tap', *map(str, targets['Library']))
            time.sleep(1)
            (base / f'tidal-{fixture}-scale-{scale}-settled.png').write_bytes(adb('exec-out', 'screencap', '-p'))
            adb('shell', 'uiautomator', 'dump', '/sdcard/tidal-liquid.xml')
            raw = adb('exec-out', 'cat', '/sdcard/tidal-liquid.xml')
            (base / f'tidal-{fixture}-scale-{scale}-selected.txt').write_bytes(raw)
            root = ET.fromstring(raw)
            assert any(n.get('content-desc') == 'Library' and n.get('selected') == 'true' for n in root.iter('node'))
        runtime = adb('logcat', '-d', '-s', 'AndroidRuntime')
        (base / 'tidal-liquid-runtime.txt').write_bytes(runtime)
        assert b'FATAL EXCEPTION' not in runtime and b'VerifyError' not in runtime
        (base / 'tidal-liquid-interactions.txt').write_text(
            'Recorded production dock pointer taps with app + system motion enabled.\n'
            'Explore/Search/Library/Home/Play/Next dispatched; Library selected and Pause visible.\n'
            'App animations off and system scale zero: Library callback and static settled screenshot passed.\n'
            'Frame-by-frame motion quality requires video review; screenshots do not prove motion absence.\n')
    finally:
        adb('shell', 'settings', 'put', 'global', 'animator_duration_scale', '0')


if __name__ == "__main__":
    main()
