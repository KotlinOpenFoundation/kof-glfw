package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformErrorGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetWGLContext
import kotlinx.cinterop.*
import platform.windows.GetModuleHandleW
import platform.windows.GetProcAddress
import platform.windows.HGLRC
import kotlin.test.*

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwWglContextTest {

  /** Other platforms keep the previous context, but only Windows reports an error that a test can cause. */
  @Test
  fun `no context is current after making one current failed`(): Unit = Glfw.initialize().use { glfw ->
    val previous = glfw.createHiddenWindow()
    val broken = glfw.createHiddenWindow()
    previous.context.makeCurrent()
    // not by using the context on two threads, which the OpenGL driver of CI allows
    deleteNativeContext(glfwGetWGLContext(broken.handle))

    assertFailsWith<PlatformErrorGlfwException> { broken.context.makeCurrent() }

    assertFailsWith<IllegalStateException> { previous.context.swapBuffers() }
    assertFailsWith<IllegalStateException> { broken.context.swapBuffers() }
    onOtherThread {
      previous.context.makeCurrent()
      previous.context.detach()
    }.getOrThrow()
    // refused by the driver, as the context does not count as current on the first thread
    assertFailsWith<PlatformErrorGlfwException> { onOtherThread { broken.context.makeCurrent() }.getOrThrow() }
  }

  @Test
  fun `no context is current after creating a window failed to restore it`(): Unit = Glfw.initialize().use { glfw ->
    val closed = glfw.createHiddenWindow()
    val broken = glfw.createHiddenWindow()
    broken.context.makeCurrent()
    // Mesa gives the lowest free handle to the next context, which must not be the one of the deleted context
    closed.close()
    deleteNativeContext(glfwGetWGLContext(broken.handle))

    glfw.createHiddenWindow()

    assertFailsWith<IllegalStateException> { broken.context.setSwapInterval(0) }
    // refused by the driver, as the context does not count as current on the first thread
    assertFailsWith<PlatformErrorGlfwException> { onOtherThread { broken.context.makeCurrent() }.getOrThrow() }
  }

  @Test
  fun `the swap interval is passed to the driver`(): Unit = Glfw.initialize().use { glfw ->
    val context = glfw.createHiddenWindow().context
    context.makeCurrent()
    val getSwapInterval = checkNotNull(context.getProcAddress("wglGetSwapIntervalEXT")) { "No wglGetSwapIntervalEXT" }
      .reinterpret<CFunction<() -> Int>>()

    val intervals = listOf(1, 0, 2).map { interval ->
      context.setSwapInterval(interval)
      getSwapInterval()
    }

    assertEquals(listOf(1, 0, 2), intervals)
  }

  /** Gets the function from the library GLFW loaded, as the tests are not linked with it. */
  private fun deleteNativeContext(context: HGLRC) {
    val address = checkNotNull(GetProcAddress(GetModuleHandleW("opengl32.dll"), "wglDeleteContext")) {
      "opengl32.dll has no wglDeleteContext"
    }
    val deleteContext = address.reinterpret<CFunction<(HGLRC) -> Int>>()
    assertNotEquals(0, deleteContext(context), "wglDeleteContext failed")
  }
}
