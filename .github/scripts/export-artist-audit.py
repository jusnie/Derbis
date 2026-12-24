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
    'artist-audit/*.png', 'player-audit/*.png', 'player-audit/*.txt', 'artist-audit-source.txt', 'instrumentation.txt',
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
# GitHub retains at most ten annotations per step AND truncates each annotation message at
# 4096 characters. One manifest was fine while the audit produced ~26 files, but at ~60 files the
# JSON overran that limit and arrived cut off mid-string, which made every capture unretrievable
# from the API (artifact downloads go to blob storage, which is not always reachable). So the
# manifest is now split into as many bounded chunks as it needs, each well under the cap, and
# the reader joins them by index.
if manifest:
    entries = [f'{json.dumps(k)}:{json.dumps(v)}' for k, v in manifest.items()]
    chunks, current, size = [], [], 0
    for entry in entries:
        if current and size + len(entry) + 1 > 3200:
            chunks.append(current)
            current, size = [], 0
        current.append(entry)
        size += len(entry) + 1
    if current:
        chunks.append(current)
    total = len(chunks)
    for index, chunk in enumerate(chunks, start=1):
        print(f'::notice::ARTIST_AUDIT_MANIFEST {index}/{total} ' + '{' + ','.join(chunk) + '}')
# Surface test failures even if the emulator cannot produce a screenshot.
for path in Path('app/build/outputs/androidTest-results').rglob('*.xml'):
    import xml.etree.ElementTree as ET
    tree = ET.parse(path)
    for failure in list(tree.iter('failure')) + list(tree.iter('error')):
        text = (failure.text or failure.attrib.get('message', 'Unknown instrumentation failure'))[:4000]
        print('::error::' + text.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
