# SPDX-License-Identifier: Apache-2.0
import shutil
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))
from check_device_tree import validate


class PreflightTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name) / "device/nothing/Aerodactyl"
        shutil.copytree(ROOT, self.root, ignore=shutil.ignore_patterns(".git", "__pycache__"))

    def errors(self, **options):
        return "\n".join(validate(self.root, **options)[0])

    def test_clean_checkout(self):
        self.assertFalse(self.errors())

    def test_product_identity_and_registration(self):
        (self.root / "AndroidProducts.mk").write_text("")
        file = self.root / "lineage_Pacman.mk"
        file.write_text(file.read_text().replace("PRODUCT_MODEL := A142", "PRODUCT_MODEL := A142P"))
        errors = self.errors()
        self.assertIn("unregistered lineage_Pacman.mk", errors)
        self.assertIn("expected PRODUCT_MODEL := A142", errors)

    def test_detects_corrupt_config_and_missing_local_input(self):
        (self.root / "configs/power/powerhint.json").write_text("{")
        (self.root / "configs/audio/audio_effects.xml").unlink()
        errors = self.errors()
        self.assertIn("powerhint.json", errors)
        self.assertIn("missing configs/audio/audio_effects.xml", errors)

    def test_external_checks_are_variant_scoped(self):
        errors = self.errors(android_root=Path(self.tmp.name), selected="PacmanPro")
        self.assertIn("vendor/nothing/PacmanPro/PacmanPro-vendor.mk", errors)
        self.assertNotIn("vendor/nothing/Pacman/Pacman-vendor.mk", errors)
        self.assertIn("missing Image.lz4", errors)
