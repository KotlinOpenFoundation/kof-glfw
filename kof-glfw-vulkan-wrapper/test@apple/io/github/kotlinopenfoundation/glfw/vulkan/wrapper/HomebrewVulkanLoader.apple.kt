package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import io.github.kotlinopenfoundation.vulkan.cinterop.PFN_vkGetInstanceProcAddr
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.reinterpret
import platform.posix.RTLD_NOW
import platform.posix.dlopen
import platform.posix.dlsym

private const val HOMEBREW_VULKAN_LOADER = "/opt/homebrew/lib/libvulkan.1.dylib"

@OptIn(ExperimentalForeignApi::class)
internal actual fun homebrewVulkanLoader(): PFN_vkGetInstanceProcAddr? =
  dlopen(HOMEBREW_VULKAN_LOADER, RTLD_NOW)?.let { library -> dlsym(library, "vkGetInstanceProcAddr") }?.reinterpret()
