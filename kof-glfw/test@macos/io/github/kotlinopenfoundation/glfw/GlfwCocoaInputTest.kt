package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwCursorMode
import io.github.kotlinopenfoundation.glfw.wrapper.exception.FeatureNotImplementedGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformErrorGlfwException
import kotlin.test.*

/** Input modes that GLFW does not support on macOS. */
class GlfwCocoaInputTest {

  @Test
  fun `a refused cursor mode does not replace the current one`() = Glfw.initialize().use { glfw ->
    val window = glfw.createTestWindow { isVisible = false }

    assertFailsWith<FeatureNotImplementedGlfwException> { window.cursorMode = GlfwCursorMode.Captured }

    assertEquals(GlfwCursorMode.Normal, window.cursorMode)
  }

  @Test
  fun `raw mouse motion cannot be enabled`() = Glfw.initialize().use { glfw ->
    val window = glfw.createTestWindow { isVisible = false }

    assertFalse(glfw.isRawMouseMotionSupported)
    assertFailsWith<PlatformErrorGlfwException> { window.usesRawMouseMotion = true }
    assertFalse(window.usesRawMouseMotion)
  }
}
