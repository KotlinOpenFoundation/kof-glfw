package io.github.kotlinopenfoundation.glfw.wrapper.exception

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwErrorCode

/**
 * GLFW has not been initialized (`GLFW_NOT_INITIALIZED`).
 *
 * This occurs if a GLFW function was called that must not be called unless the library is initialized.
 *
 * @param message human-readable description of the error
 * @param cause optional underlying cause
 * @since GLFW 3.0
 */
class NotInitializedGlfwException(
  message: String? = null,
  cause: Throwable? = null
) : GlfwException(message, cause, GlfwErrorCode.NotInitialized)
