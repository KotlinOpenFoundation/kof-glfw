package io.github.kotlinopenfoundation.glfw.wrapper.enums

import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_PRESS
import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_RELEASE
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * Joystick button states.
 *
 * @property glfwValue The GLFW constant for the button state.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
enum class JoystickButtonState(
  val glfwValue: Int
) {
  /** The button is pressed. */
  Pressed(GLFW_PRESS),
  /** The button is released. */
  Released(GLFW_RELEASE)
}
