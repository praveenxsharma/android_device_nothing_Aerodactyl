# Build integration and acceptance

## What the offline checks establish

`tools/check_device_tree.py` verifies the local product names and model IDs, product inheritance, SKU prop and Wi-Fi overlay wiring, literal local Make paths, structured XML/JSON syntax and the pickup-mode resource values. It checks references without executing the makefiles. It is not a compiler, a VINTF compatibility check or a partition-size check.

`tools/test-doze.sh` exercises the actual service and both gesture handlers using controlled clock, power and sensor doubles. The host test covers the startup stabilization period, stale disabled callbacks, missing sensors, failed then successful registration, restart while asleep, screen transitions, settings changes, wake versus pulse, rapid near/far readings and release on teardown. The driver property and sensor API in the host process are doubles: hardware timing, framework permission checks and SystemUI delivery require a device.

## ROM workspace preflight

1. Use your compatible ROM manifest/revision. Place this repository at `device/nothing/Aerodactyl`. This project does not publish a complete manifest, a verified release selector or a signed build.
2. Provide the matching `device/nothing/Aerodactyl-kernel` prebuilts, common `vendor/nothing/Aerodactyl` tree and the target's `vendor/nothing/Pacman` or `vendor/nothing/PacmanPro`. The shared configuration also inherits MediaTek frameworks, overlays and SELinux policy; the product inherits `vendor/lineage/config/common_full_phone.mk`. Consult the ROM manifest and each extraction definition for provenance. Do not substitute firmware between models.
3. From the device checkout, with `ANDROID_BUILD_TOP` set to the actual source root:
   ```sh
   python3 tools/check_device_tree.py --android-root "$ANDROID_BUILD_TOP" --device Pacman
   python3 tools/check_device_tree.py --android-root "$ANDROID_BUILD_TOP" --device PacmanPro
   ```
   Omit `--device` to check both at once. Missing inputs are listed together. A pass means paths exist, not that they have the right revisions.
4. In the full Android root, run `source build/envsetup.sh`; select the ROM-provided lunch combination for the desired product and release. Confirm with `get_build_var TARGET_PRODUCT`. Compile `m NothingDoze`, then run the ROM's normal full product build, including VINTF, policy and image-size checks. Repeat for the other product. A successful app-only build does not validate the images. Keep verified boot and SELinux settings intact.

## On-device acceptance (separate results for Pacman and PacmanPro)

Use the team's normal authorized device/build process. These steps do not require root. Use the same build and ROM settings for before/after comparisons, and note the model, build ID and result. **Not run by the host suite.**

| Scenario | Expected |
| --- | --- |
| Open ambient display settings; choose each pickup option, then reopen settings | No crash; disabled, pulse and wake persist independently of the Boolean pocket switch |
| Enable pickup pulse, turn off the screen, wait past 2.5 s and lift the handset | One pulse for a qualifying event; unrelated readings do not suppress the next qualifying event |
| Switch to pickup wake | A qualifying lift uses the existing proximity-checked wake behavior rather than a pulse |
| Enable pocket mode; cover/uncover proximity rapidly | Touch pocket state releases promptly when uncovered; duplicate display pulses remain throttled |
| Turn the screen on, disable a gesture, turn off ambient display or enable always-on display | No unofficial gesture wakeups after disable. With the service inactive, the pocket touch state is not left asserted |
| Restart the service through the normal OS lifecycle while the device is asleep | Enabled listeners recover without waiting for another screen-on/screen-off cycle |
| Repeat screen on/off and preference changes, including on a variant missing a configured sensor | No repeated registrations or crash; a missing gesture does not disable another available sensor |

Where the test build allows read-only diagnostics, compare the registered listeners in `adb shell dumpsys sensorservice` and the value of `adb shell getprop sys.touch.pocket_mode`. Do not infer measured battery savings or hardware compatibility solely from the code changes.

### Primary references

