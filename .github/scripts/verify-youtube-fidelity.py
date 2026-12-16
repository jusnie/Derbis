"""Verify actual native PNG/XML evidence, not source strings or touch bounds alone.

Requires Pillow. Example (no reference assets are bundled in this repository):
  python3 .github/scripts/verify-youtube-fidelity.py EVIDENCE_DIR \
      --reference /path/to/reference-player.png --output /tmp/fidelity.json

Captures are produced by capture-youtube-whole.py at 420 dpi. This checks measured
geometry/rasters and gesture results, NOT full-image identity or live playback.
"""
import argparse
import json
import re
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('evidence', type=Path)
    parser.add_argument('--reference', type=Path)
    parser.add_argument('--output', type=Path)
    args = parser.parse_args()
    root = args.evidence
    density = 420 / 160

    def nodes(scene):
        return ET.parse(root / f'youtube-{scene}.txt').iter('node')

    def bounds(scene, tag):
        node = next(n for n in nodes(scene) if n.get('resource-id', '').endswith(tag))
        return list(map(int, re.findall(r'\d+', node.get('bounds'))))

    result = {
        'scope': 'Actual Android fixture rasters and geometry; not live playback or full-image pixel identity.',
        'density': density,
        'seek': {},
    }
    scenes = [('seek-start', 0), ('seek-middle', .5), ('seek-end', 1),
              ('seek-tap-75', .75), ('seek-drag-90', .9),
              ('seek-switch-reset', 0), ('seek-disabled', 0)]
    for scene, target_fraction in scenes:
        im = Image.open(root / f'youtube-{scene}.png').convert('RGB')
        b = bounds(scene, 'youtube-seek')
        y = round((b[1] + b[3]) / 2)
        width = b[2] - b[0]
        fraction = target_fraction
        if scene in ['seek-tap-75', 'seek-drag-90']:
            event = next(n.get('text', '') for n in nodes(scene)
                         if re.fullmatch(r'Seek:[0-9.]+', n.get('text', '')))
            fraction = float(event.split(':')[1])
            assert abs(fraction - target_fraction) < .01, (scene, fraction)
        expected_x = b[0] + 24 * density + fraction * (width - 48 * density)
        # Off the hairline only the round thumb is white; the active segment
        # cannot skew this independently measured thumb centre.
        radius = 6 * density
        x0, x1 = round(expected_x - radius - 4), round(expected_x + radius + 4)
        y0, y1 = round(y - radius - 3), round(y + radius + 3)
        white = [(x, iy) for iy in range(y0, y1) for x in range(x0, x1)
                 if abs(iy - y) > 3 and min(im.getpixel((x, iy))) >= 230]
        assert white, f'Missing thumb in {scene}'
        xs, ys = zip(*white)
        center_x = (min(xs) + max(xs)) / 2
        diameter = max(ys) - min(ys) + 1
        assert abs(center_x - expected_x) <= 2, (scene, center_x, expected_x)
        assert abs(diameter / density - 12) <= 1, (scene, diameter / density)
        sample_x = round(b[0] + width * .3)
        rows = [iy for iy in range(y - 8, y + 9) if max(im.getpixel((sample_x, iy))) > 30]
        assert rows, f'Missing track in {scene}'
        thickness_px = rows[-1] - rows[0] + 1
        assert thickness_px <= 5, (scene, thickness_px)
        # Ink extent includes anti-aliasing. Integrate coverage over black as a
        # second thickness check; active white is painted over the grey track.
        ink = [im.getpixel((sample_x, iy))[0] for iy in range(y - 8, y + 9)]
        track_color = 255 if .3 < fraction else 158
        equivalent_dp = sum(ink) / track_color / density
        assert abs(equivalent_dp - 1) <= .2, (scene, equivalent_dp)
        result['seek'][scene] = {
            'target_fraction': target_fraction, 'reported_fraction': fraction,
            'thumb_center_px': center_x, 'expected_px': expected_x,
            'thumb_diameter_dp': round(diameter / density, 3),
            'track_ink_px': thickness_px,
            'track_equivalent_coverage_dp': round(equivalent_dp, 3), 'pass': True,
        }

    art = bounds('player-reference', 'youtube-player-artwork')
    pill = bounds('player-reference', 'youtube-song-pill')
    seek = bounds('player-reference', 'youtube-seek')
    transport = bounds('player-reference', 'youtube-player-transport')
    img = Image.open(root / 'youtube-player-reference.png').convert('RGB')
    result['player'] = {
        'art_left_dp': art[0] / density,
        'art_right_dp': (img.width - art[2]) / density,
        'art_height_fraction': (art[3] - art[1]) / img.height,
        'pill_center_error_px': abs((pill[0] + pill[2]) / 2 - img.width / 2),
        'art_bounds_px': art,
        # Normalize to the inspected source screenshot's 390x740 viewport.
        'art_top_at_740': art[1] * 740 / img.height,
        'seek_y_at_740': (seek[1] + seek[3]) / 2 * 740 / img.height,
        'transport_center_y_at_740': (transport[1] + transport[3]) / 2 * 740 / img.height,
    }
    p = result['player']
    assert abs(p['art_left_dp'] - 30) < 1, p
    assert abs(p['art_right_dp'] - 30) < 1, p
    assert abs(p['art_height_fraction'] - .41) < .003, p
    assert p['pill_center_error_px'] <= 2, p
    # Measured landmarks in the pinned reference screenshot (source has no queue).
    assert abs(p['art_top_at_740'] - 63) <= 2, p
    assert abs(p['seek_y_at_740'] - 538) <= 2, p
    assert abs(p['transport_center_y_at_740'] - 629) <= 2, p

    if args.reference:
        reference = Image.open(args.reference).convert('RGB')
        assert reference.size == (390, 740), reference.size
        # Leftmost column is unobstructed background in the reference fixture.
        # Compare every row at native resolution; allow screenshot colour rounding.
        deltas = [abs(a - b) for y in range(reference.height)
                  for a, b in zip(reference.getpixel((0, y)),
                                  img.getpixel((0, round(y * img.height / reference.height))))]
        result['gradient'] = {'max_channel_delta': max(deltas),
                              'mean_channel_delta': sum(deltas) / len(deltas)}
        assert max(deltas) <= 3, result['gradient']

    text = json.dumps(result, indent=2) + '\n'
    if args.output:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(text)
    print(text, end='')


if __name__ == '__main__':
    main()
