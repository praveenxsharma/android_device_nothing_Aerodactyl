#!/bin/sh
# SPDX-License-Identifier: Apache-2.0
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
"${AAPT2:-aapt2}" compile --dir "$root/app/doze/res" -o "$tmp/resources.zip"
echo 'PASS: AAPT2 compiled local NothingDoze resources (not linked against ROM)'
