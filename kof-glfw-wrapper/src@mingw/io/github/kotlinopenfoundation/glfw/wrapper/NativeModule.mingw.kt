package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.exception.*
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwMonitorHandle
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.windows.HGLRC
import platform.windows.HWND

// GLFW reference: https://www.glfw.org/docs/3.4/group__native.html

/**
 * Returns the adapter device name of the specified monitor, for example `\\.\DISPLAY1`.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param monitor The monitor to query.
 * @return The UTF-8 encoded name of the adapter device.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Win32 platform.
 * @since GLFW 3.1
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetWin32Adapter(monitor: GlfwMonitorHandle): String {
  val name = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetWin32Adapter(monitor.pointer) }
  return checkNotNull(name) { "GLFW returned no Win32 adapter name for monitor $monitor" }.toKString()
}

/**
 * Returns the display device name of the specified monitor, for example `\\.\DISPLAY1\Monitor0`.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param monitor The monitor to query.
 * @return The UTF-8 encoded name of the display device,
 *   empty if Windows reports no display device for the adapter, e.g. on a machine without a monitor.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Win32 platform.
 * @since GLFW 3.1
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetWin32Monitor(monitor: GlfwMonitorHandle): String {
  val name = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetWin32Monitor(monitor.pointer) }
  return checkNotNull(name) { "GLFW returned no Win32 display name for monitor $monitor" }.toKString()
}

/**
 * Returns the `HWND` of the specified window.
 *
 * `GetDC` returns the `HDC` of the window. It is private to the window and does not need to be released.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window to query.
 * @return The `HWND`, valid until the window is destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Win32 platform.
 * @since GLFW 3.0
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetWin32Window(window: GlfwWindowHandle): HWND {
  val nativeWindow = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetWin32Window(window.pointer) }
  return checkNotNull(nativeWindow) { "GLFW returned no HWND for window $window" }
}

/**
 * Returns the `HGLRC` of the specified window.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window whose context to return.
 * @return The `HGLRC`, valid until the window is destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Win32 platform.
 * @throws NoWindowContextGlfwException If the window has no context created via WGL.
 * @since GLFW 3.0
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetWGLContext(window: GlfwWindowHandle): HGLRC {
  val context = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetWGLContext(window.pointer) }
  return checkNotNull(context) { "GLFW returned no HGLRC for window $window" }
}
