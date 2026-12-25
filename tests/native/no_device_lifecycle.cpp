// SPDX-License-Identifier: Apache-2.0
// Exercise actual sensor construction and destruction when the expected device
// nodes are unavailable. Do not access/drive hardware on a real handset.
#include "../../sensors/Sensor.h"
#include <cassert>
#include <cstdlib>
#include <dirent.h>

using namespace android::hardware::sensors::V2_1::subhal::implementation;
struct Callback : ISensorsEventCallback {
    void postEvents(const std::vector<Event>&, bool) override { std::abort(); }
};

size_t descriptorCount() {
    DIR* dir = opendir("/proc/self/fd");
    assert(dir);
    size_t count = 0;
    while (readdir(dir) != nullptr) ++count;
    closedir(dir);
    return count;
}
int main() {
    // Fail rather than run this host-only test on a device where the nodes exist.
    assert(access("/sys/devices/platform/soc/11013000.spi3/spi_master/spi3/spi3.0/fts_gesture_fod_pressed", F_OK) != 0);
    assert(access("/sys/devices/platform/soc/11013000.spi3/spi_master/spi3/spi3.0/fts_gesture_single_tap_pressed", F_OK) != 0);
    Callback callback;
    size_t before = descriptorCount();
    for (int n=0; n<100; ++n) {
        UdfpsSensor a(1, &callback);
        SingleTapSensor b(2, &callback);
        a.activate(true);
        a.activate(false);
        b.activate(true);
        b.activate(false);
    }
    assert(descriptorCount() == before);
}