- [AOSP: adding products and BoardConfig](https://source.android.com/docs/setup/create/new-device)
- [AOSP: vendor interface objects and compatibility](https://source.android.com/docs/core/architecture/vintf)
- [AndroidX ListPreference: entry values are strings](https://developer.android.com/reference/androidx/preference/ListPreference)
- [AndroidX preference change callbacks run before persistence](https://developer.android.com/reference/androidx/preference/Preference.OnPreferenceChangeListener)
- [SensorManager: registration results, event handler and unregistration](https://developer.android.com/reference/android/hardware/SensorManager)
- [PowerManager: interactive versus dozing devices](https://developer.android.com/reference/android/os/PowerManager#isInteractive())

## Extended host checks

Linux host with a C++17 compiler and Java JDK (or explicit local Eclipse compiler jar):

```sh
sh tools/test-wake-pipe.sh
sh tools/test-features.sh
python3 -B tools/check_device_tree.py --release-audit
```

- The native test first fills the real nonblocking wake pipe, checks that poll wakes, drains it and confirms descriptors close. It then compiles the production sensor source with minimal HIDL stand-ins and repeats construction/teardown with the handset nodes absent. It also exercises bounded parsing of synthetic gesture-record files, including incomplete, malformed, over-capacity, integer-overflow and inactive records; rejected records leave coordinates untouched. It does not send fingerprint input to a device, validate any authentication outcome, exercise the real Android HAL, or use a handset.
- The Java test loads the checked-in feature masks for each SKU and both devices, checks each bit and two-feature conjunction across 512 bits, and exercises malformed inputs. It uses stand-in system properties and build identities.
- The source-only release gate inspects all product conditions and reports explicit AVB development keys, verification-disabled configuration, and explicit permissive policy declarations. It deliberately fails on the existing development BoardConfig. A passing source gate, after the release owner resolves those findings, would still require verification of the actual signed images, boot chain, rollback configuration and compiled SELinux policy.

## Engineering review across the device tree

| Area reviewed | Implemented or verified offline | Required follow-through |
| --- | --- | --- |
| Product/build wiring | Both models' identities, inheritance, model-specific SKU selection, checked-in Make paths and extraction inputs reviewed. Product options differ between Pacman and PacmanPro; preserved rather than homogenized. | Pin the actual compatible ROM manifest, vendor/kernel revisions, build release selector and per-product options; run full build and OTA integration for each. Existing duplicate-rule build workaround requires full build output before removal. |
| Runtime resource overlays | Local package identity, target declaration, Soong definition and product registration are checked. | Use AAPT2 and on-device idmap/overlay diagnostics to prove target-resource compatibility with the chosen ROM release. |
| Feature compatibility library | Invalid property masks no longer crash static initialization or allow unbounded signed shifting. Existing base/product/device XOR results verified using the checked-in values. | Verify feature consumers against stock expectations on regional hardware. |
| Doze, FeliCa boot components | Lifecycle reconciled and boot receivers limited to the expected action. FeliCa receiver remains eligible for framework system broadcasts but is private to the package/same UID otherwise. Regional package-state behavior is unchanged. | Verify boot delivery, SystemUI pulses and JPN vs non-JPN NFC/secure-element behavior. |
| Native gesture sub-HAL | Worker starts after descriptor setup; blocking wake-pipe saturation, descriptor leaks, and join-before-close ordering fixed. Offline native checks exercise host lifecycle only. | Build with the ROM's actual HIDL headers and test single tap, screen-off/screen-on gesture transitions, actual UDFPS integration and sensor HAL VTS on both models. |
| Init, vendor HAL and SELinux | Reviewed module loading, USB Ethernet workaround service, vendor init, policy and service contexts. Did not add allow rules or capabilities or alter init power, thermal, charging, partition or module settings. | Validate module-load lists and vendor dependencies at boot; check the Ethernet workaround with a supported adapter and inspect service errors; verify compiled enforcing policy and relevant denials on-device. |
| Boot chain and signing | A release audit now catches existing test-key configuration for both products and the development verification-disabled setting in the PacmanPro condition. They were inherited from the baseline, not introduced by this branch. | Treat as a production release blocker. An authorized release owner must establish a supported verified-boot key/rollback and bootloader policy and validate signed images on the exact models. Do not experiment with partition layouts, signing keys or relocking an unverified build. |
| Biometrics, vibration and board tuning | Reviewed interfaces and configuration; no unsupported changes to lockout, fingerprint authentication, haptic calibration, RF, power hints, thermal limits or kernel tuning. | Actual vendor implementations and measurements are necessary before tuning these components. Complete boot, recovery, OTA, telephony, camera, NFC, Wi-Fi, Bluetooth, charging, haptics and biometric acceptance separately on both variants. |

The wider audit is a source review, not a certification or hardware validation report. Use `getenforce` on release-test devices, inspect compiled SELinux policy using the ROM's policy tools, and run the appropriate CTS/VTS suites. Do not weaken SELinux, boot verification or access controls to make tests pass.

### Additional primary references

- [AOSP: Sensors Multi-HAL](https://source.android.com/docs/core/interaction/sensors/sensors-multihal)
- [AOSP: sensor reporting modes and one-shot semantics](https://source.android.com/docs/core/interaction/sensors/report-modes)
- [AOSP: runtime resource overlays](https://source.android.com/docs/core/runtime/rros)
- [AOSP AVB metadata flags](https://android.googlesource.com/platform/external/avb/+/refs/heads/main/libavb/avb_vbmeta_image.h)
- [AOSP: signing builds](https://source.android.com/docs/core/ota/sign_builds)
- [AOSP: SELinux validation](https://source.android.com/docs/security/features/selinux/validate)
- [Android: manifest receiver visibility](https://developer.android.com/guide/topics/manifest/receiver-element)

## Native Ambient display UI

NothingDoze is the user-facing app included here. The device tree itself is not a
web application. Its new preferences use the ROM's SettingsLib controls and
expressive theme, with a master switch, a Screen-off display group, a Screen-off
gestures group and explicit availability text. Existing preference keys and
pickup values (0, 1, 2) are unchanged: no gesture threshold, touch driver setting
or wake behavior was changed by this UI revision.

The app displays and enables features using configured sensor types, actual
sensor availability, the Ambient display switch and the always-on setting. It
keeps prior gesture selections when paused and explains missing sensors and
incompatible modes without requiring a first-run dialog. A stale always-on
setting on a device that does not support always-on display is explained with
the existing master-switch reset workflow; the UI does not silently rewrite
that setting. Secure setting failures are reported rather than merely updating
the checkmark. Resume refreshes the visible settings, and Activity recreation
preserves the restored fragment.

English, Hindi and Gujarati labels are provided. Existing upstream translated
labels are aliases in the default resources for other locales; newly introduced
explanatory messages fall back to English in languages not supplied here.
Theme-tinted 24dp vectors are supplemental to text; the rows do not communicate
state by color or icon alone.

### Repeatable local checks

```sh
sh tools/test-doze-ui.sh
sh tools/compile-doze-resources.sh
python3 -B -m unittest discover -s tests -p 'test_*.py' -v
```

The UI runner uses a local Kotlin compiler and Java runtime to compile the
actual Fragment and Activity against small host stand-ins. It checks all 128
feature/master/AOD combinations and selection, save failure, screen resume,
and fragment restoration paths. The resource runner uses the official SDK
AAPT2 (set `AAPT2` if not on PATH) to compile the local XML, strings, arrays
and vectors. Only the full ROM can link against the matching SettingsLib,
AndroidX and device-settings resources. Neither local check renders a real
Android screen.

### Handset UI release checklist

Run separately on Pacman and PacmanPro as part of the full ROM build. After
`m NothingDoze` links successfully against the actual ROM dependencies:

- Open the settings page in light and dark theme, all font sizes including
  large text, and landscape. Check labels, wrapping, layout and touch targets.
- Enable Android TalkBack; confirm every interactive row announces its title,
  selection and switch state, availability is understandable without color,
  and the static explanation is not mistaken for a button.
- Exercise all pickup options, the pocket switch, ambient display master and
  always-on display, including unsupported sensor/always-on variants.
- Change system settings and resume the screen; rotate with the pickup chooser
  open; test that the selected value and back navigation remain intact.
- Verify English, Hindi, Gujarati, an upstream translated locale and right-to-left
  layout. No real handset, screen rendering, TalkBack session, full APK/ROM link
  or UI automation on-device was available for this source-only test.

References:
[AndroidX settings components](https://developer.android.com/develop/ui/views/components/settings/components-and-attributes),
[customizing settings and dynamic summaries](https://developer.android.com/develop/ui/views/components/settings/customize-your-settings),
[organizing native settings](https://developer.android.com/develop/ui/views/components/settings/organize-your-settings),
[AAPT2](https://developer.android.com/tools/aapt2).
