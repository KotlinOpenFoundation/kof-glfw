package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwContextCreationApi
import io.github.kotlinopenfoundation.glfw.wrapper.exception.ApiUnavailableGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NoWindowContextGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NotInitializedGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.getenv
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** `OSMESA_RGBA` of `osmesa.h`, the format GLFW requests. */
private const val OSMESA_RGBA = 0x1908

/** Set in CI on Linux, where skipping the test would hide that OSMesa is not installed correctly. */
private const val REQUIRE_OSMESA_VARIABLE = "KOF_REQUIRE_OSMESA"

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwNativeAccessTest {

  @Test
  fun `the EGL display is null until a context was created via EGL`() = withNullPlatform {
    assertNull(glfwGetEGLDisplay())
  }

  @Test
  fun `querying the EGL display before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwGetEGLDisplay() }
  }

  @Test
  fun `querying the EGL objects of a window without a context throws NoWindowContextGlfwException`() =
    withNullPlatformWindow { window ->
      assertFailsWith<NoWindowContextGlfwException> { glfwGetEGLContext(window) }
      assertFailsWith<NoWindowContextGlfwException> { glfwGetEGLSurface(window) }
    }

  @Test
  fun `querying the OSMesa objects of a window without a context throws NoWindowContextGlfwException`() =
    withNullPlatformWindow { window ->
      assertFailsWith<NoWindowContextGlfwException> { glfwGetOSMesaContext(window) }
      assertFailsWith<NoWindowContextGlfwException> { glfwGetOSMesaColorBuffer(window) }
      assertFailsWith<NoWindowContextGlfwException> { glfwGetOSMesaDepthBuffer(window) }
    }

  @Test
  fun `the OSMesa context and buffers of a window with a current context are returned`() = withOSMesaWindow { window ->
    glfwMakeContextCurrent(window)

    val colorBuffer = glfwGetOSMesaColorBuffer(window)
    val depthBuffer = glfwGetOSMesaDepthBuffer(window)

    assertNotNull(glfwGetOSMesaContext(window))
    assertEquals(IntVector2(320, 240), colorBuffer.size)
    assertEquals(OSMESA_RGBA, colorBuffer.format)
    assertEquals(IntVector2(320, 240), depthBuffer.size)
    // the default hint requests 24 depth bits, which OSMesa stores in 32 bits
    assertEquals(4, depthBuffer.bytesPerValue)
  }

  /**
   * Runs [test] with a window whose context was created via OSMesa.
   *
   * Without OSMesa the test is skipped, or fails if the environment variable `KOF_REQUIRE_OSMESA` is set.
   */
  private fun withOSMesaWindow(test: (GlfwWindowHandle) -> Unit) = withNullPlatform {
    glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.OpenGL)
    glfwWindowHint(GlfwWindowHint.ContextCreationApi, GlfwContextCreationApi.OSMesa)
    val window = try {
      glfwCreateWindow(IntVector2(320, 240), "kof-glfw-wrapper OSMesa test")
    } catch (notInstalled: ApiUnavailableGlfwException) {
      if (getenv(REQUIRE_OSMESA_VARIABLE) != null) throw notInstalled
      println("Test skipped, as OSMesa is not available: ${notInstalled.message}")
      return@withNullPlatform
    }
    test(window)
  }
}
