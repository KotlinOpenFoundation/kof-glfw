package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwInitHint
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwVersion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GlfwInitTest {

  @Test
  fun `the platform init hint set to null lets GLFW select any platform`() {
    glfwInitHint(GlfwInitHint.Platform, null)

    withGlfw {
      assertTrue(glfwPlatformSupported(glfwGetPlatform()))
    }
  }

  @Test
  fun `the runtime version is the version the bindings were compiled against`() {
    assertEquals(GlfwVersion.compileVersion, glfwGetVersion())
  }

  @Test
  fun `the version string starts with the version numbers`() {
    val version = GlfwVersion.compileVersion

    assertTrue(glfwGetVersionString().startsWith("${version.major}.${version.minor}.${version.revision}"))
  }

  @Test
  fun `GLFW can be initialized again after termination`() {
    withGlfw {}

    withGlfw {
      assertTrue(glfwGetPlatform().supported)
    }
  }
}
