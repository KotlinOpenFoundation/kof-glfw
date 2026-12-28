package io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types

/**
 * Index of a queue family of a Vulkan physical device.
 *
 * @param value The position of the queue family in the result of `vkGetPhysicalDeviceQueueFamilyProperties`.
 */
inline value class VulkanQueueFamilyIndex(val value: UInt)
