package io.github.kotlinopenfoundation.glfw.samples

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.Glfw
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKey
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKeyAction
import kotlin.text.unicode.ExperimentalUnicodeApi
import kotlin.text.unicode.appendCodePoint
import kotlin.text.unicode.toCodePoint

/**
 * Prints the input of a window, and the monitors and joysticks that are connected or disconnected.
 * The window closes with Escape, or with its close button if no text was entered.
 */
@OptIn(ExperimentalUnicodeApi::class)
internal fun runInputSample() = Glfw.initialize().use { glfw ->
  val window = glfw.createWindow(IntVector2(800, 600), "Input")
  val text = StringBuilder()

  window.keyEvents.listen { event ->
    println("${event.action} ${glfw.keyName(event.key) ?: event.key}")
    if (event.key == GlfwKey.Escape && event.action == GlfwKeyAction.Press) window.shouldClose = true
  }
  window.textInput.listen { codePoint ->
    text.appendCodePoint(codePoint.toInt().toCodePoint())
    println("Text: $text")
  }
  window.mouseButtonEvents.listen { event -> println("${event.action} ${event.button} at ${window.cursorPosition}") }
  window.scrolls.listen { offset -> println("Scrolled by $offset") }
  window.fileDrops.listen { paths -> println("Dropped $paths") }
  glfw.monitorEvents.listen { event -> println("${event.connection} ${event.monitor.name}") }
  glfw.connectedJoysticks.forEach { joystick -> println("Found ${joystick.id}: ${joystick.name}") }
  glfw.joystickEvents.listen { event -> println("${event.connection} ${event.joystick.id}") }
  window.closeRequests.listen {
    if (text.isNotEmpty()) {
      println("Not closed, as text was entered; press Escape")
      window.shouldClose = false
    }
  }

  // Wayland shows a window only after its first frame, and resizes it only with a new one
  window.context.makeCurrent()
  window.refreshRequests.listen { window.context.swapBuffers() }
  window.context.swapBuffers()

  while (!window.shouldClose) glfw.waitEvents()
}
