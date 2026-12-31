package io.github.kotlinopenfoundation.glfw.wrapper.types

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * The depth buffer OSMesa uses for rendering the content of a window.
 *
 * @property size The size of the buffer, in pixels.
 * @property bytesPerValue The number of bytes per element of the buffer.
 * @property nativePointer The elements of the buffer, owned by OSMesa, which frees them when the window is destroyed.
 * @since GLFW 3.3
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
data class GlfwOSMesaDepthBuffer(
  val size: IntVector2,
  val bytesPerValue: Int,
  val nativePointer: COpaquePointer
)
