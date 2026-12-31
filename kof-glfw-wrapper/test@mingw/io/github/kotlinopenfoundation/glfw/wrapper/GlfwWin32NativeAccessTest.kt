package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NoWindowContextGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformUnavailableGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import kotlinx.cinterop.CFunction
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.invoke
import kotlinx.cinterop.reinterpret
import platform.windows.GetWindowTextLengthW
import platform.windows.HGLRC
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwWin32NativeAccessTest {

  @Test
  fun `the returned HWND is the window created by GLFW`() = withHiddenWindow { window ->
    assertEquals(glfwGetWindowTitle(window).length, GetWindowTextLengthW(glfwGetWin32Window(window)))
  }

  @Test
  fun `the returned HGLRC is the context made current by GLFW`() = withHiddenWindow(
    setHints = { glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.OpenGL) }
  ) { window ->
    glfwMakeContextCurrent(window)
    // loaded at runtime, as the tests are not linked with opengl32
    val getCurrentContext = assertNotNull(glfwGetProcAddress("wglGetCurrentContext"))
      .reinterpret<CFunction<() -> HGLRC?>>()

    assertEquals(getCurrentContext(), glfwGetWGLContext(window))
  }

  @Test
  fun `the display device of a monitor belongs to its adapter device`() = withGlfw {
    val monitor = assertNotNull(glfwGetPrimaryMonitor())

    val adapterName = glfwGetWin32Adapter(monitor)
    val displayName = glfwGetWin32Monitor(monitor)

    assertTrue(adapterName.startsWith("""\\.\DISPLAY"""), "Unexpected adapter name $adapterName")
    // Windows reports no display device on machines without a monitor
    assertTrue(displayName.isEmpty() || displayName.startsWith(adapterName), "Unexpected display name $displayName")
  }

  @Test
  fun `querying the HGLRC of a window without a context throws NoWindowContextGlfwException`() =
    withHiddenWindow { window ->
      assertFailsWith<NoWindowContextGlfwException> { glfwGetWGLContext(window) }
    }

  @Test
  fun `querying Win32 objects on another platform throws PlatformUnavailableGlfwException`() =
    withNullPlatformWindow { window ->
      val monitor = assertNotNull(glfwGetPrimaryMonitor())

      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetWin32Adapter(monitor) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetWin32Monitor(monitor) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetWin32Window(window) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetWGLContext(window) }
    }
}
