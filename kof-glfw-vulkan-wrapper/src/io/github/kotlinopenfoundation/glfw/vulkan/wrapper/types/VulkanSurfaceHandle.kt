package io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types

import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.vulkan.cinterop.VkSurfaceKHR
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * Type-safe handle for a `VkSurfaceKHR`, created by `glfwCreateWindowSurface`.
 *
 * The handle does not own the surface; the application must destroy it with `vkDestroySurfaceKHR`.
 */
@OptIn(ExperimentalForeignApi::class)
inline value class VulkanSurfaceHandle @GlfwNativeInterop constructor(
  internal val pointer: VkSurfaceKHR
) {
  /** The native handle, for calling Vulkan functions. */
  @GlfwNativeInterop
  val nativePointer: VkSurfaceKHR get() = pointer
}
