package io.github.kotlinopenfoundation.glfw

import platform.Foundation.NSThread

internal actual fun checkProcessMainThread() {
  check(NSThread.isMainThread) { "GLFW must be initialized on the main thread of the process on macOS" }
}
