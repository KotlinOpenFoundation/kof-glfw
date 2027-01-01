package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.getenv
import kotlin.test.*
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** Runs only with an X server, which CI has. */
class GlfwX11FullScreenTest {

  /** GLFW cannot tell the size of the window frame then, which the Null platform always knows. */
  @Test
  fun `a window leaves full screen to the center of the monitor`() = withX11Session { glfw ->
    val monitor = glfw.monitors.first()
    val window = glfw.createTestWindow()
    val desktopSize = IntVector2(500, 400)
    window.enterFullScreen(monitor)

    window.leaveFullScreen(desktopSize)

    val mode = monitor.videoMode
    val corner = monitor.position
    val center = IntVector2(
      corner.x + (mode.width - desktopSize.x) / 2,
      corner.y + (mode.height - desktopSize.y) / 2
    )
    // a window manager moves the window later
    val start = TimeSource.Monotonic.markNow()
    while (window.placement?.position != center && start.elapsedNow() < 5.seconds) glfw.waitEvents(50.milliseconds)
    assertEquals(center, window.placement?.position)
    assertEquals(desktopSize, window.size)
    assertNull(window.fullScreenMonitor)
  }

  @OptIn(ExperimentalForeignApi::class)
  private fun withX11Session(test: (Glfw) -> Unit) {
    if (getenv("DISPLAY") == null) {
      println("Skipped, as there is no X server")
      return
    }
    Glfw.initialize { platform = GlfwPlatform.X11 }.use(test)
  }
}
