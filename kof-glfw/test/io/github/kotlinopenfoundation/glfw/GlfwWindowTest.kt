package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.FloatVector2
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetWindowPos
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwImage
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowFrameSize
import kotlin.test.*

class GlfwWindowTest {

  @Test
  fun `the title can be changed`() = withNullPlatformWindow { _, window ->
    window.title = "Žltý kôň"

    assertEquals("Žltý kôň", window.title)
  }

  @Test
  fun `the size and the framebuffer size follow a resize`() = withNullPlatformWindow { _, window ->
    window.size = IntVector2(400, 300)

    assertEquals(IntVector2(400, 300), window.size)
    assertEquals(IntVector2(400, 300), window.framebufferSize)
  }

  @Test
  fun `the opacity can be changed`() = withNullPlatformWindow { _, window ->
    window.opacity = 0.5f

    assertEquals(0.5f, window.opacity)
  }

  @Test
  fun `the content scale is reported`() = withNullPlatformWindow { _, window ->
    assertEquals(FloatVector2(1f, 1f), window.contentScale)
  }

  @Test
  fun `an undecorated window has no frame`() = withNullPlatformSession { glfw ->
    val window = glfw.createTestWindow { isDecorated = false }

    assertEquals(GlfwWindowFrameSize(0, 0, 0, 0), window.frameSize)
  }

  @Test
  fun `the settable attributes can be changed`() = withNullPlatformWindow { _, window ->
    val attributes = listOf(
      window::isResizable, window::isDecorated, window::isFloating, window::iconifiesOnFocusLoss,
      window::focusesOnShow, window::passesMouseThrough
    )

    attributes.forEach { attribute ->
      val changed = !attribute.get()
      attribute.set(changed)
      assertEquals(changed, attribute.get(), attribute.name)
    }
  }

  @Test
  fun `a hidden window can be shown and focused`() = withNullPlatformWindow { _, window ->
    window.hide()
    assertFalse(window.isVisible)

    window.show()
    window.focus()

    assertTrue(window.isVisible)
    assertTrue(window.isFocused)
  }

  @Test
  fun `a maximized or iconified window can be restored`() = withNullPlatformWindow { _, window ->
    window.maximize()
    assertTrue(window.isMaximized)
    window.restore()
    assertFalse(window.isMaximized)

    window.iconify()
    assertTrue(window.isIconified)
    window.restore()
    assertFalse(window.isIconified)
  }

  @Test
  fun `actions without a visible effect on the Null platform are accepted`() = withNullPlatformWindow { _, window ->
    window.requestAttention()
    window.setIcon(listOf(GlfwImage(1, 1, ByteArray(4))))
    window.setIcon(emptyList())
    assertFalse(window.isHovered)
  }

  @Test
  fun `the size limits are applied and can be removed`() = withNullPlatformWindow { _, window ->
    // only the width, and one limit at a time: the Null platform of GLFW 3.4 applies other limits incorrectly
    window.setSizeLimits(minimum = IntVector2(500, 0), maximum = null)
    assertEquals(500, window.size.x)
    window.setSizeLimits(minimum = null, maximum = IntVector2(200, 1000))
    assertEquals(200, window.size.x)

    window.setSizeLimits(minimum = null, maximum = null)
    window.size = IntVector2(1000, 100)
    window.clearAspectRatio() // makes the Null platform apply the limits again

    assertEquals(IntVector2(1000, 100), window.size)
  }

  @Test
  fun `the aspect ratio is applied and can be removed`() = withNullPlatformWindow { _, window ->
    window.size = IntVector2(400, 400)
    window.setAspectRatio(2, 1)
    assertEquals(IntVector2(400, 200), window.size)

    window.clearAspectRatio()
    window.size = IntVector2(400, 400)
    window.setSizeLimits(minimum = null, maximum = null) // makes the Null platform apply the aspect ratio again

    assertEquals(IntVector2(400, 400), window.size)
  }

  @Test
  fun `invalid size limits are refused by GLFW`() = withNullPlatformWindow { _, window ->
    assertFailsWith<InvalidValueGlfwException> {
      window.setSizeLimits(minimum = IntVector2(200, 200), maximum = IntVector2(100, 100))
    }
  }

  @Test
  @OptIn(GlfwNativeInterop::class)
  fun `a window is created as configured`() = withNullPlatformSession { glfw ->
    val window = glfw.createTestWindow {
      isResizable = false
      isVisible = false
      isFloating = true
      iconifiesOnFocusLoss = false
      focusesOnShow = false
      hasTransparentFramebuffer = true
      position = IntVector2(50, 60)
    }

    assertFalse(window.isResizable)
    assertFalse(window.isVisible)
    assertTrue(window.isFloating)
    assertFalse(window.iconifiesOnFocusLoss)
    assertFalse(window.focusesOnShow)
    assertTrue(window.hasTransparentFramebuffer)
    assertEquals(IntVector2(50, 60), glfwGetWindowPos(window.handle))
  }

  @Test
  fun `the configuration of a window does not affect the next one`() = withNullPlatformSession { glfw ->
    glfw.createTestWindow { isResizable = false }

    assertTrue(glfw.createTestWindow().isResizable)
  }

  @Test
  fun `a window with an invalid size is refused by GLFW`() = withNullPlatformSession { glfw ->
    assertFailsWith<InvalidValueGlfwException> { glfw.createWindowWithoutContext(IntVector2(0, 0), "empty") }
  }
}
