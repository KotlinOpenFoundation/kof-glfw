package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwWindowAttribute
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwOpenGLProfile
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetWindowAttrib
import kotlin.test.*

@OptIn(GlfwNativeInterop::class)
class GlfwContextConfigurationTest {

  @Test
  fun `a window has an OpenGL context by default`() = Glfw.initialize().use { glfw ->
    val window = glfw.createHiddenWindow(GlfwContextConfiguration.OpenGL())

    assertEquals(GlfwClientApi.OpenGL, glfwGetWindowAttrib(window.handle, GlfwWindowAttribute.ClientApi))
  }

  @Test
  fun `the context has the configured version and profile`() = Glfw.initialize().use { glfw ->
    val window = glfw.createHiddenWindow(
      GlfwContextConfiguration.OpenGL(
        version = GlfwContextVersion(3, 3),
        profile = GlfwOpenGLProfile.Core,
        isForwardCompatible = true
      )
    )

    val version = GlfwContextVersion(
      glfwGetWindowAttrib(window.handle, GlfwWindowAttribute.ContextVersionMajor),
      glfwGetWindowAttrib(window.handle, GlfwWindowAttribute.ContextVersionMinor)
    )
    assertTrue(version.major > 3 || version.major == 3 && version.minor >= 3, "$version")
    assertEquals(GlfwOpenGLProfile.Core, glfwGetWindowAttrib(window.handle, GlfwWindowAttribute.OpenGLProfile))
    assertTrue(glfwGetWindowAttrib(window.handle, GlfwWindowAttribute.OpenGLForwardCompat))
  }

  @Test
  fun `an invalid OpenGL ES version is refused by GLFW`() = withNullPlatformSession { glfw ->
    assertFailsWith<InvalidValueGlfwException> {
      glfw.createHiddenWindow(GlfwContextConfiguration.OpenGLES(version = GlfwContextVersion(1, 5)))
    }
  }

  @Test
  fun `a window created without a context has no client API`() = withNullPlatformWindow { _, window ->
    assertEquals(GlfwClientApi.NoApi, glfwGetWindowAttrib(window.handle, GlfwWindowAttribute.ClientApi))
  }

  private fun Glfw.createHiddenWindow(context: GlfwContextConfiguration): GlfwContextWindow =
    createWindow(IntVector2(320, 240), "kof-glfw context test", context) { isVisible = false }
}
