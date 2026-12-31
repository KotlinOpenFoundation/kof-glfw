package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.*
import kotlin.test.*

/** User data of a window, which the wrapper forgets when it destroys the window. */
private const val NOT_DESTROYED = "not destroyed"

@OptIn(GlfwNativeInterop::class)
class GlfwWindowClosingTest {

  @Test
  fun `a closed window cannot be used`() = withNullPlatformWindow { _, window ->
    window.close()

    assertTrue(window.isClosed)
    assertFailsWith<IllegalStateException> { window.size }
    assertFailsWith<IllegalStateException> { window.handle }
    assertFailsWith<IllegalStateException> { window.shouldClose = false }
  }

  @Test
  fun `the error for a closed window contains the used property and the title`() = withNullPlatformSession { glfw ->
    val window = glfw.createTestWindow(title = "Settings")
    window.close()

    val message = assertFailsWith<IllegalStateException> { window.size }.message.orEmpty()

    assertContains(message, "GlfwWindow.size")
    assertContains(message, "Settings")
  }

  @Test
  fun `a closed window should close so that render loops end`() = withNullPlatformWindow { _, window ->
    assertFalse(window.shouldClose)

    window.close()

    assertTrue(window.shouldClose)
  }

  @Test
  fun `closing a window leaves the other windows usable`() = withNullPlatformSession { glfw ->
    val closed = glfw.createTestWindow()
    val open = glfw.createTestWindow()

    closed.close()

    assertEquals(IntVector2(320, 240), open.size)
  }

  @Test
  fun `a window closed in a callback is destroyed after the call returned`() = withNullPlatformWindow { _, window ->
    val handle = window.handle
    glfwSetWindowUserPointer(handle, NOT_DESTROYED)
    var userDataAfterClosing: Any? = null
    glfwSetWindowSizeCallback(handle) { _, _, _ ->
      window.close()
      userDataAfterClosing = glfwGetWindowUserPointer(handle)
    }

    window.size = IntVector2(400, 300)

    assertTrue(window.isClosed)
    assertEquals(NOT_DESTROYED, userDataAfterClosing)
    assertNull(glfwGetWindowUserPointer(handle))
  }

  @Test
  fun `the callback of a window can close another window`() = withNullPlatformSession { glfw ->
    val main = glfw.createTestWindow()
    val dialog = glfw.createTestWindow()
    glfwSetWindowSizeCallback(main.handle) { _, _, _ -> dialog.close() }

    main.size = IntVector2(400, 300)

    assertTrue(dialog.isClosed)
    assertEquals(IntVector2(400, 300), main.size)
  }

  @Test
  fun `a window closed by a failing callback is destroyed and the failure is thrown`() =
    withNullPlatformWindow { _, window ->
      val handle = window.handle
      glfwSetWindowUserPointer(handle, NOT_DESTROYED)
      glfwSetWindowSizeCallback(handle) { _, _, _ ->
        window.close()
        throw NoSuchElementException("callback")
      }

      assertFailsWith<NoSuchElementException> { window.size = IntVector2(400, 300) }

      assertTrue(window.isClosed)
      assertNull(glfwGetWindowUserPointer(handle))
    }

  @Test
  fun `a session cannot be closed in a callback`() = withNullPlatformWindow { glfw, window ->
    glfwSetWindowSizeCallback(window.handle) { _, _, _ -> glfw.close() }

    assertFailsWith<IllegalStateException> { window.size = IntVector2(400, 300) }

    assertFalse(glfw.isClosed)
  }

  @Test
  fun `events cannot be processed in a callback`() = withNullPlatformWindow { glfw, window ->
    glfwSetWindowSizeCallback(window.handle) { _, _, _ -> glfw.pollEvents() }

    assertFailsWith<IllegalStateException> { window.size = IntVector2(400, 300) }
  }

  @Test
  fun `a window cannot be used or closed on another thread`() = withNullPlatformWindow { _, window ->
    assertIs<IllegalStateException>(onOtherThread { window.size }.exceptionOrNull())
    assertIs<IllegalStateException>(onOtherThread { window.close() }.exceptionOrNull())
    assertFalse(window.isClosed)
  }

  @Test
  fun `another thread can request to close a window`() = withNullPlatformWindow { _, window ->
    onOtherThread { window.shouldClose = true }.getOrThrow()

    assertTrue(window.shouldClose)
    assertFalse(window.isClosed)
  }
}
