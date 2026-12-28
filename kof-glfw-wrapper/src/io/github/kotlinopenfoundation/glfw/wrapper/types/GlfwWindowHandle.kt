package io.github.kotlinopenfoundation.glfw.wrapper.types

import cnames.structs.GLFWwindow
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * Type-safe handle for a GLFW [window](https://www.glfw.org/docs/3.4/group__window.html) object.
 *
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
inline value class GlfwWindowHandle internal constructor(
  internal val pointer: CPointer<GLFWwindow>
) {
  /**
   * The native window, for calling GLFW functions the wrapper does not provide.
   * It is valid until the window is destroyed or GLFW is terminated.
   */
  @GlfwNativeInterop
  val nativePointer: CPointer<GLFWwindow> get() = pointer
}

/** Converts the window pointer GLFW passes to window callbacks, which is never `null` for them. */
@OptIn(ExperimentalForeignApi::class)
internal fun callbackWindowOf(window: CPointer<GLFWwindow>?): GlfwWindowHandle =
  GlfwWindowHandle(checkNotNull(window) { "GLFW invoked a window callback without a window" })
