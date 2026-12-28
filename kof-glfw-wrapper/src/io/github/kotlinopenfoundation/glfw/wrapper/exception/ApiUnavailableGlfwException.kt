package io.github.kotlinopenfoundation.glfw.wrapper.exception

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwErrorCode

/**
 * GLFW could not find support for the requested API on the system (`GLFW_API_UNAVAILABLE`).
 *
 * @param message human-readable description of the error
 * @param cause optional underlying cause
 * @since GLFW 3.0
 */
class ApiUnavailableGlfwException(
  message: String? = null,
  cause: Throwable? = null
) : GlfwException(message, cause, GlfwErrorCode.ApiUnavailable)
