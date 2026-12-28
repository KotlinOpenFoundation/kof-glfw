package io.github.kotlinopenfoundation.glfw.wrapper.types

import cnames.structs.GLFWcursor
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * Type-safe handle for a GLFW [cursor](https://www.glfw.org/docs/3.4/input_guide.html#cursor_object) object.
 *
 * @since GLFW 3.1
 */
@OptIn(ExperimentalForeignApi::class)
inline value class GlfwCursorHandle internal constructor(
  internal val pointer: CPointer<GLFWcursor>
) {
  /**
   * The native cursor, for calling GLFW functions the wrapper does not provide.
   * It is valid until the cursor is destroyed or GLFW is terminated.
   */
  @GlfwNativeInterop
  val nativePointer: CPointer<GLFWcursor> get() = pointer
}
