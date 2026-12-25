#!/bin/sh
# SPDX-License-Identifier: Apache-2.0
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
if [ -n "${ECJ_JAR:-}" ]; then
    set -- java -jar "$ECJ_JAR" -17
else
    set -- "${JAVAC:-javac}" --release 11
fi
"$@" -d "$tmp" "$root"/tests/features/FeatureTest.java "$root"/tests/features/android/os/*.java \
    "$root"/tests/features/android/util/*.java "$root"/nt-fwk/src/com/nothing/NtFeaturesUtils.java
for product in PacmanEEA PacmanIND PacmanJPN PacmanProEEA PacmanProIND Pacman PacmanPro unknown; do
    case "$product" in PacmanPro*) device=PacmanPro ;; *) device=Pacman ;; esac
    java -cp "$tmp" FeatureTest "$root/system_ext.prop" "$product" "$device"
done
for malformed in '' -1 +1 0xL 0xZZ 00LFF; do
    java -cp "$tmp" FeatureTest "$root/system_ext.prop" PacmanIND Pacman "$malformed"
done
