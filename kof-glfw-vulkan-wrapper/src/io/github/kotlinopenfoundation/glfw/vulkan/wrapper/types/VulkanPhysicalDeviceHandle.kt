package io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types

import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.vulkan.cinterop.VkPhysicalDevice
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * Type-safe handle for a `VkPhysicalDevice`, which the application gets from `vkEnumeratePhysicalDevices`.
 *
 * It is valid until the application destroys the Vulkan instance the physical device belongs to.
 */
@OptIn(ExperimentalForeignApi::class)
inline value class VulkanPhysicalDeviceHandle @GlfwNativeInterop constructor(
  internal val pointer: VkPhysicalDevice
) {
  /** The native handle, for calling Vulkan functions. */
  @GlfwNativeInterop
  val nativePointer: VkPhysicalDevice get() = pointer
}
