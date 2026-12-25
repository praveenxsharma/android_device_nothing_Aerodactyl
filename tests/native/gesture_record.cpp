// SPDX-License-Identifier: Apache-2.0
#include "../../sensors/GestureRecord.h"

#include <cassert>
#include <cstdio>
#include <limits>
#include <string>

using gesture_record::Result;

int main() {
    FILE* file = tmpfile();
    assert(file != nullptr);
    const int fd = fileno(file);
    int x = 111, y = 222;

    const auto read = [&](const std::string& record) {
        assert(ftruncate(fd, 0) == 0);
        if (!record.empty()) {
            assert(pwrite(fd, record.data(), record.size(), 0) == static_cast<ssize_t>(record.size()));
        }
        return gesture_record::read(fd, x, y);
    };

    assert(read("123,456,1\n") == Result::ACTIVE && x == 123 && y == 456);
    assert(read(" +10, -20, +2\r\n") == Result::ACTIVE && x == 10 && y == -20);
    assert(read("1,2,0\n") == Result::INACTIVE && x == 10 && y == -20);
    assert(read("1,2,-1") == Result::INACTIVE && x == 10 && y == -20);

    for (const std::string& bad : {
        std::string(""), std::string("1"), std::string("1,2"), std::string("1,2,"),
        std::string("1,,1"), std::string("1;2;1"), std::string("x,2,1"),
        std::string("1,2,1extra"), std::string("1,2,1,4"), std::string("1,2,1\0", 6),
        std::string("1,2,+-1"), std::string("1,2,-"),
        std::string("999999999999999999999,2,1"), std::string("1,-999999999999999999999,1"),
        std::string("1,2,999999999999999999999"),
        std::string("1,2,1") + std::string(507, ' '),  // fills read capacity
        std::string("1,2,1") + std::string(600, ' ')
    }) {
        assert(read(bad) == Result::INVALID && x == 10 && y == -20);
    }

    const auto maxInt = std::to_string(std::numeric_limits<int>::max());
    const auto minInt = std::to_string(std::numeric_limits<int>::min());
    assert(read(maxInt + "," + minInt + ",1") == Result::ACTIVE);
    assert(x == std::numeric_limits<int>::max() && y == std::numeric_limits<int>::min());

    // A record strictly below capacity needs no NUL and is parsed by byte length.
    assert(read(std::string("3,4,1") + std::string(506, ' ')) == Result::ACTIVE && x == 3 && y == 4);

    fclose(file);
    assert(gesture_record::read(-1, x, y) == Result::IO_ERROR && x == 3 && y == 4);
}
