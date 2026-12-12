"""Guard against assuming every Compose accessibility label is itself clickable."""
import importlib.util
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET

spec = importlib.util.spec_from_file_location('probe', Path(__file__).with_name('probe-tidal-liquid.py'))
probe = importlib.util.module_from_spec(spec)
spec.loader.exec_module(probe)


class LiquidProbeTest(unittest.TestCase):
    def test_selected_tab_and_label_children_are_valid_pointer_targets(self):
        root = ET.Element('hierarchy')
        ET.SubElement(root, 'node', {'content-desc': 'Search', 'enabled': 'true',
            'clickable': 'true', 'bounds': '[0,0][48,48]'})
        for i, label in enumerate(('Explore', 'Search', 'Library', 'Home', 'Play', 'Next')):
            ET.SubElement(root, 'node', {'content-desc': label, 'enabled': 'true',
                'clickable': 'false', 'bounds': f'[{i * 48},100][{i * 48 + 48},148]'})
        targets = probe.controls(root)
        self.assertEqual((72, 124), targets['Search'])
        self.assertEqual((168, 124), targets['Home'])
        self.assertEqual((216, 124), targets['Play'])
        self.assertEqual((264, 124), targets['Next'])


if __name__ == '__main__':
    unittest.main()
