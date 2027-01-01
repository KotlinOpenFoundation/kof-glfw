package io.github.kotlinopenfoundation.glfw.samples

import io.github.kotlinopenfoundation.glfw.Glfw
import io.github.kotlinopenfoundation.glfw.GlfwWindow

/** Switches [window] to full screen on the primary monitor, and back to where it was, which GLFW does not remember. */
internal class FullScreenSwitch(private val glfw: Glfw, private val window: GlfwWindow) {

  private var desktopSize = window.size
  private var desktopPosition = window.placement?.position

  fun toggle() {
    if (window.fullScreenMonitor != null) {
      window.leaveFullScreen(desktopSize, desktopPosition)
      return
    }

    val monitor = glfw.primaryMonitor ?: return
    desktopSize = window.size
    desktopPosition = window.placement?.position
    window.enterFullScreen(monitor)
  }
}
