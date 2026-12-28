package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwContextCreationApi
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NotInitializedGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowFrameSize
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import io.github.kotlinopenfoundation.geometry.FloatVector2
import io.github.kotlinopenfoundation.geometry.IntVector2
import kotlinx.cinterop.ExperimentalForeignApi
import kotlin.test.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

class GlfwWindowTest {

  @Test
  fun `the window title can be changed`() = withHiddenWindow { window ->
    glfwSetWindowTitle(window, "changed title")

    assertEquals("changed title", glfwGetWindowTitle(window))
  }

  @Test
  fun `window attributes report the creation hints`() = withHiddenWindow { window ->
    assertFalse(glfwGetWindowAttrib(window, GlfwWindowAttribute.Visible))
    assertEquals(GlfwClientApi.NoApi, glfwGetWindowAttrib(window, GlfwWindowAttribute.ClientApi))
  }

  @Test
  fun `a settable window attribute can be changed after creation`() = withHiddenWindow { window ->
    glfwSetWindowAttrib(window, GlfwWindowAttribute.Decorated, false)

    assertFalse(glfwGetWindowAttrib(window, GlfwWindowAttribute.Decorated))
  }

  @Test
  fun `position hints set to null let the platform place the window`() = withHiddenWindow(
    setHints = {
      glfwWindowHint(GlfwWindowHint.PositionX, null)
      glfwWindowHint(GlfwWindowHint.PositionY, null)
    }
  ) { window ->
    assertNotEquals(IntVector2(-1, -1), glfwGetWindowPos(window))
  }

