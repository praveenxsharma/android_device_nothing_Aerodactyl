// SPDX-License-Identifier: Apache-2.0
#pragma once

#include <cerrno>
#include <fcntl.h>
#include <unistd.h>

// A wake notification is a level, not a queue. A full non-blocking pipe
// already represents a pending wake; never block the HAL's control thread.
class WakePipe {
  public:
    WakePipe() {
        if (pipe2(mFd, O_CLOEXEC | O_NONBLOCK) != 0) {
            mFd[0] = mFd[1] = -1;
        }
    }

    ~WakePipe() {
        for (int fd : mFd) {
            if (fd >= 0) close(fd);
        }
    }

    WakePipe(const WakePipe&) = delete;
    WakePipe& operator=(const WakePipe&) = delete;

    bool valid() const { return mFd[0] >= 0 && mFd[1] >= 0; }
    int readFd() const { return mFd[0]; }

    void signal() const {
        if (!valid()) return;
        const char byte = 1;
        while (write(mFd[1], &byte, sizeof(byte)) < 0 && errno == EINTR) {}
    }

    void drain() const {
        if (!valid()) return;
        char buffer[128];
        for (;;) {
            const ssize_t count = read(mFd[0], buffer, sizeof(buffer));
            if (count > 0 || (count < 0 && errno == EINTR)) continue;
            break;
        }
    }

  private:
    int mFd[2] = {-1, -1};
};
