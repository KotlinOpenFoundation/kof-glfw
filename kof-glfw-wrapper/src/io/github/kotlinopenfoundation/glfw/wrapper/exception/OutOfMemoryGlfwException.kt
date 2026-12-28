package io.github.kotlinopenfoundation.glfw.wrapper.exception

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwErrorCode

/**
 * A memory allocation failed (`GLFW_OUT_OF_MEMORY`).
 *
 * @param message human-readable description of the error
 * @param cause optional underlying cause
 * @since GLFW 3.0
 */
class OutOfMemoryGlfwException(
  message: String? = null,
  cause: Throwable? = null
) : GlfwException(message, cause, GlfwErrorCode.OutOfMemory)
