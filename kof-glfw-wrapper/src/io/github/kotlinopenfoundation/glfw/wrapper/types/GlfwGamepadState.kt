package io.github.kotlinopenfoundation.glfw.wrapper.types

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwGamepadAxis
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwGamepadButton
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwGamepadButtonState

/**
 * [State of a gamepad](https://www.glfw.org/docs/3.4/structGLFWgamepadstate.html), including all buttons and axes.
 *
 * Index it by [GlfwGamepadButton] or [GlfwGamepadAxis], e.g. `state[GlfwGamepadButton.A]`.
 *
 * @property buttons The states of each gamepad button, indexed by [GlfwGamepadButton] ordinal.
 * @property axes The values of each gamepad axis, indexed by [GlfwGamepadAxis] ordinal.
 *   Values range from -1.0 to 1.0 inclusive.
 * @since GLFW 3.3
 */
data class GlfwGamepadState(
  val buttons: List<GlfwGamepadButtonState>,
  val axes: List<Float>
) {
  init {
    require(buttons.size == GlfwGamepadButton.entries.size) {
      "A gamepad state needs ${GlfwGamepadButton.entries.size} button states, but got ${buttons.size}"
    }
    require(axes.size == GlfwGamepadAxis.entries.size) {
      "A gamepad state needs ${GlfwGamepadAxis.entries.size} axis values, but got ${axes.size}"
    }
  }

  /** Returns the state of the specified [button]. */
  operator fun get(button: GlfwGamepadButton): GlfwGamepadButtonState = buttons[button.ordinal]

  /** Returns the value of the specified [axis], from -1.0 to 1.0 inclusive. */
  operator fun get(axis: GlfwGamepadAxis): Float = axes[axis.ordinal]
}
