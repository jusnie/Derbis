"""Assert real native close/options hit targets stay pinned while the artist list scrolls.

The audit host uses English strings. Input is uiautomator XML from the emulator;
only public control descriptions and screen bounds are exported, not the full tree.
This checks position, not optical appearance (the PNGs still need visual inspection).
"""
import json
import re
import sys
import xml.etree.ElementTree as ET


def control_bounds(path):
    nodes = list(ET.parse(path).iter('node'))
    result = {}
    for description in ('Back', 'Options'):
        matches = [node for node in nodes if node.get('content-desc') == description]
        if len(matches) != 1:
            raise ValueError(f'{path}: expected one {description!r} control, got {len(matches)}')
        bounds = matches[0].get('bounds', '')
        if not re.fullmatch(r'\[\d+,\d+\]\[\d+,\d+\]', bounds):
            raise ValueError(f'{path}: invalid bounds for {description!r}: {bounds!r}')
        left, top, right, bottom = map(int, re.findall(r'\d+', bounds))
        if right <= left or bottom <= top:
            raise ValueError(f'{path}: empty hit target for {description!r}')
        result[description] = bounds
    return result


def main(before_path, after_path):
    before = control_bounds(before_path)
    after = control_bounds(after_path)
    if before != after:
        raise ValueError(f'Top controls moved during scroll: {before!r} -> {after!r}')
    print(json.dumps({'pinned': True, 'before': before, 'after': after}, indent=2))


if __name__ == '__main__':
    main(*sys.argv[1:])
