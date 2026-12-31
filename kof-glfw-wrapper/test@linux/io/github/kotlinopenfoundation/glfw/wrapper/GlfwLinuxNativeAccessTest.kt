package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwContextCreationApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NoWindowContextGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformUnavailableGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwInitHint
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import kotlinx.cinterop.CFunction
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.invoke
import kotlinx.cinterop.reinterpret
import platform.posix.getenv
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwLinuxNativeAccessTest {

  @Test
  fun `the X11 display and window are returned`() = onPlatform(GlfwPlatform.X11) {
    withHiddenWindow { window ->
      assertNotNull(glfwGetX11Display())
      assertNotEquals(0uL, glfwGetX11Window(window))
    }
  }

  @Test
  fun `the RandR objects of a monitor are returned`() = onPlatform(GlfwPlatform.X11) {
    withGlfw {
      val monitor = assertNotNull(glfwGetPrimaryMonitor())

      assertNotEquals(0uL, glfwGetX11Adapter(monitor))
      assertNotEquals(0uL, glfwGetX11Monitor(monitor))
    }
  }

  @Test
  fun `the primary selection returns the string it was set to`() = onPlatform(GlfwPlatform.X11) {
    withGlfw {
      glfwSetX11SelectionString("selected text")

      assertEquals("selected text", glfwGetX11SelectionString())
    }
  }

  // fails on desktops with a clipboard manager that takes over the selection
  @Test
  fun `the primary selection is null after its owner was terminated`() = onPlatform(GlfwPlatform.X11) {
    withGlfw { glfwSetX11SelectionString("selected text") }

    withGlfw { assertNull(glfwGetX11SelectionString()) }
  }

  @Test
  fun `the returned GLX context is the context made current by GLFW`() = onPlatform(GlfwPlatform.X11) {
    withHiddenWindow(setHints = { glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.OpenGL) }) { window ->
      glfwMakeContextCurrent(window)

      assertEquals<COpaquePointer?>(currentContextOf("glXGetCurrentContext"), glfwGetGLXContext(window))
      assertNotEquals(0uL, glfwGetGLXWindow(window))
    }
  }

  @Test
  fun `the returned EGL context is the context made current by GLFW`() = onPlatform(GlfwPlatform.X11) {
    withHiddenWindow(
      setHints = {
        glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.OpenGL)
        glfwWindowHint(GlfwWindowHint.ContextCreationApi, GlfwContextCreationApi.EGL)
      }
    ) { window ->
      glfwMakeContextCurrent(window)

      assertEquals(currentContextOf("eglGetCurrentContext"), glfwGetEGLContext(window))
      assertNotNull(glfwGetEGLSurface(window))
      assertNotNull(glfwGetEGLDisplay())
    }
  }

  @Test
  fun `querying the GLX objects of a window without a context throws NoWindowContextGlfwException`() =
    onPlatform(GlfwPlatform.X11) {
      withHiddenWindow { window ->
        assertFailsWith<NoWindowContextGlfwException> { glfwGetGLXContext(window) }
        assertFailsWith<NoWindowContextGlfwException> { glfwGetGLXWindow(window) }
      }
    }

  @Test
  fun `the Wayland objects are returned`() {
    // CI has only an X server
    if (getenv("WAYLAND_DISPLAY") == null) {
      println("Test skipped, as no Wayland compositor is running")
      return
    }

    onPlatform(GlfwPlatform.Wayland) {
      withHiddenWindow { window ->
        assertNotNull(glfwGetWaylandDisplay())
        assertNotNull(glfwGetWaylandMonitor(glfwGetMonitors().first()))
        assertNotNull(glfwGetWaylandWindow(window))
      }
    }
  }

  @Test
  fun `querying X11 objects on another platform throws PlatformUnavailableGlfwException`() =
    withNullPlatformWindow { window ->
      val monitor = assertNotNull(glfwGetPrimaryMonitor())

      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetX11Display() }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetX11Adapter(monitor) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetX11Monitor(monitor) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetX11Window(window) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwSetX11SelectionString("selected text") }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetX11SelectionString() }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetGLXContext(window) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetGLXWindow(window) }
    }

  @Test
  fun `querying Wayland objects on another platform throws PlatformUnavailableGlfwException`() =
    withNullPlatformWindow { window ->
      val monitor = assertNotNull(glfwGetPrimaryMonitor())

      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetWaylandDisplay() }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetWaylandMonitor(monitor) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetWaylandWindow(window) }
    }

  private fun onPlatform(platform: GlfwPlatform, test: () -> Unit) {
    glfwInitHint(GlfwInitHint.Platform, platform)
    try {
      test()
    } finally {
      glfwInitHint(GlfwInitHint.Platform, null)
    }
  }

  /** Calls the GLX or EGL function [getterName] returning the current context, which has to be loaded at runtime. */
  private fun currentContextOf(getterName: String): COpaquePointer? {
    val getter = assertNotNull(glfwGetProcAddress(getterName), "$getterName is not available")
    return getter.reinterpret<CFunction<() -> COpaquePointer?>>()()
  }
}
