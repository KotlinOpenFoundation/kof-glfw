package io.github.kotlinopenfoundation.glfw

import kotlin.native.concurrent.ThreadLocal

/** Identifies the calling thread, as Kotlin/Native has no stable API for it. */
@ThreadLocal
internal val currentThread: Any = Any()

/**
 * Checks that the calling thread is the main thread of the process on macOS, where windows do not work on another one.
 * The other platforms only require that GLFW is always used on the same thread.
 */
internal expect fun checkProcessMainThread()
