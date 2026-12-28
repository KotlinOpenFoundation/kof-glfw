package io.github.kotlinopenfoundation.glfw.wrapper.exception

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwErrorCode

/**
 * A window that does not have an OpenGL or OpenGL ES context was passed to a function that
 * requires it (`GLFW_NO_WINDOW_CONTEXT`).
 *
 * @param message human-readable description of the error
 * @param cause optional underlying cause
 * @since GLFW 3.2
 */
class NoWindowContextGlfwException(
  message: String? = null,
  cause: Throwable? = null
) : GlfwException(message, cause, GlfwErrorCode.NoWindowContext)
