package io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types

import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.vulkan.cinterop.VkInstance
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * Type-safe handle for a `VkInstance`, which the application creates with `vkCreateInstance`.
 *
 * The handle does not own the instance; it is valid until the application destroys the instance.
 */
@OptIn(ExperimentalForeignApi::class)
inline value class VulkanInstanceHandle @GlfwNativeInterop constructor(
  internal val pointer: VkInstance
) {
  /** The native handle, for calling Vulkan functions. */
  @GlfwNativeInterop
  val nativePointer: VkInstance get() = pointer
}
