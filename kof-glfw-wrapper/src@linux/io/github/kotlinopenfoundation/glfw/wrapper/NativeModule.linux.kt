package io.github.kotlinopenfoundation.glfw.wrapper

import cnames.structs.__GLXcontextRec
import cnames.structs._XDisplay
import cnames.structs.wl_display
import cnames.structs.wl_output
import cnames.structs.wl_surface
import io.github.kotlinopenfoundation.glfw.wrapper.exception.*
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwMonitorHandle
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString

// GLFW reference: https://www.glfw.org/docs/3.4/group__native.html
// GLFW selects X11 or Wayland at runtime, see glfwGetPlatform; the functions of the other one throw.
// X11 IDs are returned as ULong, the type of XID in all X11 bindings, as they are only passed on to X11 functions.

/**
 * Returns the X11 `Display` used by GLFW.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @return The `Display`, valid until GLFW is terminated.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the X11 platform.
 * @since GLFW 3.0
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetX11Display(): CPointer<_XDisplay> {
  val display = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetX11Display() }
  return checkNotNull(display) { "GLFW returned no X11 display" }
}

/**
 * Returns the X11 `RRCrtc` of the specified monitor.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param monitor The monitor to query.
 * @return The `RRCrtc`, or `None` (0) if the X server does not provide its monitors via RandR.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the X11 platform.
 * @since GLFW 3.1
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetX11Adapter(monitor: GlfwMonitorHandle): ULong =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetX11Adapter(monitor.pointer) }

/**
 * Returns the X11 `RROutput` of the specified monitor.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param monitor The monitor to query.
 * @return The `RROutput`, or `None` (0) if the X server does not provide its monitors via RandR.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the X11 platform.
 * @since GLFW 3.1
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetX11Monitor(monitor: GlfwMonitorHandle): ULong =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetX11Monitor(monitor.pointer) }

/**
 * Returns the X11 `Window` of the specified window.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window to query.
 * @return The `Window`, valid until the window is destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the X11 platform.
 * @since GLFW 3.0
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetX11Window(window: GlfwWindowHandle): ULong =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetX11Window(window.pointer) }

/**
 * Sets the X11 primary selection to the specified string.
 *
 * This function must only be called from the main thread.
 *
 * @param string The UTF-8 encoded string.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the X11 platform.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @see glfwSetClipboardString
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetX11SelectionString(string: String) {
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetX11SelectionString(string) }
}

/**
 * Returns the contents of the X11 primary selection if it contains or is convertible to a UTF-8 encoded string.
 *
 * This function must only be called from the main thread.
 *
 * @return The contents of the selection as a UTF-8 encoded string,
 *   or `null` if the selection is empty or its contents cannot be converted to a string.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the X11 platform.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @see glfwGetClipboardString
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetX11SelectionString(): String? {
  val contents = try {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetX11SelectionString() }
  } catch (notAString: FormatUnavailableGlfwException) {
    return null
  }
  return contents?.toKString()
}

/**
 * Returns the `GLXContext` of the specified window.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window whose context to return.
 * @return The `GLXContext`, valid until the window is destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the X11 platform.
 * @throws NoWindowContextGlfwException If the window has no context created via GLX.
 * @since GLFW 3.0
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetGLXContext(window: GlfwWindowHandle): CPointer<__GLXcontextRec> {
  val context = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetGLXContext(window.pointer) }
  return checkNotNull(context) { "GLFW returned no GLX context for window $window" }
}

/**
 * Returns the `GLXWindow` of the specified window.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window to query.
 * @return The `GLXWindow`, valid until the window is destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the X11 platform.
 * @throws NoWindowContextGlfwException If the window has no context created via GLX.
 * @since GLFW 3.2
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetGLXWindow(window: GlfwWindowHandle): ULong =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetGLXWindow(window.pointer) }

/**
 * Returns the `wl_display` used by GLFW.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @return The `wl_display`, valid until GLFW is terminated.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Wayland platform.
 * @since GLFW 3.2
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetWaylandDisplay(): CPointer<wl_display> {
  val display = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetWaylandDisplay() }
  return checkNotNull(display) { "GLFW returned no Wayland display" }
}

/**
 * Returns the `wl_output` of the specified monitor.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param monitor The monitor to query.
 * @return The `wl_output`, valid until the monitor is disconnected or GLFW is terminated.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Wayland platform.
 * @since GLFW 3.2
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetWaylandMonitor(monitor: GlfwMonitorHandle): CPointer<wl_output> {
  val output = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetWaylandMonitor(monitor.pointer) }
  return checkNotNull(output) { "GLFW returned no Wayland output for monitor $monitor" }
}

/**
 * Returns the main `wl_surface` of the specified window.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window to query.
 * @return The `wl_surface`, valid until the window is destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Wayland platform.
 * @since GLFW 3.2
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetWaylandWindow(window: GlfwWindowHandle): CPointer<wl_surface> {
  val surface = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetWaylandWindow(window.pointer) }
  return checkNotNull(surface) { "GLFW returned no Wayland surface for window $window" }
}
