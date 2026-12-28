package io.github.kotlinopenfoundation.glfw.wrapper.types

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwErrorCode
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetError
import io.github.kotlinopenfoundation.glfw.wrapper.glfwSetErrorCallback

/**
 * Represents an error reported by the GLFW library.
 *
 * This class encapsulates the error code and its corresponding description.
 *
 * @property code The error code representing the specific type of error encountered.
 * @property description A human-readable string describing the error.
 * @since GLFW 3.3
 *
 * @see glfwGetError
 * @see glfwSetErrorCallback
 */
data class GlfwError(val code: GlfwErrorCode, val description: String)
