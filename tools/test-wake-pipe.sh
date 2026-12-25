#!/bin/sh
# SPDX-License-Identifier: Apache-2.0
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
"${CXX:-c++}" -std=c++17 -Wall -Wextra -Werror -pthread "$root/tests/native/wake_pipe.cpp" -o "$tmp/wake-pipe"
"$tmp/wake-pipe"
echo 'PASS: nonblocking wake saturation, poll delivery, drain, descriptor release'
"${CXX:-c++}" -std=gnu++17 -Wall -Wextra -Werror -pthread -I "$root/tests/native/stubs" \
    "$root/sensors/Sensor.cpp" "$root/tests/native/no_device_lifecycle.cpp" -o "$tmp/no-device"
"$tmp/no-device"
echo 'PASS: production sensor construction/teardown on a host with absent device nodes'
"${CXX:-c++}" -std=c++17 -Wall -Wextra -Werror "$root/tests/native/gesture_record.cpp" -o "$tmp/gesture-record"
"$tmp/gesture-record"
echo 'PASS: bounded gesture record parsing, overflow/truncation rejection, coordinates unchanged on rejection'
