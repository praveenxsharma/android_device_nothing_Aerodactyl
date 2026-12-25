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
