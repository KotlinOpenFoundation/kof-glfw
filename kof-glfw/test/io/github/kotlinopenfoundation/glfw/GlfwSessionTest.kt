package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.glfwInit
import io.github.kotlinopenfoundation.glfw.wrapper.glfwTerminate
import kotlin.test.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class GlfwSessionTest {

  @Test
  fun `a session uses the configured platform`() = withNullPlatformSession { glfw ->
    assertEquals(GlfwPlatform.Null, glfw.platform)
  }

  @Test
  fun `the platform of an earlier session is not kept`() {
    withNullPlatformSession {}

    Glfw.initialize().use { glfw -> assertNotEquals(GlfwPlatform.Null, glfw.platform) }
  }

  @Test
  fun `a second session is refused and leaves the first one usable`() = withNullPlatformSession { glfw ->
    assertFailsWith<IllegalStateException> { Glfw.initialize() }

    assertEquals(GlfwPlatform.Null, glfw.platform)
  }

  @Test
  fun `a session is refused if GLFW was initialized with the wrapper`() {
    glfwInit()
    try {
      assertFailsWith<IllegalStateException> { Glfw.initialize() }
    } finally {
      glfwTerminate()
    }
  }

  @Test
  fun `closing a session closes its windows`() {
    val glfw = Glfw.initialize { platform = GlfwPlatform.Null }
    val window = glfw.createTestWindow()

    glfw.close()

    assertTrue(glfw.isClosed)
    assertTrue(window.isClosed)
  }

  @Test
  fun `closing a session or its windows again has no effect`() {
    val glfw = Glfw.initialize { platform = GlfwPlatform.Null }
    val window = glfw.createTestWindow()
    glfw.close()

    window.close()
    glfw.close()

    assertTrue(glfw.isClosed)
  }

  @Test
  fun `a closed session cannot be used`() {
    val glfw = Glfw.initialize { platform = GlfwPlatform.Null }
    glfw.close()

    assertFailsWith<IllegalStateException> { glfw.platform }
    assertFailsWith<IllegalStateException> { glfw.pollEvents() }
    assertFailsWith<IllegalStateException> { glfw.postEmptyEvent() }
    assertFailsWith<IllegalStateException> { glfw.createTestWindow() }
  }

  @Test
  fun `a closed session does not affect the next one`() {
    val closed = Glfw.initialize { platform = GlfwPlatform.Null }
    closed.close()

    withNullPlatformSession { glfw ->
      closed.close()

      assertEquals(GlfwPlatform.Null, glfw.platform)
    }
  }

  @Test
  fun `waiting for events ends after the timeout`() = withNullPlatformSession { glfw ->
    glfw.waitEvents(1.milliseconds)
  }

  @Test
  fun `an empty event posted on another thread ends waiting for events`() = Glfw.initialize().use { glfw ->
    onOtherThread { glfw.postEmptyEvent() }.getOrThrow()

    glfw.waitEvents()
  }

  @Test
  fun `an invalid timeout is refused`() = withNullPlatformSession { glfw ->
    assertFailsWith<IllegalArgumentException> { glfw.waitEvents((-1).minutes) }
    assertFailsWith<IllegalArgumentException> { glfw.waitEvents(Duration.INFINITE) }
  }

  @Test
  fun `a session cannot be used or closed on another thread`() = withNullPlatformSession { glfw ->
    assertIs<IllegalStateException>(onOtherThread { glfw.pollEvents() }.exceptionOrNull())
    assertIs<IllegalStateException>(onOtherThread { glfw.close() }.exceptionOrNull())
    assertFalse(glfw.isClosed)
  }

  @Test
  fun `the platform can be queried on another thread`() = withNullPlatformSession { glfw ->
    assertEquals(GlfwPlatform.Null, onOtherThread { glfw.platform }.getOrThrow())
  }
}
