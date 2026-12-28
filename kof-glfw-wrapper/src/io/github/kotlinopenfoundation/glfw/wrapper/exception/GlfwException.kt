package io.github.kotlinopenfoundation.glfw.wrapper.exception

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwErrorCode

/**
 * Base exception for all GLFW errors.
 *
 * Wrapper functions throw the subclass matching the [code] of the error GLFW reported during the call.
 *
 * @param message human-readable description of the error
 * @param cause optional underlying cause
 * @property code GLFW error code of the reported error
 * @since GLFW 3.0
 */
sealed class GlfwException(
  message: String?,
  cause: Throwable?,
  val code: GlfwErrorCode
) : RuntimeException(message, cause)
