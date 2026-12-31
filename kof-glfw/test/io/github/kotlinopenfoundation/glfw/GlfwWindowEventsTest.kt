package io.github.kotlinopenfoundation.glfw

import cnames.structs.GLFWwindow
import io.github.kotlinopenfoundation.geometry.DoubleVector2
import io.github.kotlinopenfoundation.geometry.FloatVector2
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.cinterop.*
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKey
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKeyAction
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwMouseButton
import io.github.kotlinopenfoundation.glfw.wrapper.glfwNativeCall
import kotlinx.cinterop.*
import kotlin.test.*

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwWindowEventsTest {

  @Test
  fun `resizing a window sends its new sizes and a refresh request`() = withNullPlatformWindow { _, window ->
    val sizes = window.sizeChanges.record()
    val framebufferSizes = window.framebufferSizeChanges.record()
    val refreshRequests = window.refreshRequests.record()

    window.size = IntVector2(400, 300)

    assertEquals(listOf(IntVector2(400, 300)), sizes)
    assertEquals(listOf(IntVector2(400, 300)), framebufferSizes)
    assertTrue(refreshRequests.isNotEmpty())
  }

  @Test
  fun `showing and hiding a window sends focus changes`() = withNullPlatformSession { glfw ->
    val window = glfw.createTestWindow { isVisible = false }
    val focusChanges = window.focusChanges.record()

    window.show()
    window.focus()
    window.hide()

    assertEquals(listOf(true, false), focusChanges)
  }

  @Test
  fun `iconifying and maximizing a window sends the new states`() = withNullPlatformWindow { _, window ->
    val iconifyChanges = window.iconifyChanges.record()
    val maximizeChanges = window.maximizeChanges.record()

    window.iconify()
    window.restore()
    window.maximize()
    window.restore()

    assertEquals(listOf(true, false), iconifyChanges)
    assertEquals(listOf(true, false), maximizeChanges)
  }

  @Test
  fun `a content scale change sends the new scale`() = withNullPlatformWindow { glfw, window ->
    val scales = window.contentScaleChanges.record()

    glfw.invokeCallback(window, ::glfwSetWindowContentScaleCallback) { callback, handle -> callback(handle, 1.5f, 2f) }

    assertEquals(listOf(FloatVector2(1.5f, 2f)), scales)
  }

  @Test
  fun `a close request can be rejected by a listener`() = withNullPlatformWindow { glfw, window ->
    window.shouldClose = true // GLFW sets it before the callback
    window.closeRequests.listen { window.shouldClose = false }

    glfw.invokeCallback(window, ::glfwSetWindowCloseCallback) { callback, handle -> callback(handle) }

    assertFalse(window.shouldClose)
  }

  @Test
  fun `setting shouldClose sends no close request`() = withNullPlatformWindow { _, window ->
    val closeRequests = window.closeRequests.record()

    window.shouldClose = true

    assertEquals(emptyList(), closeRequests)
  }

  @Test
  fun `a window can be closed on a close request`() = withNullPlatformWindow { glfw, window ->
    window.closeRequests.listen { window.close() }

    glfw.invokeCallback(window, ::glfwSetWindowCloseCallback) { callback, handle -> callback(handle) }

    assertTrue(window.isClosed)
  }

  @Test
  fun `a key event has the key and its action and modifiers`() = withNullPlatformWindow { glfw, window ->
    val events = window.keyEvents.record()

    glfw.invokeCallback(window, ::glfwSetKeyCallback) { callback, handle ->
      callback(handle, GLFW_KEY_A, 30, GLFW_PRESS, GLFW_MOD_SHIFT)
    }

    val event = events.single()
    assertEquals(GlfwKey.A, event.key)
    assertEquals(30, event.scancode)
    assertEquals(GlfwKeyAction.Press, event.action)
    assertTrue(event.modifiers.shift)
    assertFalse(event.modifiers.control)
  }

  @Test
  fun `text input sends the code point`() = withNullPlatformWindow { glfw, window ->
    val codePoints = window.textInput.record()

    glfw.invokeCallback(window, ::glfwSetCharCallback) { callback, handle -> callback(handle, 0x1F600u) }

    assertEquals(listOf(0x1F600u), codePoints)
  }

  @Test
  fun `a mouse button event has the button and its action and modifiers`() = withNullPlatformWindow { glfw, window ->
    val events = window.mouseButtonEvents.record()

    glfw.invokeCallback(window, ::glfwSetMouseButtonCallback) { callback, handle ->
      callback(handle, GLFW_MOUSE_BUTTON_RIGHT, GLFW_RELEASE, GLFW_MOD_CONTROL)
    }

    val event = events.single()
    assertEquals(GlfwMouseButton.Right, event.button)
    assertEquals(GlfwKeyAction.Release, event.action)
    assertTrue(event.modifiers.control)
  }

  @Test
  fun `moving the cursor sends its position`() = withNullPlatformWindow { glfw, window ->
    val positions = window.cursorMoves.record()

    glfw.invokeCallback(window, ::glfwSetCursorPosCallback) { callback, handle -> callback(handle, 1.5, 2.5) }

    assertEquals(listOf(DoubleVector2(1.5, 2.5)), positions)
  }

  @Test
  fun `the cursor entering and leaving the window is sent`() = withNullPlatformWindow { glfw, window ->
    val hoverChanges = window.cursorHoverChanges.record()

    glfw.invokeCallback(window, ::glfwSetCursorEnterCallback) { callback, handle ->
      callback(handle, GLFW_TRUE)
      callback(handle, GLFW_FALSE)
    }

    assertEquals(listOf(true, false), hoverChanges)
  }

  @Test
  fun `scrolling sends the offsets`() = withNullPlatformWindow { glfw, window ->
    val offsets = window.scrolls.record()

    glfw.invokeCallback(window, ::glfwSetScrollCallback) { callback, handle -> callback(handle, 0.0, -1.0) }

    assertEquals(listOf(DoubleVector2(0.0, -1.0)), offsets)
  }

  @Test
  fun `dropping files sends their paths`() = withNullPlatformWindow { glfw, window ->
    val drops = window.fileDrops.record()

    memScoped {
      val paths = allocArrayOf(listOf("first.txt", "second.txt").map { it.cstr.ptr })
      glfw.invokeCallback(window, ::glfwSetDropCallback) { callback, handle -> callback(handle, 2, paths) }
    }

    assertEquals(listOf(listOf("first.txt", "second.txt")), drops)
  }

  private fun <T> GlfwEventSource<T>.record(): List<T> = mutableListOf<T>().also { events -> listen(events::add) }

  /**
   * Runs [invoke] with the native callback of [window], for events the Null platform does not send.
   * GLFW returns the callback only when it is replaced, so it is removed and set again with [setCallback].
   */
  private fun <C : CPointer<*>> Glfw.invokeCallback(
    window: GlfwWindow,
    setCallback: (CPointer<GLFWwindow>?, C?) -> C?,
    invoke: (callback: C, handle: CPointer<GLFWwindow>) -> Unit
  ) {
    val handle = window.handle.nativePointer
    val callback = checkNotNull(setCallback(handle, null)) { "The window has no listener for the event" }
    val _ = setCallback(handle, callback)
    calls.run("test") { glfwNativeCall { invoke(callback, handle) } }
  }
}
