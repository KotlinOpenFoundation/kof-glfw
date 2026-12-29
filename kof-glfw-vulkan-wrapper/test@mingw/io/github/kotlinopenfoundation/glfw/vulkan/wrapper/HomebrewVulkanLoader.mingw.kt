package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import io.github.kotlinopenfoundation.vulkan.cinterop.PFN_vkGetInstanceProcAddr
import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
internal actual fun homebrewVulkanLoader(): PFN_vkGetInstanceProcAddr? = null
