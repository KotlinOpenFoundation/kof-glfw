package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwContextCreationApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwOpenGLProfile
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidEnumValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetCurrentContext
import kotlinx.cinterop.*
import kotlin.test.*

private const val GL_TEXTURE_2D = 0x0DE1u
private const val GL_EXTENSIONS = 0x1F03u

/** Uses the platform of the test machine, as the Null platform needs OSMesa for contexts. */
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwContextTest {

  @Test
  fun `a context can be made current and detached`() = withContextWindow { _, window ->
    assertNull(glfwGetCurrentContext())

    window.context.makeCurrent()
    window.context.makeCurrent()
    assertEquals(window.handle, glfwGetCurrentContext())

    window.context.detach()
    assertNull(glfwGetCurrentContext())
  }

  @Test
  fun `the functions of a current context can be used`() = withCurrentContext { _, window ->
    window.context.setSwapInterval(0)
    window.context.swapBuffers()

    assertNotNull(window.context.getProcAddress("glGetString"))
    assertFalse(window.context.isExtensionSupported("GL_KOF_unknown_extension"))
    assertFailsWith<InvalidValueGlfwException> { window.context.isExtensionSupported("") }
  }

  @Test
  fun `an extension of the context is supported`() = Glfw.initialize().use { glfw ->
    val context = glfw.createHiddenWindow(
      GlfwContextConfiguration.OpenGL(GlfwContextVersion(3, 3), GlfwOpenGLProfile.Core, isForwardCompatible = true)
    ).context
    context.makeCurrent()

    val extension = context.firstExtension()

    assertTrue(context.isExtensionSupported(extension), "$extension is not supported")
  }

  @Test
  fun `a negative swap interval is refused without the extension for it`() = withCurrentContext { _, window ->
    val context = window.context
    val isSupported = context.isExtensionSupported("WGL_EXT_swap_control_tear") ||
      context.isExtensionSupported("GLX_EXT_swap_control_tear")

    val result = runCatching { context.setSwapInterval(-1) }

    assertEquals(isSupported, result.isSuccess)
    if (!isSupported) assertIs<IllegalArgumentException>(result.exceptionOrNull())
  }

  @Test
  fun `the functions of a context that is not current are refused`() = withContextWindow { _, window ->
    assertUseRefused(window.context)
  }

  @Test
  fun `making another context current detaches the first one`() = withCurrentContext { glfw, first ->
    val second = glfw.createHiddenWindow()

    second.context.makeCurrent()

    assertRefused("GlfwContext.setSwapInterval") { first.context.setSwapInterval(0) }
    second.context.setSwapInterval(0)
    onOtherThread { first.context.useAndDetach() }.getOrThrow()
  }

  @Test
  fun `detaching a context that is not current keeps the current one`() = withCurrentContext { glfw, window ->
    glfw.createHiddenWindow().context.detach()

    assertEquals(window.handle, glfwGetCurrentContext())
  }

  @Test
  fun `a context can be used on another thread after it was detached`() = withCurrentContext { _, window ->
    assertIs<IllegalStateException>(onOtherThread { window.context.makeCurrent() }.exceptionOrNull())

    window.context.detach()

    onOtherThread { window.context.useAndDetach() }.getOrThrow()
    window.context.makeCurrent()
  }

  @Test
  fun `a window or session cannot be closed while the context is current on another thread`() =
    withContextWindow { glfw, window ->
      withContextCurrentElsewhere(window.context) {
        assertRefused("GlfwWindow.close") { window.close() }
        assertRefused("Glfw.close") { glfw.close() }
        assertFalse(window.isClosed)
        assertFalse(glfw.isClosed)
      }
      window.close()
    }

  @Test
  fun `closing a window detaches its context`() = withCurrentContext { glfw, window ->
    window.close()

    assertNull(glfwGetCurrentContext())
    assertRefused("GlfwContext.makeCurrent") { window.context.makeCurrent() }
    assertUseRefused(window.context)
    window.context.detach()
    glfw.createHiddenWindow().context.useAndDetach()
  }

  @Test
  fun `closing a window in a listener keeps the context made current after it`() =
    withCurrentContext { glfw, closing ->
      val other = glfw.createHiddenWindow()

      // code running during a call is what the session recognizes as a listener
      glfw.calls.run("test") {
        closing.close()
        assertUseRefused(closing.context)
        other.context.makeCurrent()
      }

      assertEquals(other.handle, glfwGetCurrentContext())
      other.context.setSwapInterval(0)
    }

  @Test
  fun `creating a window keeps the current context`() = withCurrentContext { glfw, window ->
    val created = glfw.createHiddenWindow()

    assertEquals(window.handle, glfwGetCurrentContext())
    window.context.setSwapInterval(0)
    assertUseRefused(created.context)
  }

  @Test
  fun `a context can use the objects of the context it is shared with`() = withCurrentContext { glfw, window ->
    val texture = window.context.createTexture()
    val sharing = glfw.createHiddenWindow(GlfwContextConfiguration.OpenGL(sharedWith = window.context))
    val separate = glfw.createHiddenWindow()

    sharing.context.makeCurrent()
    assertTrue(sharing.context.isTexture(texture))
    separate.context.makeCurrent()
    assertFalse(separate.context.isTexture(texture))
  }

  @Test
  fun `a context cannot be shared with one that is closed or current on another thread`() =
    withContextWindow { glfw, window ->
      val configuration = GlfwContextConfiguration.OpenGL(sharedWith = window.context)

      withContextCurrentElsewhere(window.context) {
        assertRefused("Glfw.createWindow") { glfw.createHiddenWindow(configuration) }
      }

      window.close()
      assertRefused("Glfw.createWindow") { glfw.createHiddenWindow(configuration) }
    }

  @Test
  fun `a context cannot be shared with one of another creation API`() = withContextWindow { glfw, window ->
    val configuration =
      GlfwContextConfiguration.OpenGL(sharedWith = window.context, creationApi = GlfwContextCreationApi.EGL)

    assertFailsWith<InvalidEnumValueGlfwException> { glfw.createHiddenWindow(configuration) }
  }

  private fun assertUseRefused(context: GlfwContext) {
    assertRefused("GlfwContext.swapBuffers") { context.swapBuffers() }
    assertRefused("GlfwContext.setSwapInterval") { context.setSwapInterval(1) }
    assertRefused("GlfwContext.isExtensionSupported") { context.isExtensionSupported("GL_KOF_unknown_extension") }
    assertRefused("GlfwContext.getProcAddress") { context.getProcAddress("glGetString") }
  }

  private fun assertRefused(operation: String, call: () -> Unit) {
    assertContains(assertFailsWith<IllegalStateException> { call() }.message.orEmpty(), operation)
  }

  private fun GlfwContext.useAndDetach() {
    makeCurrent()
    setSwapInterval(0)
    detach()
  }

  private fun GlfwContext.createTexture(): UInt = memScoped {
    val texture = alloc<UIntVar>()
    val genTextures = checkNotNull(getProcAddress("glGenTextures")) { "No glGenTextures" }
    val bindTexture = checkNotNull(getProcAddress("glBindTexture")) { "No glBindTexture" }
    genTextures.reinterpret<CFunction<(Int, CPointer<UIntVar>) -> Unit>>()(1, texture.ptr)
    // a name becomes a texture when it is bound
    bindTexture.reinterpret<CFunction<(UInt, UInt) -> Unit>>()(GL_TEXTURE_2D, texture.value)
    texture.value
  }

  private fun GlfwContext.firstExtension(): String {
    val getString = checkNotNull(getProcAddress("glGetStringi")) { "No glGetStringi" }
    val name = getString.reinterpret<CFunction<(UInt, UInt) -> CPointer<ByteVar>?>>()(GL_EXTENSIONS, 0u)
    return checkNotNull(name) { "The context has no extensions" }.toKString()
  }

  private fun GlfwContext.isTexture(texture: UInt): Boolean {
    val isTexture = checkNotNull(getProcAddress("glIsTexture")) { "No glIsTexture" }
    return isTexture.reinterpret<CFunction<(UInt) -> UByte>>()(texture) != 0.toUByte()
  }

  private fun withContextWindow(test: (Glfw, GlfwContextWindow) -> Unit) = Glfw.initialize().use { glfw ->
    test(glfw, glfw.createHiddenWindow())
  }

  private fun withCurrentContext(test: (Glfw, GlfwContextWindow) -> Unit) = withContextWindow { glfw, window ->
    window.context.makeCurrent()
    test(glfw, window)
  }
}
