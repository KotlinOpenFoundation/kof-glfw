package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.exception.*
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwMonitorHandle
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.interpretObjCPointer
import platform.AppKit.NSOpenGLContext
import platform.AppKit.NSView
import platform.AppKit.NSWindow
import platform.CoreGraphics.CGDirectDisplayID

// GLFW reference: https://www.glfw.org/docs/3.4/group__native.html
// The C bindings return Objective-C objects as untyped pointers, as they are generated without Objective-C.

/**
 * Returns the `CGDirectDisplayID` of the specified monitor.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param monitor The monitor to query.
 * @return The `CGDirectDisplayID`.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Cocoa platform.
 * @since GLFW 3.1
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetCocoaMonitor(monitor: GlfwMonitorHandle): CGDirectDisplayID =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetCocoaMonitor(monitor.pointer) }

/**
 * Returns the `NSWindow` of the specified window.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window to query.
 * @return The `NSWindow`. It must not be used or kept after the window was destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Cocoa platform.
 * @since GLFW 3.0
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
fun glfwGetCocoaWindow(window: GlfwWindowHandle): NSWindow {
  val nativeWindow = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetCocoaWindow(window.pointer) }
  return interpretObjCPointer(checkNotNull(nativeWindow) { "GLFW returned no NSWindow for window $window" }.rawValue)
}

/**
 * Returns the `NSView` of the specified window.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window to query.
 * @return The `NSView`. It must not be used or kept after the window was destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Cocoa platform.
 * @since GLFW 3.4
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
fun glfwGetCocoaView(window: GlfwWindowHandle): NSView {
  val view = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetCocoaView(window.pointer) }
  return interpretObjCPointer(checkNotNull(view) { "GLFW returned no NSView for window $window" }.rawValue)
}

/**
 * Returns the `NSOpenGLContext` of the specified window.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window whose context to return.
 * @return The `NSOpenGLContext`. It must not be used or kept after the window was destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformUnavailableGlfwException If GLFW does not use the Cocoa platform.
 * @throws NoWindowContextGlfwException If the window has no context created via NSGL.
 * @since GLFW 3.0
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
fun glfwGetNSGLContext(window: GlfwWindowHandle): NSOpenGLContext {
  val context = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetNSGLContext(window.pointer) }
  return interpretObjCPointer(checkNotNull(context) { "GLFW returned no NSOpenGLContext for window $window" }.rawValue)
}
