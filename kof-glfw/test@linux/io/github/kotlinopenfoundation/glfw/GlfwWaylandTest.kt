package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKey
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwWaylandLibDecor
import io.github.kotlinopenfoundation.glfw.wrapper.glfwMakeContextCurrent
import io.github.kotlinopenfoundation.glfw.wrapper.glfwSwapBuffers
import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.getenv
import kotlin.test.*
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** Runs only with a Wayland compositor, which CI does not have. */
class GlfwWaylandTest {

  @Test
  fun `keys have no name before the keyboard layout is known`() = withWaylandSession { glfw ->
    assertNull(glfw.keyName(GlfwKey.A))
  }

  /** The compositor has to give new windows the input focus. */
  @OptIn(GlfwNativeInterop::class)
  @Test
  fun `the name of any key can be queried once a window has the focus`() = withWaylandSession { glfw ->
    val window = glfw.createWindow(IntVector2(320, 240), "kof-glfw test")
    // a window appears with its first frame
    glfwMakeContextCurrent(window.handle)
    glfwSwapBuffers(window.handle)
    val start = TimeSource.Monotonic.markNow()
    while (!window.isFocused && start.elapsedNow() < 5.seconds) glfw.waitEvents(50.milliseconds)
    assertTrue(window.isFocused, "The window did not get the focus")

    val namesByKey = GlfwKey.entries.associateWith(glfw::keyName)

    assertEquals("a", namesByKey[GlfwKey.A])
    assertNull(namesByKey[GlfwKey.Enter])
  }

  @Test
  fun `windows have no placement`() = withWaylandSession { glfw ->
    assertNull(glfw.createTestWindow().placement)
  }

  @OptIn(ExperimentalForeignApi::class)
  private fun withWaylandSession(test: (Glfw) -> Unit) {
    if (getenv("WAYLAND_DISPLAY") == null) {
      println("Skipped, as there is no Wayland compositor")
      return
    }
    // libdecor would receive the keyboard layout during the initialization already
    Glfw.initialize {
      platform = GlfwPlatform.Wayland
      waylandLibDecor = GlfwWaylandLibDecor.Disable
    }.use(test)
  }
}
