package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_CONNECTED
import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_DISCONNECTED
import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_JOYSTICK_2
import io.github.kotlinopenfoundation.glfw.cinterop.glfwSetJoystickCallback
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwConnectionEvent
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.enums.Joystick
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.invoke
import kotlin.test.*

private const val MAPPING = "78696e70757401000000000000000000,kof test gamepad,a:b0,b:b1,"

@OptIn(ExperimentalForeignApi::class)
class GlfwJoystickTest {

  @Test
  fun `a slot without a device has no state`() = withNullPlatformSession { glfw ->
    val joystick = glfw.joystick(Joystick.Joystick16)

    assertEquals(Joystick.Joystick16, joystick.id)
    assertFalse(joystick.isConnected)
    assertNull(joystick.name)
    assertNull(joystick.guid)
    assertNull(joystick.state)
    assertFalse(joystick.isGamepad)
    assertNull(joystick.gamepadName)
    assertNull(joystick.gamepadState)
    assertEquals(emptyList(), glfw.connectedJoysticks)
  }

  @Test
  fun `a slot is always the same object`() = withNullPlatformSession { glfw ->
    assertSame(glfw.joystick(Joystick.Joystick2), glfw.joystick(Joystick.Joystick2))
  }

  @Test
  fun `connecting and disconnecting a joystick is sent with its slot`() = withNullPlatformSession { glfw ->
    val events = glfw.joystickEvents.record()

    glfw.invokeCallback(::glfwSetJoystickCallback) { callback ->
      callback(GLFW_JOYSTICK_2, GLFW_CONNECTED)
      callback(GLFW_JOYSTICK_2, GLFW_DISCONNECTED)
    }

    val joystick = glfw.joystick(Joystick.Joystick2)
    assertEquals(
      listOf(
        GlfwJoystickEvent(joystick, GlfwConnectionEvent.Connected),
        GlfwJoystickEvent(joystick, GlfwConnectionEvent.Disconnected)
      ),
      events
    )
  }

  @Test
  fun `valid gamepad mappings are accepted`() = withNullPlatformSession { glfw ->
    glfw.updateGamepadMappings("# a comment\n$MAPPING\n")
  }

  @Test
  fun `invalid gamepad mappings are refused`() = withNullPlatformSession { glfw ->
    assertFailsWith<InvalidValueGlfwException> { glfw.updateGamepadMappings("abc,kof test gamepad,a:b0,") }
    val failure = assertFailsWith<IllegalArgumentException> { glfw.updateGamepadMappings("$MAPPING\u0000") }

    assertEquals(
      "The gamepad mappings must not contain \\u0000, found at index ${MAPPING.length}",
      failure.message
    )
  }

  /** GLFW reads the bit of a hat after skipping one character, which is the end of the line here. */
  @Test
  fun `a gamepad mapping ending with an incomplete hat is refused`() = withNullPlatformSession { glfw ->
    for (hat in listOf("h", "h0", "+h12", "h 0")) {
      assertFailsWith<IllegalArgumentException> { glfw.updateGamepadMappings("$MAPPING\r\n${MAPPING}dpup:$hat\n") }
    }
    glfw.updateGamepadMappings("# dpup:h0\n${MAPPING}dpup:h0.1")
  }

  @Test
  fun `joysticks cannot be used after the session was closed`() {
    val glfw = Glfw.initialize { platform = GlfwPlatform.Null }
    val joystick = glfw.joystick(Joystick.Joystick1)

    glfw.close()

    assertEquals(Joystick.Joystick1, joystick.id)
    assertFailsWith<IllegalStateException> { joystick.isConnected }
    assertFailsWith<IllegalStateException> { joystick.state }
    assertFailsWith<IllegalStateException> { glfw.joystick(Joystick.Joystick1) }
    assertFailsWith<IllegalStateException> { glfw.connectedJoysticks }
    assertFailsWith<IllegalStateException> { glfw.joystickEvents.listen { } }
    assertFailsWith<IllegalStateException> { glfw.updateGamepadMappings(MAPPING) }
  }

  @Test
  fun `joysticks cannot be used on another thread`() = withNullPlatformSession { glfw ->
    val joystick = glfw.joystick(Joystick.Joystick1)

    assertFailsWith<IllegalStateException> { onOtherThread { joystick.state }.getOrThrow() }
    assertFailsWith<IllegalStateException> { onOtherThread { glfw.joystickEvents.listen { } }.getOrThrow() }
  }
}
