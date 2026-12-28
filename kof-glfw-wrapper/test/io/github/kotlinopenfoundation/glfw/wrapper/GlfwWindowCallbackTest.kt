package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.geometry.FloatVector2
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import kotlinx.cinterop.ExperimentalForeignApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class)
class GlfwWindowCallbackTest {

  @Test
  fun `the window size callback receives the new size`() = withNullPlatformWindow { window ->
    val sizes = mutableListOf<IntVector2>()
    glfwSetWindowSizeCallback(window) { _, width, height -> sizes += IntVector2(width, height) }

    glfwSetWindowSize(window, IntVector2(400, 300))

    assertEquals(listOf(IntVector2(400, 300)), sizes)
  }

  @Test
  fun `the framebuffer size callback receives the new size`() = withNullPlatformWindow { window ->
    val sizes = mutableListOf<IntVector2>()
    glfwSetFramebufferSizeCallback(window) { _, width, height -> sizes += IntVector2(width, height) }

    glfwSetWindowSize(window, IntVector2(400, 300))

    assertEquals(listOf(IntVector2(400, 300)), sizes)
  }

  @Test
  fun `the window position callback receives the new position`() = withNullPlatformWindow { window ->
    val positions = mutableListOf<IntVector2>()
    glfwSetWindowPosCallback(window) { _, x, y -> positions += IntVector2(x, y) }

    glfwSetWindowPos(window, IntVector2(50, 60))

    assertEquals(listOf(IntVector2(50, 60)), positions)
  }

  @Test
  fun `the iconify callback reports the iconification`() = withNullPlatformWindow { window ->
    val iconifiedStates = mutableListOf<Boolean>()
    glfwSetWindowIconifyCallback(window) { _, iconified -> iconifiedStates += iconified }

    glfwIconifyWindow(window)

    assertEquals(listOf(true), iconifiedStates)
  }

  @Test
  fun `the maximize callback reports the maximization`() = withNullPlatformWindow { window ->
    val maximizedStates = mutableListOf<Boolean>()
    glfwSetWindowMaximizeCallback(window) { _, maximized -> maximizedStates += maximized }

    glfwMaximizeWindow(window)

    assertEquals(listOf(true), maximizedStates)
  }

  @Test
  fun `the focus callback reports the focus`() = withNullPlatformWindow { window ->
    val focusedStates = mutableListOf<Boolean>()
    glfwSetWindowFocusCallback(window) { _, focused -> focusedStates += focused }

    glfwShowWindow(window)
    glfwFocusWindow(window)

    assertEquals(listOf(true), focusedStates)
  }

  @Test
  fun `the refresh callback is invoked when the window is resized`() = withNullPlatformWindow { window ->
    var refreshCount = 0
    glfwSetWindowRefreshCallback(window) { refreshCount++ }

    glfwSetWindowSize(window, IntVector2(400, 300))

    assertTrue(refreshCount > 0)
  }

  @Test
  fun `a removed callback is no longer invoked`() = withNullPlatformWindow { window ->
    val sizes = mutableListOf<IntVector2>()
    glfwSetWindowSizeCallback(window) { _, width, height -> sizes += IntVector2(width, height) }
    glfwSetWindowSizeCallback(window, null)

    glfwSetWindowSize(window, IntVector2(400, 300))

    assertEquals(emptyList(), sizes)
  }

  @Test
  fun `an exception thrown by a window callback is rethrown by the dispatching call`() = withNullPlatformWindow { window ->
    glfwSetWindowSizeCallback(window) { _, _, _ -> error("callback failure") }

    val exception = assertFailsWith<IllegalStateException> { glfwSetWindowSize(window, IntVector2(400, 300)) }

    assertEquals("callback failure", exception.message)
  }

  @Test
  fun `a wrapper call made by a callback returns its result`() = withNullPlatformWindow { window ->
    val queriedSizes = mutableListOf<IntVector2>()
    glfwSetWindowSizeCallback(window) { callbackWindow, _, _ -> queriedSizes += glfwGetWindowSize(callbackWindow) }

    glfwSetWindowSize(window, IntVector2(400, 300))

    assertEquals(listOf(IntVector2(400, 300)), queriedSizes)
  }

  @Test
  fun `the close callback receives the window to close`() = withNullPlatformWindow { window ->
    val closedWindows = mutableListOf<GlfwWindowHandle>()
    glfwSetWindowCloseCallback(window) { closedWindows += it }

    dispatchWindowCloseEvent(window.pointer)

    assertEquals(listOf(window), closedWindows)
  }

  @Test
  fun `the content scale callback receives the new scale`() = withNullPlatformWindow { window ->
    val scales = mutableListOf<FloatVector2>()
    glfwSetWindowContentScaleCallback(window) { _, xScale, yScale -> scales += FloatVector2(xScale, yScale) }

    dispatchWindowContentScaleEvent(window.pointer, 1.5f, 2f)

    assertEquals(listOf(FloatVector2(1.5f, 2f)), scales)
  }

  @Test
  fun `an exception thrown by a callback during window creation is rethrown`() = withNullPlatformWindow { window ->
    glfwShowWindow(window)
    glfwFocusWindow(window)
    glfwSetWindowFocusCallback(window) { _, _ -> error("callback failure") }
    glfwWindowHint(GlfwWindowHint.Visible, true)

    val exception = assertFailsWith<IllegalStateException> { glfwCreateWindow(IntVector2(320, 240), "focused window") }

    assertEquals("callback failure", exception.message)
  }
}
