# SPDX-License-Identifier: Apache-2.0
from pathlib import Path
from xml.etree import ElementTree as ET
import unittest

RES = Path(__file__).resolve().parents[1] / "app/doze/res"
ANDROID = "{http://schemas.android.com/apk/res/android}"


class DozeResourcesTest(unittest.TestCase):
    def setUp(self):
        self.screen = ET.parse(RES / "xml/doze_settings.xml").getroot()
        self.rows = {row.get(ANDROID + "key"): row for row in self.screen.iter() if row.get(ANDROID + "key")}

    def test_stable_keys_and_native_structure(self):
        self.assertEqual(self.rows["doze_enable"].tag, "com.android.settingslib.widget.MainSwitchPreference")
        self.assertEqual(self.rows["always_on_display"].tag, "SwitchPreferenceCompat")
        self.assertEqual(self.rows["gesture_pick_up_type"].tag, "ListPreference")
        self.assertEqual(self.rows["gesture_pocket"].tag, "SwitchPreferenceCompat")
        self.assertEqual(self.rows["doze_enable"].get(ANDROID + "persistent"), "false")
        self.assertEqual(self.rows["always_on_display"].get(ANDROID + "persistent"), "false")
        self.assertEqual(self.rows["gesture_availability"].get(ANDROID + "selectable"), "false")
        self.assertIn(self.rows["always_on_display"], self.rows["screen_off_display"])
        self.assertIn(self.rows["gesture_pick_up_type"], self.rows["screen_off_gestures"])
        self.assertIn(self.rows["gesture_pocket"], self.rows["screen_off_gestures"])
        self.assertFalse(any(row.get(ANDROID + "dependency") for row in self.screen.iter()))

    def test_localized_labels_and_modes(self):
        def strings(dirname):
            return {entry.get("name"): entry.text for entry in ET.parse(RES / dirname / "strings.xml").getroot()}

        default = strings("values")
        # Preserve existing shared-ROM translations for labels in locales
        # where this device tree has no custom language override.
        upstream_aliases = {name for name, value in default.items() if value.startswith("@string/")}
        self.assertEqual(set(strings("values-en")), upstream_aliases)
        self.assertEqual(len(upstream_aliases), 6)
        for locale in ("values-hi", "values-gu"):
            translated = strings(locale)
            self.assertEqual(set(default), set(translated), locale)
            self.assertTrue(all(value and value.strip() for value in translated.values()), locale)

        arrays = ET.parse(RES / "values/arrays.xml").getroot()
        modes = arrays.find("string-array[@name='pick_up_gesture_values']")
        entries = arrays.find("string-array[@name='pick_up_gesture_entries']")
        self.assertEqual([item.text for item in modes], ["0", "1", "2"])
        self.assertEqual([item.text for item in entries], [
            "@string/aerodactyl_doze_pickup_off", "@string/aerodactyl_doze_pickup_pulse",
            "@string/aerodactyl_doze_pickup_wake"
        ])
        for row in self.screen.iter():
            for value in row.attrib.values():
                if value.startswith("@string/aerodactyl_"):
                    self.assertIn(value.split("/")[1], default)

    def test_vectors_are_theme_tinted_and_consistently_sized(self):
        for name in ("ic_always_on", "ic_pickup", "ic_pocket"):
            vector = ET.parse(RES / "drawable" / (name + ".xml")).getroot()
            self.assertEqual(vector.tag, "vector")
            self.assertEqual(vector.get(ANDROID + "width"), "24dp")
            self.assertEqual(vector.get(ANDROID + "height"), "24dp")
            self.assertEqual(vector.get(ANDROID + "tint"), "?android:attr/colorControlNormal")
