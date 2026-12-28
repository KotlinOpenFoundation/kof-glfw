package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.geometry.DoubleVector2
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwCursorMode
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKey
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKeyAction
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwMouseButton
import io.github.kotlinopenfoundation.glfw.wrapper.enums.Joystick
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidEnumValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NotInitializedGlfwException
import kotlin.test.*
import kotlin.time.Duration.Companion.seconds

class GlfwInputTest {

  @Test
  fun `the cursor input mode can be changed`() = withHiddenWindow { window ->
    glfwSetInputMode(window, GlfwInputMode.Cursor, GlfwCursorMode.Hidden)

    assertEquals(GlfwCursorMode.Hidden, glfwGetInputMode(window, GlfwInputMode.Cursor))
  }

  @Test
  fun `sticky keys can be enabled`() = withHiddenWindow { window ->
    glfwSetInputMode(window, GlfwInputMode.StickyKeys, true)

    assertTrue(glfwGetInputMode(window, GlfwInputMode.StickyKeys))
  }

  @Test
  fun `the user data of a joystick that is not present is not stored`() = withGlfw {
    glfwSetJoystickUserPointer(Joystick.Joystick16, "user data")

    assertNull(glfwGetJoystickUserPointer(Joystick.Joystick16))
  }

  @Test
  fun `the joystick user data is forgotten when GLFW is terminated`() {
    // no joystick is connected on test machines, so the user data of a connected joystick is stored directly
    withGlfw { joystickUserData[Joystick.Joystick16] = "user data" }

    withGlfw { assertNull(glfwGetJoystickUserPointer(Joystick.Joystick16)) }
  }

  @Test
  fun `setting the joystick user data before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwSetJoystickUserPointer(Joystick.Joystick1, "user data") }
  }

  @Test
  fun `reading the joystick user data before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwGetJoystickUserPointer(Joystick.Joystick1) }
  }

  @Test
  fun `valid gamepad mappings are accepted`() = withGlfw {
    glfwUpdateGamepadMappings("78696e70757401000000000000000000,kof test gamepad,a:b0,b:b1,")
  }

  @Test
  fun `a gamepad mapping with an invalid GUID throws InvalidValueGlfwException`() = withGlfw {
    assertFailsWith<InvalidValueGlfwException> { glfwUpdateGamepadMappings("abc,kof test gamepad,a:b0,") }
  }

  @Test
  fun `a disconnected joystick has no axes`() = withGlfw {
    assertEquals(emptyList(), glfwGetJoystickAxes(Joystick.Joystick16))
  }

  @Test
  fun `the timer continues from the time it was set to`() = withGlfw {
    glfwSetTime(100.seconds)

    assertTrue(glfwGetTime() in 100.seconds..<101.seconds)
  }

  @Test
  fun `the clipboard returns the string it was set to`() = withNullPlatform {
    glfwSetClipboardString("clipboard contents")

    assertEquals("clipboard contents", glfwGetClipboardString())
  }

  @Test
  fun `an empty clipboard returns null`() = withNullPlatform {
    assertNull(glfwGetClipboardString())
  }

  @Test
  fun `a key and a mouse button are released until they are pressed`() = withNullPlatformWindow { window ->
    assertEquals(GlfwKeyAction.Release, glfwGetKey(window, GlfwKey.A))
    assertEquals(GlfwKeyAction.Release, glfwGetMouseButton(window, GlfwMouseButton.Left))
  }

  @Test
  fun `the name of a printable key is the character it produces`() = withNullPlatform {
    assertEquals(",", glfwGetKeyName(GlfwKey.Comma, 0))
  }

  @Test
  fun `the name of an unknown key is looked up by its scancode`() = withNullPlatform {
    assertEquals(",", glfwGetKeyName(GlfwKey.Unknown, glfwGetKeyScancode(GlfwKey.Comma)))
  }

  @Test
  fun `a key that is not printable has no name`() = withNullPlatform {
    assertNull(glfwGetKeyName(GlfwKey.Enter, 0))
  }

  @Test
  fun `the name of an invalid scancode throws InvalidValueGlfwException`() = withNullPlatform {
    assertFailsWith<InvalidValueGlfwException> { glfwGetKeyName(GlfwKey.Unknown, -1) }
  }

  @Test
  fun `the scancode of the unknown key throws InvalidEnumValueGlfwException`() = withNullPlatform {
    assertFailsWith<InvalidEnumValueGlfwException> { glfwGetKeyScancode(GlfwKey.Unknown) }
  }

  @Test
  fun `the cursor position of a focused window can be set`() = withNullPlatformWindow { window ->
    glfwShowWindow(window)
    glfwFocusWindow(window)

    glfwSetCursorPos(window, DoubleVector2(30.0, 40.0))

    assertEquals(DoubleVector2(30.0, 40.0), glfwGetCursorPos(window))
  }

  @Test
  fun `raw mouse motion can be enabled if it is supported`() = withNullPlatformWindow { window ->
    assertTrue(glfwRawMouseMotionSupported())

    glfwSetInputMode(window, GlfwInputMode.RawMouseMotion, true)

    assertTrue(glfwGetInputMode(window, GlfwInputMode.RawMouseMotion))
  }

  @Test
  fun `a disconnected joystick is not present`() = withGlfw {
    assertFalse(glfwJoystickPresent(Joystick.Joystick16))
  }

  @Test
  fun `a disconnected joystick has no buttons and hats`() = withGlfw {
    assertEquals(emptyList(), glfwGetJoystickButtons(Joystick.Joystick16))
    assertEquals(emptyList(), glfwGetJoystickHats(Joystick.Joystick16))
  }

  @Test
  fun `a disconnected joystick has no name and GUID`() = withGlfw {
    assertNull(glfwGetJoystickName(Joystick.Joystick16))
    assertNull(glfwGetJoystickGUID(Joystick.Joystick16))
  }

  @Test
  fun `a disconnected joystick is not a gamepad`() = withGlfw {
    assertFalse(glfwJoystickIsGamepad(Joystick.Joystick16))
    assertNull(glfwGetGamepadName(Joystick.Joystick16))
    assertNull(glfwGetGamepadState(Joystick.Joystick16))
  }

  @Test
  fun `the raw timer does not run backwards`() = withGlfw {
    val earlierValue = glfwGetTimerValue()

    assertTrue(glfwGetTimerValue() >= earlierValue)
  }

  @Test
  fun `the raw timer has a frequency`() = withGlfw {
    assertTrue(glfwGetTimerFrequency() > 0uL)
  }
}