  @Test
  fun `context hints set to null create an OpenGL context`() = withHiddenWindow(
    setHints = {
      glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.OpenGL)
      glfwWindowHint(GlfwWindowHint.OpenGLProfile, null)
      glfwWindowHint(GlfwWindowHint.ContextRobustness, null)
      glfwWindowHint(GlfwWindowHint.ContextReleaseBehavior, null)
    }
  ) { window ->
    assertEquals(GlfwClientApi.OpenGL, glfwGetWindowAttrib(window, GlfwWindowAttribute.ClientApi))
  }

  @Test
  fun `the window user data is returned until it is cleared`() = withHiddenWindow { window ->
    glfwSetWindowUserPointer(window, "user data")
    assertEquals("user data", glfwGetWindowUserPointer(window))

    glfwSetWindowUserPointer(window, null)

    assertNull(glfwGetWindowUserPointer(window))
  }

  @Test
  fun `the window user data is forgotten when the window is destroyed`() = withGlfw {
    glfwWindowHint(GlfwWindowHint.Visible, false)
    glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.NoApi)
    val window = glfwCreateWindow(IntVector2(320, 240), "destroyed window")
    glfwSetWindowUserPointer(window, "user data")

    glfwDestroyWindow(window)

    assertNull(glfwGetWindowUserPointer(window))
  }

  @Test
  fun `the window user data is forgotten when GLFW is terminated`() {
    val window = withGlfwReturning {
      glfwWindowHint(GlfwWindowHint.Visible, false)
      glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.NoApi)
      glfwCreateWindow(IntVector2(320, 240), "window destroyed by termination").also {
        glfwSetWindowUserPointer(it, "user data")
      }
    }

    withGlfw { assertNull(glfwGetWindowUserPointer(window)) }
  }

  @Test
  fun `setting the window user data before initialization throws NotInitializedGlfwException`() {
    val window = windowDestroyedByTermination()

    assertFailsWith<NotInitializedGlfwException> { glfwSetWindowUserPointer(window, "user data") }
  }

  @Test
  fun `reading the window user data before initialization throws NotInitializedGlfwException`() {
    val window = windowDestroyedByTermination()

    assertFailsWith<NotInitializedGlfwException> { glfwGetWindowUserPointer(window) }
  }

  @Test
  fun `an aspect ratio with only one component is rejected`() = withHiddenWindow { window ->
    assertFailsWith<IllegalArgumentException> { glfwSetWindowAspectRatio(window, 16, null) }
  }

  @Test
  fun `a window without a context has no context creation API`() = withHiddenWindow { window ->
    assertNull(glfwGetWindowAttrib(window, GlfwWindowAttribute.ContextCreationApi))
  }

  @Test
  fun `a window with a context reports its context creation API`() = withHiddenWindow(
    setHints = {
      glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.OpenGL)
      glfwWindowHint(GlfwWindowHint.ContextCreationApi, GlfwContextCreationApi.Native)
    }
  ) { window ->
    assertEquals(GlfwContextCreationApi.Native, glfwGetWindowAttrib(window, GlfwWindowAttribute.ContextCreationApi))
  }

  @Test
  fun `a window narrower than its new minimum width is resized to it`() = withNullPlatformWindow { window ->
    glfwSetWindowSizeLimits(window, minWidth = 500)

    assertEquals(500, glfwGetWindowSize(window).x)
  }

  @Test
  fun `a window set to a monitor is full screen on it`() = withNullPlatformWindow { window ->
    val monitor = glfwGetPrimaryMonitor()

    glfwSetWindowMonitor(window, monitor, IntVector2(0, 0), IntVector2(640, 480))

    assertNotNull(monitor)
    assertEquals(monitor, glfwGetWindowMonitor(window))
  }

  @Test
  fun `a full screen window can be made windowed again`() = withNullPlatformWindow { window ->
    glfwSetWindowMonitor(window, glfwGetPrimaryMonitor(), IntVector2(0, 0), IntVector2(640, 480))

    glfwSetWindowMonitor(window, null, IntVector2(50, 60), IntVector2(400, 300))

    assertNull(glfwGetWindowMonitor(window))
    assertEquals(IntVector2(50, 60), glfwGetWindowPos(window))
    assertEquals(IntVector2(400, 300), glfwGetWindowSize(window))
  }

  @Test
  fun `a posted empty event ends waiting for events`() = withHiddenWindow {
    glfwPostEmptyEvent()

    val waitingTime = measureTime { glfwWaitEventsTimeout(30.seconds) }

    assertTrue(waitingTime < 30.seconds)
  }

  @Test
  fun `polling events before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwPollEvents() }
  }

  @Test
  fun `waiting for events before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwWaitEvents() }
  }

  @Test
  fun `waiting for events accepts a zero timeout`() = withHiddenWindow {
    glfwWaitEventsTimeout(Duration.ZERO)
  }

  @Test
  fun `a window should close once its close flag is set`() = withNullPlatformWindow { window ->
    assertFalse(glfwWindowShouldClose(window))

    glfwSetWindowShouldClose(window, true)

    assertTrue(glfwWindowShouldClose(window))
  }

  @Test
  fun `the framebuffer of an unscaled window has the size of the window`() = withNullPlatformWindow { window ->
    assertEquals(FloatVector2(1f, 1f), glfwGetWindowContentScale(window))
    assertEquals(glfwGetWindowSize(window), glfwGetFramebufferSize(window))
  }

  @Test
  fun `the frame size is reported per edge`() = withNullPlatformWindow { window ->
    // fixed frame of decorated windows on the GLFW Null platform
    assertEquals(GlfwWindowFrameSize(left = 1, top = 10, right = 1, bottom = 1), glfwGetWindowFrameSize(window))
  }

  @Test
  fun `the window opacity can be changed`() = withNullPlatformWindow { window ->
    glfwSetWindowOpacity(window, 0.5f)

    assertEquals(0.5f, glfwGetWindowOpacity(window))
  }

  @Test
  fun `a shown window can be hidden`() = withNullPlatformWindow { window ->
    glfwShowWindow(window)

    glfwHideWindow(window)

    assertFalse(glfwGetWindowAttrib(window, GlfwWindowAttribute.Visible))
  }

  @Test
  fun `an iconified window can be restored`() = withNullPlatformWindow { window ->
    glfwIconifyWindow(window)

    glfwRestoreWindow(window)

    assertFalse(glfwGetWindowAttrib(window, GlfwWindowAttribute.Iconified))
  }

  @Test
  fun `requesting attention before initialization throws NotInitializedGlfwException`() {
    val window = windowDestroyedByTermination()

    assertFailsWith<NotInitializedGlfwException> { glfwRequestWindowAttention(window) }
  }

  @OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
  @Test
  fun `the native pointer of a window can be passed to GLFW directly`() = withNullPlatformWindow { window ->
    io.github.kotlinopenfoundation.glfw.cinterop.glfwSetWindowTitle(window.nativePointer, "native title")

    assertEquals("native title", glfwGetWindowTitle(window))
  }

  private fun windowDestroyedByTermination(): GlfwWindowHandle = withNullPlatformReturning {
    glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.NoApi)
    glfwCreateWindow(IntVector2(320, 240), "window destroyed by termination")
  }
}
