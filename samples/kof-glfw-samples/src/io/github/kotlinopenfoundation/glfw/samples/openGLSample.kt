package io.github.kotlinopenfoundation.glfw.samples

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.Glfw
import io.github.kotlinopenfoundation.glfw.GlfwContextConfiguration
import io.github.kotlinopenfoundation.glfw.GlfwContextVersion
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKey
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKeyAction
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwOpenGLProfile
import kotlinx.cinterop.ExperimentalForeignApi

/** Draws a triangle, also while the user resizes the window. F11 switches to full screen and back. */
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
internal fun runOpenGLSample() = Glfw.initialize().use { glfw ->
  val window = glfw.createWindow(
    IntVector2(800, 600),
    "OpenGL",
    GlfwContextConfiguration.OpenGL(
      version = GlfwContextVersion(3, 3),
      profile = GlfwOpenGLProfile.Core,
      isForwardCompatible = true
    )
  )
  val context = window.context
  context.makeCurrent()
  context.setSwapInterval(1)
  val renderer = TriangleRenderer(context::getProcAddress)

  fun renderFrame() {
    renderer.render(window.framebufferSize)
    context.swapBuffers()
  }

  // Windows and macOS block pollEvents() while the user resizes the window
  window.refreshRequests.listen { renderFrame() }

  val fullScreenSwitch = FullScreenSwitch(glfw, window)
  var isSwitchRequested = false
  window.keyEvents.listen { event ->
    if (event.key == GlfwKey.F11 && event.action == GlfwKeyAction.Press) isSwitchRequested = true
  }

  while (!window.shouldClose) {
    renderFrame()
    glfw.pollEvents()

    // not in the listener, as macOS processes the next key press while switching
    if (isSwitchRequested) {
      isSwitchRequested = false
      fullScreenSwitch.toggle()
    }
  }
}
