package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.glfwSetWindowSizeCallback
import kotlin.test.*

/** Uses the size changes of a window as an example, as the Null platform sends them while the size is set. */
class GlfwEventSourceTest {

  private val received = mutableListOf<String>()

  @Test
  fun `all listeners get an event in the order of their registration`() = withNullPlatformWindow { _, window ->
    window.sizeChanges.listen { received += "first $it" }
    window.sizeChanges.listen { received += "second $it" }

    window.size = IntVector2(400, 300)

    assertEquals(listOf("first ${IntVector2(400, 300)}", "second ${IntVector2(400, 300)}"), received)
  }

  @Test
  fun `a closed registration gets no more events`() = withNullPlatformWindow { _, window ->
    val registration = window.sizeChanges.listen { received += "closed" }
    window.sizeChanges.listen { received += "open" }

    registration.close()
    registration.close()
    window.size = IntVector2(400, 300)

    assertEquals(listOf("open"), received)
  }

  @Test
  fun `the same listener added twice is removed separately`() = withNullPlatformWindow { _, window ->
    val listener = { _: IntVector2 -> received += "event" }
    window.sizeChanges.listen(listener)
    window.sizeChanges.listen(listener).close()

    window.size = IntVector2(400, 300)

    assertEquals(listOf("event"), received)
  }

  @Test
  fun `a listener added by a listener gets the next event`() = withNullPlatformWindow { _, window ->
    window.sizeChanges.listen { outer ->
      received += "outer ${outer.x}"
      if (outer.x == 400) window.sizeChanges.listen { received += "added ${it.x}" }
    }

    window.size = IntVector2(400, 300)
    window.size = IntVector2(500, 300)

    assertEquals(listOf("outer 400", "outer 500", "added 500"), received)
  }

  @Test
  fun `a listener can close its own registration`() = withNullPlatformWindow { _, window ->
    lateinit var registration: AutoCloseable
    registration = window.sizeChanges.listen {
      received += "once"
      registration.close()
    }
    window.sizeChanges.listen { received += "always" }

    window.size = IntVector2(400, 300)
    window.size = IntVector2(500, 300)

    assertEquals(listOf("once", "always", "always"), received)
  }

  @Test
  fun `a registration closed by a listener before it still gets the current event`() =
    withNullPlatformWindow { _, window ->
      lateinit var second: AutoCloseable
      window.sizeChanges.listen { second.close() }
      second = window.sizeChanges.listen { received += "second ${it.x}" }

      window.size = IntVector2(400, 300)
      window.size = IntVector2(500, 300)

      assertEquals(listOf("second 400"), received)
    }

  @Test
  fun `an event caused by a listener is delivered before the later listeners get the current one`() =
    withNullPlatformWindow { _, window ->
      window.sizeChanges.listen { if (it.x == 400) window.size = IntVector2(500, 300) }
      window.sizeChanges.listen { received += "${it.x} of ${window.size.x}" }

      window.size = IntVector2(400, 300)

      assertEquals(listOf("500 of 500", "400 of 500"), received)
    }

  @Test
  fun `a failure during an event caused by a listener is thrown by the outermost call`() =
    withNullPlatformWindow { _, window ->
      window.requiredPlacement.moves.listen { throw NoSuchElementException("moved") }
      window.sizeChanges.listen {
        window.requiredPlacement.position = IntVector2(50, 60)
        received += "moved without a failure"
      }

      assertFailsWith<NoSuchElementException> { window.size = IntVector2(400, 300) }

      assertEquals(listOf("moved without a failure"), received)
    }

  @OptIn(GlfwNativeInterop::class)
  @Test
  fun `a callback set with the wrapper replaces the earlier and later listeners`() =
    withNullPlatformWindow { _, window ->
      window.sizeChanges.listen { received += "earlier" }
      glfwSetWindowSizeCallback(window.handle) { _, _, _ -> received += "wrapper" }
      window.sizeChanges.listen { received += "later" }

      window.size = IntVector2(400, 300)

      assertEquals(listOf("wrapper"), received)
    }

  @Test
  fun `all listeners get an event if some fail and the failures are thrown`() = withNullPlatformWindow { _, window ->
    val firstFailure = NoSuchElementException("first")
    val secondFailure = NoSuchElementException("second")
    window.sizeChanges.listen { throw firstFailure }
    window.sizeChanges.listen { throw secondFailure }
    window.sizeChanges.listen { received += "last" }

    val thrown = assertFailsWith<NoSuchElementException> { window.size = IntVector2(400, 300) }

    assertSame(firstFailure, thrown)
    assertEquals(listOf<Throwable>(secondFailure), thrown.suppressedExceptions)
    assertEquals(listOf("last"), received)
  }

  @Test
  fun `the listeners after one closing the window do not get the event`() = withNullPlatformWindow { _, window ->
    window.sizeChanges.listen { window.close() }
    window.sizeChanges.listen { received += "after closing" }

    window.size = IntVector2(400, 300)

    assertTrue(window.isClosed)
    assertEquals(emptyList(), received)
  }

  @Test
  fun `a registration can be closed after its window`() = withNullPlatformWindow { _, window ->
    val registration = window.sizeChanges.listen {}
    window.close()

    registration.close()
  }

  @Test
  fun `listening to a closed window is refused`() = withNullPlatformWindow { _, window ->
    window.close()

    val message = assertFailsWith<IllegalStateException> { window.sizeChanges.listen {} }.message.orEmpty()

    assertContains(message, "GlfwWindow.sizeChanges")
  }

  @Test
  fun `registrations cannot be changed on another thread`() = withNullPlatformWindow { _, window ->
    val registration = window.sizeChanges.listen { received += "event" }

    assertIs<IllegalStateException>(onOtherThread { registration.close() }.exceptionOrNull())
    assertIs<IllegalStateException>(onOtherThread { window.sizeChanges.listen {} }.exceptionOrNull())
    window.size = IntVector2(400, 300)

    assertEquals(listOf("event"), received)
  }

  private val GlfwWindow.requiredPlacement get() = assertNotNull(placement)

  @Test
  fun `listeners of different windows are independent`() = withNullPlatformSession { glfw ->
    val resized = glfw.createTestWindow()
    val other = glfw.createTestWindow()
    resized.sizeChanges.listen { received += "resized" }
    other.sizeChanges.listen { received += "other" }

    resized.size = IntVector2(400, 300)

    assertEquals(listOf("resized"), received)
  }
}
