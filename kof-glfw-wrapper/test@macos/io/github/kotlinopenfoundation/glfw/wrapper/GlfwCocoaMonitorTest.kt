package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_DISCONNECTED
import kotlinx.cinterop.ExperimentalForeignApi
import kotlin.test.Test
import kotlin.test.assertNotNull

@OptIn(ExperimentalForeignApi::class)
class GlfwCocoaMonitorTest {

  /** Wayland reports this error there, but CI has no compositor; on macOS, setting an icon reports the same one. */
  @Test
  fun `an unavailable feature reported before a monitor is disconnected is no failure`() = withHiddenWindow { window ->
    val monitor = assertNotNull(glfwGetPrimaryMonitor())

    glfwCall {
      io.github.kotlinopenfoundation.glfw.cinterop.glfwSetWindowIcon(window.pointer, 0, null)
      dispatchMonitorEvent(monitor.pointer, GLFW_DISCONNECTED)
    }
  }
}
