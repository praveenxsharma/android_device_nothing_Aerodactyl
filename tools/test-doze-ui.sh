#!/bin/sh
# SPDX-License-Identifier: Apache-2.0
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
src=$root/app/doze/src/org/lineageos/settings/doze
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
"${KOTLINC:-kotlinc}" "$src"/GesturePolicy.kt "$src"/DozeUiState.kt \
    "$src"/DozeSettingsFragment.kt "$src"/DozeSettingsActivity.kt "$root"/tests/ui/*.kt -nowarn -include-runtime -d "$tmp/ui.jar"
java -jar "$tmp/ui.jar"
