package io.github.kotlinopenfoundation.glfw.samples

import io.github.kotlinopenfoundation.geometry.Bounds
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.Glfw
import io.github.kotlinopenfoundation.glfw.GlfwWindow

/** Switches [window] to full screen on the primary monitor, and back to where it was, which GLFW does not remember. */
internal class FullScreenSwitch(private val glfw: Glfw, private val window: GlfwWindow) {

  private var desktopBounds = currentBounds()

  fun toggle() {
    if (window.fullScreenMonitor != null) {
      window.leaveFullScreen(desktopBounds)
      return
    }

    val monitor = glfw.primaryMonitor ?: return
    desktopBounds = currentBounds()
    window.enterFullScreen(monitor)
  }

  private fun currentBounds(): Bounds {
    // Wayland has no window positions and ignores this one
    val position = window.placement?.position ?: IntVector2(0, 0)
    val size = window.size
    return Bounds(position.x, position.y, size.x, size.y)
  }
}
