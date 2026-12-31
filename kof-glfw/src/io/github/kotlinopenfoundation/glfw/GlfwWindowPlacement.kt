package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetWindowPos
import io.github.kotlinopenfoundation.glfw.wrapper.glfwSetWindowPos
import io.github.kotlinopenfoundation.glfw.wrapper.glfwSetWindowPosCallback

/** The placement of a window on the desktop, see [GlfwWindow.placement]. */
class GlfwWindowPlacement internal constructor(private val window: GlfwWindow) {

  /**
   * The position of the upper-left corner of the content area in screen coordinates.
   * Setting it has no effect on a full-screen window.
   */
  var position: IntVector2
    get() = window.run("GlfwWindowPlacement.position", ::glfwGetWindowPos)
    set(value) = window.run("GlfwWindowPlacement.position") { glfwSetWindowPos(it, value) }

  /** The new [position] after the window was moved. */
  val moves: GlfwEventSource<IntVector2> = window.eventSource("GlfwWindowPlacement.moves") { handle, emit ->
    glfwSetWindowPosCallback(handle) { _, x, y -> emit(IntVector2(x, y)) }
  }
}

/** Whether applications can read and change the position of their windows. GLFW has no query for it. */
internal val GlfwPlatform.supportsWindowPlacement: Boolean
  get() = this != GlfwPlatform.Wayland
