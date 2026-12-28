package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NoCurrentContextGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NoWindowContextGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import kotlinx.cinterop.ExperimentalForeignApi
import kotlin.test.*

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwContextTest {

  @Test
  fun `the window whose context was made current is returned as current`() = withCurrentContext { window ->
    assertEquals(window, glfwGetCurrentContext())
  }

  @Test
  fun `no window is current after the context was detached`() = withCurrentContext {
    glfwMakeContextCurrent(null)

    assertNull(glfwGetCurrentContext())
  }

  @Test
  fun `the buffers of a window with a context can be swapped`() = withCurrentContext { window ->
    glfwSwapInterval(0)

    glfwSwapBuffers(window)
  }

  @Test
  fun `the address of an OpenGL function is returned`() = withCurrentContext {
    assertNotNull(glfwGetProcAddress("glGetString"))
  }

  @Test
  fun `an unknown extension is not supported`() = withCurrentContext {
    assertFalse(glfwExtensionSupported("GL_KOF_unknown_extension"))
  }

  @Test
  fun `making a window without a context current throws NoWindowContextGlfwException`() = withNullPlatformWindow { window ->
    assertFailsWith<NoWindowContextGlfwException> { glfwMakeContextCurrent(window) }
  }

  @Test
  fun `swapping the buffers of a window without a context throws NoWindowContextGlfwException`() =
    withNullPlatformWindow { window ->
      assertFailsWith<NoWindowContextGlfwException> { glfwSwapBuffers(window) }
    }

  @Test
  fun `setting the swap interval without a current context throws NoCurrentContextGlfwException`() = withNullPlatform {
    assertFailsWith<NoCurrentContextGlfwException> { glfwSwapInterval(1) }
  }

  @Test
  fun `querying an extension without a current context throws NoCurrentContextGlfwException`() = withNullPlatform {
    assertFailsWith<NoCurrentContextGlfwException> { glfwExtensionSupported("GL_KOF_unknown_extension") }
  }

  @Test
  fun `querying a function address without a current context throws NoCurrentContextGlfwException`() = withNullPlatform {
    assertFailsWith<NoCurrentContextGlfwException> { glfwGetProcAddress("glGetString") }
  }

  private fun withCurrentContext(test: (GlfwWindowHandle) -> Unit) = withHiddenWindow(
    setHints = { glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.OpenGL) }
  ) { window ->
    glfwMakeContextCurrent(window)
    test(window)
  }
}
