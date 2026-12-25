#!/bin/sh
# SPDX-License-Identifier: Apache-2.0
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
src=$root/app/doze/src/org/lineageos/settings/doze
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
"${KOTLINC:-kotlinc}" "$src"/GesturePolicy.kt "$src"/GestureSensor.kt "$src"/PickupSensor.kt \
    "$src"/PocketSensor.kt "$src"/DozeService.kt "$root"/tests/doze/*.kt -nowarn -include-runtime -d "$tmp/tests.jar"
java -jar "$tmp/tests.jar"
