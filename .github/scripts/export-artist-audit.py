"""API-accessible screenshot transport; normal workflow artifacts remain the archive.

Only small PNG captures and audit diagnostics are exported, never workspace content,
credentials, APKs or arbitrary paths. Git blobs do not modify any branch or commit.
"""
import base64
import json
import os
from pathlib import Path
from urllib.request import Request, urlopen

root = Path('audit-output')
import xml.etree.ElementTree as ET
unit_results = []
for path in Path('app/build/test-results/testDebugUnitTest').glob('TEST-*.xml'):
    suite = ET.parse(path).getroot()
    unit_results.append({key: suite.get(key) for key in ('name', 'tests', 'failures', 'errors', 'skipped')})
if unit_results:
    (root / 'unit-results.txt').write_text(json.dumps(unit_results, indent=2))
patterns = (
    'artist-audit/*.png', 'player-audit/*.png', 'player-audit/*.txt', 'player-audit/canvas-*.mp4', 'player-audit/tidal-dock-liquid.mp4', 'artist-audit-source.txt', 'instrumentation.txt',
    'direct-capture.txt', 'crashes.txt', 'portrait.txt', 'unit-errors.txt', 'chrome-bounds.json',
    'unit-results.txt', 'ios-build-errors.txt', 'source-portrait.jpg', 'source-portrait-apple.jpg',
    'background-playback-audit/*.png', 'background-playback-audit/*.json',
    'background-audit.txt', 'background-build-errors.txt', 'audio-system.log', 'device-state.txt', 'emulator-bootstrap.log', 'emulator-engine.log',
)
files = [path for pattern in patterns for path in root.glob(pattern)]
manifest = {}
for path in files:
    data = path.read_bytes()
    if len(data) > 4 * 1024 * 1024:
        raise ValueError(f'Audit export exceeds size limit: {path.name}')
    request = Request(
        f"https://api.github.com/repos/{os.environ['GITHUB_REPOSITORY']}/git/blobs",
        data=json.dumps({'content': base64.b64encode(data).decode(), 'encoding': 'base64'}).encode(),
        headers={'Authorization': f"Bearer {os.environ['GH_TOKEN']}", 'Accept': 'application/vnd.github+json', 'Content-Type': 'application/json'},
        method='POST',
    )
    with urlopen(request, timeout=60) as response:
        result = json.load(response)
    manifest[path.name] = result['sha']
# An annotation is truncated at 4096 characters. Large capture sets export the
# complete manifest as one blob and put only its ID in the annotation.
if manifest:
    serialized = json.dumps(manifest, separators=(',', ':'))
    if len(serialized) <= 3500:
        print('::notice::ARTIST_AUDIT_MANIFEST ' + serialized)
    else:
        request = Request(
            f"https://api.github.com/repos/{os.environ['GITHUB_REPOSITORY']}/git/blobs",
            data=json.dumps({'content': serialized, 'encoding': 'utf-8'}).encode(),
            headers={'Authorization': f"Bearer {os.environ['GH_TOKEN']}", 'Accept': 'application/vnd.github+json', 'Content-Type': 'application/json'},
            method='POST',
        )
        with urlopen(request, timeout=60) as response:
            manifest_sha = json.load(response)['sha']
        print('::notice::ARTIST_AUDIT_MANIFEST_BLOB ' + manifest_sha)
# Surface test failures even if the emulator cannot produce a screenshot.
for path in Path('app/build/outputs/androidTest-results').rglob('*.xml'):
    import xml.etree.ElementTree as ET
    tree = ET.parse(path)
    for failure in list(tree.iter('failure')) + list(tree.iter('error')):
        text = (failure.text or failure.attrib.get('message', 'Unknown instrumentation failure'))[:4000]
        print('::error::' + text.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
