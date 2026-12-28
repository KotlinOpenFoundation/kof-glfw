package io.github.kotlinopenfoundation.glfw.wrapper.exception

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwErrorCode

/**
 * The requested OpenGL or OpenGL ES version is not available (`GLFW_VERSION_UNAVAILABLE`).
 *
 * This includes any requested context or framebuffer hints that are not available on this machine.
 *
 * @param message human-readable description of the error
 * @param cause optional underlying cause
 * @since GLFW 3.0
 */
class VersionUnavailableGlfwException(
  message: String? = null,
  cause: Throwable? = null
) : GlfwException(message, cause, GlfwErrorCode.VersionUnavailable)
