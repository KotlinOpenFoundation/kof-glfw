package io.github.kotlinopenfoundation.glfw.wrapper.types

import cnames.structs.GLFWmonitor
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * Type-safe handle for a GLFW [monitor](https://www.glfw.org/docs/3.4/group__monitor.html) object.
 *
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
inline value class GlfwMonitorHandle internal constructor(
  internal val pointer: CPointer<GLFWmonitor>
) {
  /**
   * The native monitor, for calling GLFW functions the wrapper does not provide.
   * It is valid until the monitor is disconnected or GLFW is terminated.
   */
  @GlfwNativeInterop
  val nativePointer: CPointer<GLFWmonitor> get() = pointer
}
