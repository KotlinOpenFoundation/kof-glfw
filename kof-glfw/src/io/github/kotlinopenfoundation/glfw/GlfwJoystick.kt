package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwConnectionEvent
import io.github.kotlinopenfoundation.glfw.wrapper.enums.Joystick
import io.github.kotlinopenfoundation.glfw.wrapper.enums.JoystickButtonState
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformErrorGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwGamepadState
import io.github.kotlinopenfoundation.glfw.wrapper.types.JoystickHatState

/**
 * One of the 16 slots for joysticks and gamepads, see [Glfw.joystick].
 *
 * It stands for the slot and not for the device in it, so it stays usable when a device is disconnected,
 * and another device may be connected to it later.
 *
 * It can be used only on the thread that initialized GLFW, and only until the session is closed.
 * Violations throw an [IllegalStateException].
 *
 * The first use of any joystick looks for the connected devices, which throws a [PlatformErrorGlfwException]
 * if one of them cannot be read. The other devices can be used nevertheless afterwards.
 *
 * @param id The number of the slot. It can be used on any thread.
 */
class GlfwJoystick internal constructor(private val session: Glfw, val id: Joystick) {

  /** Whether a device is connected to this slot. */
  val isConnected: Boolean
    get() = run("GlfwJoystick.isConnected", ::glfwJoystickPresent)

  /** The name of the device, which several devices can share, or `null` if none is connected. */
  val name: String?
    get() = run("GlfwJoystick.name", ::glfwGetJoystickName)

  /**
   * The identifier of the kind of device, as used by SDL and in gamepad mappings, or `null` if none is connected.
   * All devices of the same make and model share it.
   */
  val guid: String?
    get() = run("GlfwJoystick.guid", ::glfwGetJoystickGUID)

  /**
   * The current state of all axes, buttons and hats in the order of the device, or `null` if none is connected.
   *
   * They are read one after another, and a list can be empty if the device could not be read for a moment.
   * For devices with a known layout, prefer [gamepadState], which reads all at once.
   */
  val state: GlfwJoystickState?
    get() = run("GlfwJoystick.state") { joystick ->
      val state = GlfwJoystickState(
        axes = glfwGetJoystickAxes(joystick),
        buttons = glfwGetJoystickButtons(joystick),
        hats = glfwGetJoystickHats(joystick)
      )
      // last, as each call may notice that the device was disconnected
      state.takeIf { glfwJoystickPresent(joystick) }
    }

  /** Whether a device is connected whose layout is known, so [gamepadState] is available. */
  val isGamepad: Boolean
    get() = run("GlfwJoystick.isGamepad", ::glfwJoystickIsGamepad)

  /** The name of the gamepad in its mapping, or `null` if [isGamepad] is `false`. */
  val gamepadName: String?
    get() = run("GlfwJoystick.gamepadName", ::glfwGetGamepadName)

  /**
   * The current state in the layout of an Xbox gamepad, or `null` if [isGamepad] is `false`.
   * Buttons the device does not have are reported as released, and its missing axes as 0.
   */
  val gamepadState: GlfwGamepadState?
    get() = run("GlfwJoystick.gamepadState", ::glfwGetGamepadState)

  override fun toString(): String = id.toString()

  private fun <T> run(operation: String, nativeCall: (Joystick) -> T): T = session.run(operation) { nativeCall(id) }
}

/**
 * The state of a joystick, see [GlfwJoystick.state].
 *
 * @param axes The positions of the axes, from -1 to 1.
 * @param buttons The states of the buttons, without the hats.
 * @param hats The directions of the hats.
 */
data class GlfwJoystickState(
  val axes: List<Float>,
  val buttons: List<JoystickButtonState>,
  val hats: List<JoystickHatState>
)

/**
 * A joystick or gamepad was connected or disconnected.
 *
 * @param joystick The slot of the device.
 * @param connection Whether it was connected or disconnected.
 */
data class GlfwJoystickEvent(
  val joystick: GlfwJoystick,
  val connection: GlfwConnectionEvent
)
