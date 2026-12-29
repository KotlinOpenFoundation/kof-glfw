package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import io.github.kotlinopenfoundation.vulkan.cinterop.PFN_vkGetInstanceProcAddr
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * The Vulkan loader installed by Homebrew on macOS, which GLFW does not find on its own,
 * or `null` if it is not installed or on other platforms.
 */
@OptIn(ExperimentalForeignApi::class)
internal expect fun homebrewVulkanLoader(): PFN_vkGetInstanceProcAddr?
