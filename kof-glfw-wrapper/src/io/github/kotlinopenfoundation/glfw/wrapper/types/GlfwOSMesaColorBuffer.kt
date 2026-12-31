package io.github.kotlinopenfoundation.glfw.wrapper.types

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * The color buffer OSMesa renders the content of a window to.
 *
 * @property size The size of the buffer, in pixels.
 * @property format The OSMesa pixel format of the buffer, e.g. `OSMESA_RGBA`.
 * @property nativePointer The pixels of the buffer, owned by GLFW.
 *   GLFW frees them when the window is destroyed,
 *   or its context is made current after its framebuffer size changed.
 * @since GLFW 3.3
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
data class GlfwOSMesaColorBuffer(
  val size: IntVector2,
  val format: Int,
  val nativePointer: COpaquePointer
)
