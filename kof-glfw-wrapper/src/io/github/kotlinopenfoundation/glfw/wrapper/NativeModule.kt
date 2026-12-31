package io.github.kotlinopenfoundation.glfw.wrapper

import cnames.structs.osmesa_context
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_TRUE
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwContextCreationApi
import io.github.kotlinopenfoundation.glfw.wrapper.exception.*
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwOSMesaColorBuffer
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwOSMesaDepthBuffer
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import kotlinx.cinterop.*

// GLFW reference: https://www.glfw.org/docs/3.4/group__native.html
// GLFW contains the functions for the window systems only on their operating systems,
// so they are in the platform-specific source directories.

/**
 * Returns the `EGLDisplay` used by GLFW.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @return The `EGLDisplay`, valid until GLFW is terminated,
 *   or `null` until the first context has been created via EGL, as GLFW initializes EGL on demand.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.0
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetEGLDisplay(): COpaquePointer? =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetEGLDisplay() }

/**
 * Returns the `EGLContext` of the specified window.
 *
 * The window must have been created with the hint [GlfwWindowHint.ContextCreationApi]
 * set to [GlfwContextCreationApi.EGL].
 * [GlfwContextCreationApi.Native] is not sufficient, even on Wayland, where it uses EGL as well.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window whose context to return.
 * @return The `EGLContext`, valid until the window is destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws NoWindowContextGlfwException If the window was not created with such a context.
 * @since GLFW 3.0
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetEGLContext(window: GlfwWindowHandle): COpaquePointer {
  val context = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetEGLContext(window.pointer) }
  return checkNotNull(context) { "GLFW returned no EGL context for window $window" }
}

/**
 * Returns the `EGLSurface` of the specified window.
 *
 * The window must have been created with the hint [GlfwWindowHint.ContextCreationApi]
 * set to [GlfwContextCreationApi.EGL].
 * [GlfwContextCreationApi.Native] is not sufficient, even on Wayland, where it uses EGL as well.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window whose surface to return.
 * @return The `EGLSurface`, valid until the window is destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws NoWindowContextGlfwException If the window was not created with such a context.
 * @since GLFW 3.0
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetEGLSurface(window: GlfwWindowHandle): COpaquePointer {
  val surface = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetEGLSurface(window.pointer) }
  return checkNotNull(surface) { "GLFW returned no EGL surface for window $window" }
}

/**
 * Returns the `OSMesaContext` of the specified window.
 *
 * The window must have been created with the hint [GlfwWindowHint.ContextCreationApi]
 * set to [GlfwContextCreationApi.OSMesa].
 * [GlfwContextCreationApi.Native] is not sufficient, even on the Null platform, where it uses OSMesa as well.
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window whose context to return.
 * @return The `OSMesaContext`, valid until the window is destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws NoWindowContextGlfwException If the window was not created with such a context.
 * @since GLFW 3.3
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetOSMesaContext(window: GlfwWindowHandle): CPointer<osmesa_context> {
  val context = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetOSMesaContext(window.pointer) }
  return checkNotNull(context) { "GLFW returned no OSMesa context for window $window" }
}

/**
 * Returns the color buffer of the specified window, whose context was created via OSMesa.
 *
 * OSMesa writes the rendered image to this buffer when the application calls `glFlush` or `glFinish`;
 * [glfwSwapBuffers] has no effect.
 *
 * The window must have been created with the hint [GlfwWindowHint.ContextCreationApi]
 * set to [GlfwContextCreationApi.OSMesa].
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window whose color buffer to return.
 * @return The color buffer. Its pixels are valid until the window is destroyed,
 *   or [glfwMakeContextCurrent] is called with the window after its framebuffer size changed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws NoWindowContextGlfwException If the window was not created with such a context.
 * @throws PlatformErrorGlfwException If OSMesa failed to return the color buffer.
 * @since GLFW 3.3
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetOSMesaColorBuffer(window: GlfwWindowHandle): GlfwOSMesaColorBuffer = memScoped {
  val width = alloc<IntVar>()
  val height = alloc<IntVar>()
  val format = alloc<IntVar>()
  val buffer = alloc<COpaquePointerVar>()
  val success = glfwCall {
    io.github.kotlinopenfoundation.glfw.cinterop.glfwGetOSMesaColorBuffer(
      window.pointer, width.ptr, height.ptr, format.ptr, buffer.ptr
    )
  }
  check(GLFW_TRUE == success) { "GLFW returned no OSMesa color buffer for window $window and reported no error" }

  val pixels = checkNotNull(buffer.value) { "GLFW returned no OSMesa color buffer for window $window" }
  GlfwOSMesaColorBuffer(IntVector2(width.value, height.value), format.value, pixels)
}

/**
 * Returns the depth buffer of the specified window, whose context was created via OSMesa.
 *
 * The first call copies the depth values to this buffer.
 * OSMesa then updates them when the application calls `glFlush` or `glFinish`.
 *
 * Do not resize the window after calling this function:
 * Mesa allocates the buffer only once, with the size and row length of the first call.
 * It writes beyond its end if the window was enlarged, and the returned size does not match its rows if it was shrunk.
 *
 * The window must have been created with the hint [GlfwWindowHint.ContextCreationApi]
 * set to [GlfwContextCreationApi.OSMesa].
 *
 * This function may be called from any thread. Access is not synchronized.
 *
 * @param window The window whose depth buffer to return.
 * @return The depth buffer. Its elements are valid until the window is destroyed.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws NoWindowContextGlfwException If the window was not created with such a context.
 * @throws PlatformErrorGlfwException If OSMesa failed to return the depth buffer, e.g. as the context has none.
 * @since GLFW 3.3
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwGetOSMesaDepthBuffer(window: GlfwWindowHandle): GlfwOSMesaDepthBuffer = memScoped {
  val width = alloc<IntVar>()
  val height = alloc<IntVar>()
  val bytesPerValue = alloc<IntVar>()
  val buffer = alloc<COpaquePointerVar>()
  val success = glfwCall {
    io.github.kotlinopenfoundation.glfw.cinterop.glfwGetOSMesaDepthBuffer(
      window.pointer, width.ptr, height.ptr, bytesPerValue.ptr, buffer.ptr
    )
  }
  check(GLFW_TRUE == success) { "GLFW returned no OSMesa depth buffer for window $window and reported no error" }

  val elements = checkNotNull(buffer.value) { "GLFW returned no OSMesa depth buffer for window $window" }
  GlfwOSMesaDepthBuffer(IntVector2(width.value, height.value), bytesPerValue.value, elements)
}
