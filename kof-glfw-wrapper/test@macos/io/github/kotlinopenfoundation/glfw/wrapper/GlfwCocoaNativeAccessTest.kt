package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NoWindowContextGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformUnavailableGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AppKit.NSOpenGLContext
import platform.CoreGraphics.CGMainDisplayID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwCocoaNativeAccessTest {

  @Test
  fun `the returned NSWindow is the window created by GLFW`() = withHiddenWindow { window ->
    assertEquals(glfwGetWindowTitle(window), glfwGetCocoaWindow(window).title)
  }

  @Test
  fun `the returned NSView is the content view of the NSWindow`() = withHiddenWindow { window ->
    assertEquals(glfwGetCocoaWindow(window).contentView, glfwGetCocoaView(window))
  }

  @Test
  fun `the returned NSOpenGLContext is the context made current by GLFW`() = withHiddenWindow(
    setHints = { glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.OpenGL) }
  ) { window ->
    glfwMakeContextCurrent(window)

    assertEquals(NSOpenGLContext.currentContext, glfwGetNSGLContext(window))
  }

  @Test
  fun `the display ID of the primary monitor is the one of the main display`() = withGlfw {
    val monitor = assertNotNull(glfwGetPrimaryMonitor())

    assertEquals(CGMainDisplayID(), glfwGetCocoaMonitor(monitor))
  }

  @Test
  fun `querying the NSOpenGLContext of a window without a context throws NoWindowContextGlfwException`() =
    withHiddenWindow { window ->
      assertFailsWith<NoWindowContextGlfwException> { glfwGetNSGLContext(window) }
    }

  @Test
  fun `querying Cocoa objects on another platform throws PlatformUnavailableGlfwException`() =
    withNullPlatformWindow { window ->
      val monitor = assertNotNull(glfwGetPrimaryMonitor())

      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetCocoaMonitor(monitor) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetCocoaWindow(window) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetCocoaView(window) }
      assertFailsWith<PlatformUnavailableGlfwException> { glfwGetNSGLContext(window) }
    }
}
