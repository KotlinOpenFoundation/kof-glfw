package io.github.kotlinopenfoundation.glfw.wrapper.exception

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwErrorCode

/**
 * The specified standard cursor shape is not available (`GLFW_CURSOR_UNAVAILABLE`).
 *
 * @param message human-readable description of the error
 * @param cause optional underlying cause
 * @since GLFW 3.4
 */
class CursorUnavailableGlfwException(
  message: String? = null,
  cause: Throwable? = null
) : GlfwException(message, cause, GlfwErrorCode.CursorUnavailable)
