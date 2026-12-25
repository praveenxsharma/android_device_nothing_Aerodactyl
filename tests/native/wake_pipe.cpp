// SPDX-License-Identifier: Apache-2.0
#include "../../sensors/WakePipe.h"

#include <cassert>
#include <chrono>
#include <poll.h>
#include <thread>

int main() {
    int fd;
    {
        WakePipe signal;
        assert(signal.valid());
        fd = signal.readFd();
        assert(fcntl(fd, F_GETFD) & FD_CLOEXEC);
        assert(fcntl(fd, F_GETFL) & O_NONBLOCK);
        pollfd p = {fd, POLLIN, 0};
        assert(poll(&p, 1, 0) == 0);
        for (int n = 0; n < 100000; ++n) signal.signal();
        assert(poll(&p, 1, 0) == 1 && p.revents & POLLIN);
        signal.drain();
        assert(poll(&p, 1, 0) == 0);
        std::thread sender([&] {
            std::this_thread::sleep_for(std::chrono::milliseconds(10));
            signal.signal();
        });
        assert(poll(&p, 1, 1000) == 1);
        sender.join();
        signal.drain();
        assert(poll(&p, 1, 0) == 0);
    }
    assert(fcntl(fd, F_GETFD) == -1 && errno == EBADF);
}
