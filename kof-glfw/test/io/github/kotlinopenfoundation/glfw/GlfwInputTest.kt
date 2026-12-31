package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.DoubleVector2
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwCursorMode
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKey
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwMouseButton
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidEnumValueGlfwException
import kotlin.test.*

class GlfwInputTest {

  @Test
  fun `keys and mouse buttons are not pressed initially`() = withNullPlatformWindow { _, window ->
    assertFalse(window.isPressed(GlfwKey.A))
    assertFalse(window.isPressed(GlfwMouseButton.Left))
  }

  @Test
  fun `the state of the unknown key cannot be queried`() = withNullPlatformWindow { _, window ->
    assertFailsWith<InvalidEnumValueGlfwException> { window.isPressed(GlfwKey.Unknown) }
  }

  @Test
  fun `the cursor position of a focused window can be set`() = withNullPlatformWindow { _, window ->
    window.focus()

    window.cursorPosition = DoubleVector2(30.0, 40.0)

    assertEquals(DoubleVector2(30.0, 40.0), window.cursorPosition)
  }

  @Test
  fun `the cursor mode can be changed`() = withNullPlatformWindow { _, window ->
    assertEquals(GlfwCursorMode.Normal, window.cursorMode)

    window.cursorMode = GlfwCursorMode.Disabled

    assertEquals(GlfwCursorMode.Disabled, window.cursorMode)
  }

  @Test
  fun `the input modes are disabled initially and can be enabled separately`() = withNullPlatformWindow { _, window ->
    val modes = listOf(
      window::hasStickyKeys, window::hasStickyMouseButtons, window::reportsLockKeys, window::usesRawMouseMotion
    )

    modes.forEachIndexed { index, mode ->
      mode.set(true)
      assertEquals(modes.indices.map { it <= index }, modes.map { it.get() }, mode.name)
    }
  }

  @Test
  fun `raw mouse motion is supported on the Null platform`() = withNullPlatformSession { glfw ->
    assertTrue(glfw.isRawMouseMotionSupported)
  }

  /** Not on the Null platform, which supports it. */
  @Test
  fun `raw mouse motion can be disabled even if the system does not support it`() = Glfw.initialize().use { glfw ->
    val window = glfw.createTestWindow { isVisible = false }

    window.usesRawMouseMotion = false

    assertFalse(window.usesRawMouseMotion)
  }

  @Test
  fun `the name of a printable key is what it produces`() = withNullPlatformSession { glfw ->
    assertEquals(",", glfw.keyName(GlfwKey.Comma))
  }

  @Test
  fun `keys that are unknown or not printable have no name`() = withNullPlatformSession { glfw ->
    assertNull(glfw.keyName(GlfwKey.Unknown))
    assertNull(glfw.keyName(GlfwKey.Enter))
  }

  /** Not on the Null platform, which has all keys. */
  @Test
  fun `the name of any key can be queried even if the keyboard does not have it`() = Glfw.initialize().use { glfw ->
    val names = GlfwKey.entries.mapNotNull(glfw::keyName)

    assertEquals(emptyList(), names.filter { it.isEmpty() })
  }

  @Test
  fun `the clipboard contains the text it was set to`() = withNullPlatformSession { glfw ->
    assertNull(glfw.clipboardText)

    glfw.setClipboardText("Žltý kôň")

    assertEquals("Žltý kôň", glfw.clipboardText)
  }

  @Test
  fun `clipboard text that GLFW would cut off is refused`() = withNullPlatformSession { glfw ->
    glfw.setClipboardText("before")

    assertFailsWith<IllegalArgumentException> { glfw.setClipboardText("cut\u0000off") }

    assertEquals("before", glfw.clipboardText)
  }
}
