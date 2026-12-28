package io.github.kotlinopenfoundation.glfw.wrapper.enums

import io.github.kotlinopenfoundation.glfw.cinterop.*
import io.github.kotlinopenfoundation.glfw.wrapper.exception.GlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.glfwInit
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * GLFW error codes, as reported to the error callback and carried by [GlfwException].
 *
 * See the [GLFW error code documentation](https://www.glfw.org/docs/3.4/group__errors.html) for details.
 *
 * @property glfwValue The GLFW constant of the error code.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
enum class GlfwErrorCode(val glfwValue: Int) {
  /** A GLFW function that requires initialization was called before [glfwInit]. */
  NotInitialized(GLFW_NOT_INITIALIZED),

  /** A function that uses the current context was called while no context is current on the calling thread. */
  NoCurrentContext(GLFW_NO_CURRENT_CONTEXT),

  /** One of the arguments to the function was an invalid enum value. */
  InvalidEnum(GLFW_INVALID_ENUM),

  /** One of the arguments to the function was an invalid value. */
  InvalidValue(GLFW_INVALID_VALUE),

  /** A memory allocation failed. */
  OutOfMemory(GLFW_OUT_OF_MEMORY),

  /** GLFW could not find support for the requested API on the system. */
  ApiUnavailable(GLFW_API_UNAVAILABLE),

  /** The requested OpenGL or OpenGL ES version is not available on this machine. */
  VersionUnavailable(GLFW_VERSION_UNAVAILABLE),

  /** A platform-specific error occurred that does not match any of the more specific categories. */
  PlatformError(GLFW_PLATFORM_ERROR),

  /** The requested format is not supported or available. */
  FormatUnavailable(GLFW_FORMAT_UNAVAILABLE),

  /**
   * The specified window does not have an OpenGL or OpenGL ES context.
   *
   * @since GLFW 3.2
   */
  NoWindowContext(GLFW_NO_WINDOW_CONTEXT),

  /**
   * The specified standard cursor shape is not available.
   *
   * @since GLFW 3.4
   */
  CursorUnavailable(GLFW_CURSOR_UNAVAILABLE),

  /**
   * The requested feature is not provided by the platform.
   *
   * @since GLFW 3.4
   */
  FeatureUnavailable(GLFW_FEATURE_UNAVAILABLE),

  /**
   * The requested feature is not implemented for the platform.
   *
   * @since GLFW 3.4
   */
  FeatureUnimplemented(GLFW_FEATURE_UNIMPLEMENTED),

  /**
   * The platform could not be detected or none of the requested platforms is supported.
   *
   * @since GLFW 3.4
   */
  PlatformUnavailable(GLFW_PLATFORM_UNAVAILABLE);

  companion object {
    /** Returns the [GlfwErrorCode] for the given GLFW constant, or `null` if not found. */
    fun fromGlfwValue(value: Int): GlfwErrorCode? = entries.find { it.glfwValue == value }
  }
}
