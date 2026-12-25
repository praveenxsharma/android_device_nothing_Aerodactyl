# Aerodactyl · Nothing Phone (2a) family

This is an Android **device tree**, not a standalone ROM or a flashable image. It supplies product definitions, overlays, configuration, privileged device apps and hardware services for two products. Keep each product paired with its matching vendor files.

| Device | Codename | Product | Model | Wi-Fi overlay |
| --- | --- | --- | --- | --- |
| Nothing Phone (2a) | Pacman | `lineage_Pacman` | A142 | `NothingWifiResPacman` |
| Nothing Phone (2a) Plus | PacmanPro | `lineage_PacmanPro` | A142P | `NothingWifiResPacmanPro` |

Both panels are 1080 × 2412. For model-specific display specifications see Nothing’s [Phone (2a)](https://support.nothing.tech/hc/en-us/articles/22960522709265-What-s-the-screen-parameter-information-of-Phone-2a) and [Phone (2a) Plus](https://support.nothing.tech/hc/en-us/articles/26184896907153-What-are-the-screen-parameters-of-Phone-2a-Plus) support pages.

## Start here

1. **Just reviewing this checkout?** Run the offline checks below. No SDK, signing keys, handset or proprietary files are needed.
2. **Integrating in a ROM?** Place the checkout at `device/nothing/Aerodactyl` in a compatible Android/Lineage-derived source tree. Read the [workspace and device acceptance checklist](docs/validation.md) before building. This repository does not pin the external ROM or ship vendor/kernel prebuilts.
3. **Working on one model?** Start with its `lineage_<codename>.mk`, then `device-<codename>.mk` and `<codename>/BoardConfig.mk`. The two products intentionally have different product overrides and software options; do not copy one wholesale to the other.

### Offline checks

From this checkout, with Python 3:

```sh
python3 -B tools/check_device_tree.py
python3 -B -m unittest discover -s tests -p 'test_*.py' -v
```

With a local [Kotlin compiler](https://kotlinlang.org/docs/command-line.html) and Java runtime, also run:

```sh
sh tools/test-doze.sh
# Or set KOTLINC to the path of an existing kotlinc executable.
```

The [native Ambient display UI](docs/validation.md#native-ambient-display-ui) includes capability-aware status, localized labels, host interaction tests and direct AAPT2 resource compilation.

Additional native, Java and release-audit checks are described in [validation.md](docs/validation.md#extended-host-checks). The release audit is intentionally separate from the normal offline checks: baseline development signing/verification settings are flagged, and the current device tree is not a production-secure ROM.

The Kotlin runner compiles the production Doze service, listener and gesture classes against small host stand-ins. It does not install an APK or substitute for testing the Settings UI, SELinux access and real sensor events on each model.

## Source map

| Area | What lives there |
| --- | --- |
| `BoardConfig-common.mk`, `device-common.mk` | Shared platform build settings, file mappings, packages and external dependencies |
| `Pacman/`, `PacmanPro/`, `configs/skus/` | Variant board configuration, extraction definitions, overlays and region properties |
| `app/doze/`, `app/NothingFelica/` | Ambient display settings and regional FeliCa handling |
| `sensors/`, `fingerprint/`, `vibrator/` | Hardware interface implementations |
| `init/`, `sepolicy/`, `configs/`, `overlay*/` | Boot configuration, policy, runtime settings and resources |
| `tools/`, `tests/` | Standalone preflight, gesture regressions and test doubles |

No installation, flashing or reset command is required for the checks in this repository.
