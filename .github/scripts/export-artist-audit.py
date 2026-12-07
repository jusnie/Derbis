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
files = list(root.glob('artist-audit/*.png')) + list(root.glob('artist-audit-source.txt')) + list(root.glob('instrumentation.txt')) + list(root.glob('direct-capture.txt')) + list(root.glob('crashes.txt')) + list(root.glob('portrait.txt')) + list(root.glob('unit-errors.txt')) + list(root.glob('ios-build-errors.txt')) + list(root.glob('source-portrait.jpg'))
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
    print(f"::notice::ARTIST_AUDIT_BLOB {path.name} {result['sha']}")
# Surface test failures even if the emulator cannot produce a screenshot.
for path in Path('app/build/outputs/androidTest-results').rglob('*.xml'):
    import xml.etree.ElementTree as ET
    tree = ET.parse(path)
    for failure in list(tree.iter('failure')) + list(tree.iter('error')):
        text = (failure.text or failure.attrib.get('message', 'Unknown instrumentation failure'))[:4000]
        print('::error::' + text.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
