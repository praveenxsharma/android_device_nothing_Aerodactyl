#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Offline preflight. Does not execute makefiles, access a phone, or download blobs."""
import argparse
import json
import re
import sys
from pathlib import Path
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
PRODUCTS = {"Pacman": ("A142", "nonPro"), "PacmanPro": ("A142P", "Pro")}
TREE = "device/nothing/Aerodactyl"
ANDROID = "{http://schemas.android.com/apk/res/android}"


def validate(root, android_root=None, selected=None):
    problems = []
    products = list(PRODUCTS) if not selected else [selected]

    def read(path):
        try:
            return (root / path).read_text(encoding="utf-8")
        except (OSError, UnicodeError) as exc:
            problems.append(f"{path}: {exc}")
            return ""

    def require(base, name, reason):
        if not (base / name).exists():
            problems.append(f"{reason}: missing {name}")

    def make(path):
        return "\n".join(line.split("#", 1)[0] for line in read(path).splitlines())

    def expect(ok, message):
        if not ok:
            problems.append(message)

    xml_count = json_count = 0
    for suffix in ("xml", "json"):
        for path in sorted(root.rglob("*." + suffix)):
            if any(part.startswith(".") for part in path.relative_to(root).parts):
                continue
            try:
                if suffix == "xml":
                    ET.parse(path)
                    xml_count += 1
                else:
                    json.loads(path.read_text(encoding="utf-8"))
                    json_count += 1
            except (OSError, ValueError, ET.ParseError) as exc:
                problems.append(f"{path.relative_to(root)}: {exc}")

    files = ["BoardConfig-common.mk", "device-common.mk"]
    registration = make("AndroidProducts.mk")
    for variant in products:
        model, sku = PRODUCTS[variant]
        p_name = f"lineage_{variant}"
        product = p_name + ".mk"
        expect(f"$(LOCAL_DIR)/{product}" in registration.split(), f"AndroidProducts.mk: unregistered {product}")
        p_text = make(product)
        for key, value in {"PRODUCT_DEVICE": variant, "PRODUCT_MODEL": model, "PRODUCT_NAME": p_name}.items():
            expect(re.search(rf"^\s*{key}\s*:=\s*{re.escape(value)}\s*$", p_text, re.M),
                   f"{product}: expected {key} := {value}")
        device = f"device-{variant}.mk"
        definition = make(device)
        expect(f"{TREE}/{device})" in p_text, f"{product}: missing {device} inheritance")
        expect(f"{TREE}/device-common.mk)" in definition, f"{device}: missing shared product")
        expect(f"configs/skus/{sku}/" in definition and any((root / "configs/skus" / sku).glob("build_*.prop")),
               f"{device}: missing SKU map for {sku}")
        overlay = f"NothingWifiRes{variant}"
        expect(overlay in definition.split(), f"{device}: missing {overlay} package")
        bp = f"{variant}/overlay/{overlay}/Android.bp"
        expect(f'name: "{overlay}"' in read(bp), f"{bp}: expected module {overlay}")
        files.extend((product, device, f"{variant}/BoardConfig.mk"))

    for file in files:
        code = make(file)
        for local in re.findall(r"\$\((?:LOCAL_PATH|DEVICE_PATH)\)/([A-Za-z0-9_./-]+)", code):
            require(root, local, file)
        if android_root is not None:
            for ext in re.findall(r"(?:inherit-product,\s*|^\s*include\s+)((?:device|hardware|vendor)/[\w./-]+\.mk)", code, re.M):
                require(android_root, ext, file)
    # The picker must return the three values understood by the gesture policy.
    try:
        res = root / "app/doze/res"
        pref = ET.parse(res / "xml/doze_settings.xml").find(f".//ListPreference[@{ANDROID}key='gesture_pick_up_type']")
        expect(pref is not None and pref.get(ANDROID + "entryValues") == "@array/pick_up_gesture_values",
               "doze_settings.xml: pickup preference has no matching entryValues")
        array = ET.parse(res / "values/arrays.xml").find("string-array[@name='pick_up_gesture_values']")
        expect(array is not None and [x.text for x in array.findall("item")] == ["0", "1", "2"],
               "arrays.xml: expected disabled / pulse / wake values")
    except (OSError, ET.ParseError) as exc:
        problems.append(f"pickup resources: {exc}")

    if android_root is not None:
        expect((android_root / TREE).resolve() == root.resolve(),
               f"tree must be checked out at {TREE} below --android-root")
        for name in ("build/envsetup.sh", "tools/extract-utils/extract_utils", "hardware/mediatek/vintf/mediatek_framework_compatibility_matrix.xml"):
            require(android_root, name, "Android workspace")
        kernel = android_root / (TREE + "-kernel")
        for name in ("Image.lz4", "dtbo.img", "dtb", "kernel-uapi-headers.tar.gz",
                     "modules/system_dlkm.modules.load", "modules/vendor_dlkm.modules.load",
                     "modules/vendor_ramdisk.modules.load", "modules/vendor_ramdisk.modules.load.recovery"):
            require(kernel, name, "prebuilt kernel tree")
    return problems, (len(products), xml_count, json_count)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--android-root", type=Path, help="add external ROM, vendor and prebuilt kernel path checks")
    parser.add_argument("--device", choices=PRODUCTS, help="limit product wiring and external vendor checks to one model")
    args = parser.parse_args()
    problems, counts = validate(ROOT, args.android_root, args.device)
    if problems:
        for problem in problems:
            print("ERROR:", problem, file=sys.stderr)
        return 1
    print("PASS: %s product(s), %s XML and %s JSON files; local wiring checked." % counts)
    print("External paths checked (not a build)." if args.android_root else "External vendor/kernel/ROM dependencies not checked.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
