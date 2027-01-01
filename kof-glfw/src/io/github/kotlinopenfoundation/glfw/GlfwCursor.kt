package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformErrorGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.glfwDestroyCursor
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwCursorHandle
import kotlin.concurrent.Volatile

/**
 * The image of the cursor over a window, see [GlfwWindow.cursor].
 *
 * It is created by [Glfw.createCursor] or [Glfw.createStandardCursorOrNull], and any number of windows can use it.
 * It can be used only on the thread that initialized GLFW, and only until it is closed.
 * Violations throw an [IllegalStateException].
 */
class GlfwCursor internal constructor(
  private val session: Glfw,
  private val openHandle: GlfwCursorHandle
) : AutoCloseable {

  /** Whether this cursor was closed, by itself or with its session. Can be used on any thread. */
  @Volatile
  var isClosed: Boolean = false
    private set

  /** The handle for calling functions of the wrapper, which bypass the checks and must not destroy the cursor. */
  @GlfwNativeInterop
  val handle: GlfwCursorHandle
    get() = checkedHandle("GlfwCursor.handle")

  /**
   * Closes the cursor. It has no effect if the cursor is closed already.
   *
   * The windows using it get the default cursor.
   * If it is closed in a listener, this happens when the call that caused the event returns,
   * or with the next call allowed only on the main thread if the system sent the event without one.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred. The cursor is closed nevertheless.
   */
  override fun close() {
    session.calls.checkMainThread("GlfwCursor.close")
    if (isClosed) return

    markClosed()
    session.forget(this)
    session.calls.release("GlfwCursor.close") { glfwDestroyCursor(openHandle) }
  }

  internal fun markClosed() {
    isClosed = true
  }

  internal fun checkedHandle(operation: String): GlfwCursorHandle {
    check(!isClosed) { "$operation was used with a closed cursor" }
    return openHandle
  }
}
