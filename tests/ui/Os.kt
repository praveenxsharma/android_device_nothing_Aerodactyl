// SPDX-License-Identifier: Apache-2.0
package android.os
class Bundle
class Looper { companion object { fun getMainLooper() = Looper() } }
class Handler(looper: Looper) {
    companion object {
        private val queue = ArrayDeque<() -> Unit>()
        fun flush() { while (queue.isNotEmpty()) queue.removeFirst()() }
    }
    fun post(action: () -> Unit): Boolean { queue.add(action); return true }
}
