package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_DISCONNECTED
import io.github.kotlinopenfoundation.glfw.cinterop.glfwSetMonitorCallback
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetWindowMonitor
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwMonitorHandle
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.invoke
import kotlin.test.*

private val FULL_SCREEN_SIZE = IntVector2(1920, 1080)

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwFullScreenTest {

  @Test
  fun `a window is not in full screen by default`() = withNullPlatformWindow { _, window ->
    assertNull(window.fullScreenMonitor)
  }

  @Test
  fun `a window enters full screen in the current video mode`() = withNullPlatformWindow { glfw, window ->
    val monitor = glfw.monitors.single()

    window.enterFullScreen(monitor)

    assertSame(monitor, window.fullScreenMonitor)
    assertEquals(FULL_SCREEN_SIZE, window.size)
  }

  /** The Null platform has only one video mode, so this does not show that the closest one is selected. */
  @Test
  fun `a window enters full screen with an unsupported video mode`() = withNullPlatformWindow { glfw, window ->
    val monitor = glfw.monitors.single()

    window.enterFullScreen(monitor, IntVector2(1600, 900), refreshRate = 75)

    assertSame(monitor, window.fullScreenMonitor)
    assertEquals(FULL_SCREEN_SIZE, window.size)
  }

  @Test
  fun `a window leaves full screen to the given size and position`() = withNullPlatformWindow { glfw, window ->
    window.enterFullScreen(glfw.monitors.single())

    window.leaveFullScreen(IntVector2(500, 400), IntVector2(30, 40))

    assertNull(window.fullScreenMonitor)
    assertEquals(IntVector2(30, 40), window.placement?.position)
    assertEquals(IntVector2(500, 400), window.size)
  }

  @Test
  fun `leaving full screen moves and resizes a window on the desktop`() = withNullPlatformWindow { _, window ->
    window.leaveFullScreen(IntVector2(500, 400), IntVector2(30, 40))

    assertEquals(IntVector2(30, 40), window.placement?.position)
    assertEquals(IntVector2(500, 400), window.size)
  }

  @Test
  fun `a window leaves full screen to the center of the monitor by default`() =
    withNullPlatformWindow { glfw, window ->
      window.enterFullScreen(glfw.monitors.single())

      window.leaveFullScreen(IntVector2(500, 400))

      assertNull(window.fullScreenMonitor)
      assertEquals(IntVector2(500, 400), window.size)
      assertEquals(IntVector2(710, 340), window.placement?.position)
    }

  @Test
  fun `the title bar of a window larger than the monitor stays on it`() = withNullPlatformWindow { glfw, window ->
    window.enterFullScreen(glfw.monitors.single())

    window.leaveFullScreen(IntVector2(2000, 1200))

    val frame = window.frameSize
    assertTrue(frame.top > 0)
    assertEquals(IntVector2(frame.left, frame.top), window.placement?.position)
  }

  @Test
  fun `a failing listener does not keep a window from moving out of full screen`() =
    withNullPlatformWindow { glfw, window ->
      window.enterFullScreen(glfw.monitors.single())
      window.sizeChanges.listen { error("expected") }

      assertFailsWith<IllegalStateException> { window.leaveFullScreen(IntVector2(500, 400)) }

      assertNull(window.fullScreenMonitor)
      assertEquals(IntVector2(710, 340), window.placement?.position)
    }

  /** As if macOS reported the disconnection while the window leaves the full screen. */
  @Test
  fun `a window leaves full screen while its monitor is disconnected`() = withNullPlatformWindow { glfw, window ->
    val monitor = glfw.monitors.single()
    val handle = monitor.handle.nativePointer
    window.enterFullScreen(monitor)
    window.sizeChanges.listen {
      glfw.invokeCallback(::glfwSetMonitorCallback) { callback -> callback(handle, GLFW_DISCONNECTED) }
    }

    window.leaveFullScreen(IntVector2(500, 400))

    assertFalse(monitor.isConnected)
    assertNull(window.fullScreenMonitor)
    assertEquals(IntVector2(500, 400), window.size)
  }

  @Test
  fun `a window on the desktop keeps its position by default`() = withNullPlatformWindow { _, window ->
    window.placement?.position = IntVector2(30, 40)

    window.leaveFullScreen(IntVector2(500, 400))

    assertEquals(IntVector2(30, 40), window.placement?.position)
    assertEquals(IntVector2(500, 400), window.size)
  }

  @Test
  fun `a window is created in full screen in the current video mode`() = withNullPlatformSession { glfw ->
    val monitor = glfw.monitors.single()

    val window = glfw.createTestWindow { fullScreenMonitor = monitor }

    assertSame(monitor, window.fullScreenMonitor)
    assertEquals(FULL_SCREEN_SIZE, window.size)
  }

  /** The Null platform has only one video mode, so this does not show that the closest one is selected. */
  @Test
  fun `a window is created in full screen with an unsupported video mode`() = withNullPlatformSession { glfw ->
    val monitor = glfw.monitors.single()

    val window = glfw.createTestWindow {
      fullScreenMonitor = monitor
      fullScreenVideoMode = GlfwRequestedVideoMode(IntVector2(1600, 900), refreshRate = 75)
    }

    assertSame(monitor, window.fullScreenMonitor)
    assertEquals(FULL_SCREEN_SIZE, window.size)
  }

  @Test
  fun `a video mode without a monitor has no effect`() = withNullPlatformSession { glfw ->
    val window = glfw.createTestWindow { fullScreenVideoMode = GlfwRequestedVideoMode(IntVector2(1600, 900)) }

    assertNull(window.fullScreenMonitor)
    assertEquals(IntVector2(320, 240), window.size)
  }

  @Test
  fun `the current video mode is requested with its size and refresh rate`() = withNullPlatformSession { glfw ->
    val monitor = glfw.monitors.single()

    val videoMode = currentVideoMode(monitor.handle)

    assertEquals(GlfwRequestedVideoMode(FULL_SCREEN_SIZE, monitor.videoMode.refreshRate), videoMode)
  }

  @Test
  fun `an invalid video mode or size is refused`() = withNullPlatformWindow { glfw, window ->
    val monitor = glfw.monitors.single()

    assertFailsWith<IllegalArgumentException> { window.enterFullScreen(monitor, IntVector2(0, 900)) }
    assertFailsWith<IllegalArgumentException> { window.enterFullScreen(monitor, IntVector2(1600, -1)) }
    assertFailsWith<IllegalArgumentException> { window.enterFullScreen(monitor, FULL_SCREEN_SIZE, refreshRate = -1) }
    assertFailsWith<IllegalArgumentException> { GlfwRequestedVideoMode(IntVector2(0, 900)) }
    assertFailsWith<IllegalArgumentException> { GlfwRequestedVideoMode(FULL_SCREEN_SIZE, refreshRate = -1) }
    assertFailsWith<IllegalArgumentException> { window.leaveFullScreen(IntVector2(500, 0)) }
    assertFailsWith<IllegalArgumentException> { window.leaveFullScreen(IntVector2(-1, 400)) }

    assertNull(window.fullScreenMonitor)
  }

  @Test
  fun `a disconnected monitor is refused for full screen`() = withNullPlatformWindow { glfw, window ->
    val monitor = glfw.monitors.single()
    val handle = monitor.handle.nativePointer
    glfw.invokeCallback(::glfwSetMonitorCallback) { callback -> callback(handle, GLFW_DISCONNECTED) }

    assertFailsWith<IllegalStateException> { window.enterFullScreen(monitor) }
    assertFailsWith<IllegalStateException> { window.enterFullScreen(monitor, FULL_SCREEN_SIZE) }
    assertFailsWith<IllegalStateException> { glfw.createTestWindow { fullScreenMonitor = monitor } }

    assertNull(window.fullScreenMonitor)
    assertEquals(setOf<GlfwWindow>(window), glfw.openWindows)
  }

  /** As if a window listener entered full screen again after GLFW took the window out of it. */
  @Test
  fun `a window on a disconnected monitor leaves full screen before the listeners run`() =
    withNullPlatformWindow { glfw, window ->
      val monitor = glfw.monitors.single()
      val handle = monitor.handle.nativePointer
      window.enterFullScreen(monitor)
      var monitorInListener: GlfwMonitor? = monitor
      glfw.monitorEvents.listen { monitorInListener = window.fullScreenMonitor }

      glfw.invokeCallback(::glfwSetMonitorCallback) { callback -> callback(handle, GLFW_DISCONNECTED) }

      assertNull(monitorInListener)
      assertNull(window.fullScreenMonitor)
      assertEquals(FULL_SCREEN_SIZE, window.size)
      val frame = window.frameSize
      assertEquals(IntVector2(frame.left, frame.top), window.placement?.position)
    }

  @Test
  fun `a window listener gets the disconnected monitor of another window`() = withNullPlatformSession { glfw ->
    val monitor = glfw.monitors.single()
    val handle = monitor.handle.nativePointer
    val (first, second) = List(2) { glfw.createTestWindow { fullScreenMonitor = monitor } }
    var monitorInListener: GlfwMonitor? = null
    first.placement?.moves?.listen { monitorInListener = second.fullScreenMonitor }

    glfw.invokeCallback(::glfwSetMonitorCallback) { callback -> callback(handle, GLFW_DISCONNECTED) }

    assertSame(monitor, monitorInListener)
    assertNotSame(monitor, glfw.monitors.single())
  }

  /** As if a window listener entered full screen again and then closed the window. */
  @Test
  fun `a window closed before the disconnection leaves the monitor too`() = withNullPlatformWindow { glfw, window ->
    val monitor = glfw.monitors.single()
    val handle = monitor.handle.nativePointer
    val windowHandle = window.handle
    window.enterFullScreen(monitor)
    var monitorAfterCallback: GlfwMonitorHandle? = monitor.handle

    glfw.invokeCallback(::glfwSetMonitorCallback) { callback ->
      window.close()
      callback(handle, GLFW_DISCONNECTED)
      monitorAfterCallback = glfwGetWindowMonitor(windowHandle)
    }

    assertNull(monitorAfterCallback)
    assertEquals(emptySet(), glfw.existingWindows)
  }

  @Test
  fun `a hidden window is shown in full screen`() = withNullPlatformSession { glfw ->
    val window = glfw.createTestWindow { isVisible = false }

    window.enterFullScreen(glfw.monitors.single())

    assertTrue(window.isVisible)
  }

  @Test
  fun `only macOS and Wayland do not show a hidden window in full screen themselves`() {
    assertEquals(
      setOf(GlfwPlatform.Cocoa, GlfwPlatform.Wayland),
      GlfwPlatform.entries.filterNot { it.showsWindowInFullScreen }.toSet()
    )
  }

  /** GLFW destroys closed windows only after the callback, so they must not use the freed monitor either. */
  @Test
  fun `windows closed by a listener leave a disconnected monitor too`() = withNullPlatformSession { glfw ->
    val monitor = glfw.monitors.single()
    val handle = monitor.handle.nativePointer
    val windows = List(2) { glfw.createTestWindow { fullScreenMonitor = monitor } }
    val windowHandles = windows.map { it.handle }
    windows.forEach { window -> window.placement?.moves?.listen { windows.forEach(GlfwWindow::close) } }
    var monitorHandlesInListener: List<GlfwMonitorHandle?>? = null
    glfw.monitorEvents.listen { monitorHandlesInListener = windowHandles.map(::glfwGetWindowMonitor) }

    glfw.invokeCallback(::glfwSetMonitorCallback) { callback -> callback(handle, GLFW_DISCONNECTED) }

    assertTrue(windows.all(GlfwWindow::isClosed))
    assertEquals(listOf(null, null), monitorHandlesInListener)
  }

  @Test
  fun `a closed window cannot enter or leave full screen`() = withNullPlatformWindow { glfw, window ->
    window.close()

    assertFailsWith<IllegalStateException> { window.enterFullScreen(glfw.monitors.single()) }
    assertFailsWith<IllegalStateException> { window.leaveFullScreen(IntVector2(500, 400)) }
    assertFailsWith<IllegalStateException> { window.fullScreenMonitor }
  }
}
