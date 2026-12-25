// SPDX-License-Identifier: Apache-2.0
#pragma once
#include <cstdint>
#include <string>
namespace android::hardware::sensors::V1_0 {
enum class OperationMode { NORMAL, DATA_INJECTION };
enum class Result { OK, BAD_VALUE, INVALID_OPERATION };
enum class MetaDataEventType { META_DATA_FLUSH_COMPLETE };
enum class SensorStatus { ACCURACY_HIGH };
enum class SensorFlagBits : uint32_t { WAKE_UP=1, ONE_SHOT_MODE=4, DATA_INJECTION=16 };
inline uint32_t& operator|=(uint32_t& flags, SensorFlagBits bits) {
    return flags |= static_cast<uint32_t>(bits);
}
}
namespace android::hardware::sensors::V2_1 {
enum class SensorType { META_DATA=0, ADDITIONAL_INFO=33, DEVICE_PRIVATE_BASE=65536 };
struct SensorInfo {
    int32_t sensorHandle=0, version=0, minDelay=0, maxDelay=0;
    std::string vendor, name, requiredPermission, typeAsString;
    uint32_t fifoReservedEventCount=0, fifoMaxEventCount=0, flags=0;
    SensorType type{};
    float maxRange=0, resolution=0, power=0;
};
struct Event {
    int32_t sensorHandle=0;
    SensorType sensorType{};
    int64_t timestamp=0;
    struct {
        struct { V1_0::MetaDataEventType what{}; } meta;
        struct { float x=0, y=0, z=0; V1_0::SensorStatus status{}; } vec3;
        float data[16]{};
    } u;
};
}
