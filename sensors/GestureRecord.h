// SPDX-License-Identifier: Apache-2.0
#pragma once

#include <cerrno>
#include <charconv>
#include <cstddef>
#include <string_view>
#include <system_error>
#include <unistd.h>

namespace gesture_record {

enum class Result { ACTIVE, INACTIVE, INVALID, IO_ERROR };
constexpr std::size_t kReadCapacity = 512;

inline bool isSpace(char c) {
    return c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\v' || c == '\f';
}

inline void skipSpace(std::string_view& text) {
    while (!text.empty() && isSpace(text.front())) text.remove_prefix(1);
}

// Parse an int within the supplied byte range. Unlike sscanf on the sysfs
// buffer, from_chars needs neither a NUL terminator nor unchecked conversion.
inline bool takeInteger(std::string_view& text, int& value) {
    skipSpace(text);
    if (text.empty()) return false;
    // The old %d format accepts an optional plus sign as well as a minus.
    if (text.front() == '+') {
        text.remove_prefix(1);
        if (text.empty() || text.front() < '0' || text.front() > '9') return false;
    }
    const auto result = std::from_chars(text.data(), text.data() + text.size(), value, 10);
    if (result.ec != std::errc()) return false;
    text.remove_prefix(static_cast<std::size_t>(result.ptr - text.data()));
    return true;
}

inline bool takeComma(std::string_view& text) {
    if (text.empty() || text.front() != ',') return false;
    text.remove_prefix(1);
    return true;
}

inline Result parse(std::string_view text, int& screenX, int& screenY) {
    int x, y, state;
    if (!takeInteger(text, x) || !takeComma(text) ||
        !takeInteger(text, y) || !takeComma(text) ||
        !takeInteger(text, state)) {
        return Result::INVALID;
    }
    skipSpace(text);
    if (!text.empty()) return Result::INVALID;
    if (state <= 0) return Result::INACTIVE;

    // Update both coordinates only after a complete, active record.
    screenX = x;
    screenY = y;
    return Result::ACTIVE;
}

inline Result read(int fd, int& screenX, int& screenY) {
    if (lseek(fd, 0, SEEK_SET) != 0) return Result::IO_ERROR;

    char buffer[kReadCapacity];
    ssize_t count;
    do {
        count = ::read(fd, buffer, sizeof(buffer));
    } while (count < 0 && errno == EINTR);
    if (count < 0) return Result::IO_ERROR;
    // A full buffer could be a truncated sysfs record. Never parse its prefix.
    if (count == 0 || static_cast<std::size_t>(count) >= sizeof(buffer)) return Result::INVALID;
    return parse(std::string_view(buffer, static_cast<std::size_t>(count)), screenX, screenY);
}

}  // namespace gesture_record
