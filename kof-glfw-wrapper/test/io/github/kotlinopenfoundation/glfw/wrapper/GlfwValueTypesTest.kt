package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.cinterop.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwGamepadAxis
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwGamepadButton
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwGamepadButtonState
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwModifierKey
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwGamepadState
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwGammaRamp
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwImage
import io.github.kotlinopenfoundation.glfw.wrapper.types.JoystickHatState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlin.test.*

@OptIn(ExperimentalForeignApi::class)
class GlfwValueTypesTest {

  @Test
  fun `modifier keys report the held modifiers`() {
    val modifiers = GlfwModifierKey(GLFW_MOD_SHIFT or GLFW_MOD_CONTROL)

    assertTrue(modifiers.shift)
    assertTrue(modifiers.control)
    assertFalse(modifiers.alt)
  }

  @Test
  fun `a joystick hat reports its pushed directions`() {
    val hat = JoystickHatState(GLFW_HAT_RIGHT_UP.toUByte())

    assertTrue(hat.right)
    assertTrue(hat.up)
    assertFalse(hat.centered)
  }

  @Test
  fun `a gamepad state is indexed by button and axis`() {
    val buttons = GlfwGamepadButton.entries.map {
      if (it == GlfwGamepadButton.Start) GlfwGamepadButtonState.Pressed else GlfwGamepadButtonState.Released
    }
    val axes = GlfwGamepadAxis.entries.map { it.ordinal / 10f }
    val state = GlfwGamepadState(buttons, axes)

    assertEquals(GlfwGamepadButtonState.Pressed, state[GlfwGamepadButton.Start])
    assertEquals(0.4f, state[GlfwGamepadAxis.LeftTrigger])
  }

  @Test
  fun `a gamepad state without a state for every button is rejected`() {
    val axes = GlfwGamepadAxis.entries.map { 0f }

    assertFailsWith<IllegalArgumentException> { GlfwGamepadState(emptyList(), axes) }
  }

  @Test
  fun `a gamepad state without a value for every axis is rejected`() {
    val buttons = GlfwGamepadButton.entries.map { GlfwGamepadButtonState.Released }

    assertFailsWith<IllegalArgumentException> { GlfwGamepadState(buttons, emptyList()) }
  }

  @Test
  fun `an image whose pixel count overflows Int is rejected`() {
    assertFailsWith<IllegalArgumentException> { GlfwImage(46341, 46341, ByteArray(18532)) }
  }

  @Test
  fun `an empty image is rejected`() {
    assertFailsWith<IllegalArgumentException> { GlfwImage(0, 0, ByteArray(0)) }
  }

  @Test
  fun `an empty gamma ramp is rejected`() {
    assertFailsWith<IllegalArgumentException> { GlfwGammaRamp(UShortArray(0), UShortArray(0), UShortArray(0)) }
  }
}
