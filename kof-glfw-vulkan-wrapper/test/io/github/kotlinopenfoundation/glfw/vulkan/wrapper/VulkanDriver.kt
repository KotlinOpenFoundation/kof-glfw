package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetRequiredInstanceExtensions
import io.github.kotlinopenfoundation.glfw.wrapper.glfwInit
import io.github.kotlinopenfoundation.glfw.wrapper.glfwTerminate
import io.github.kotlinopenfoundation.glfw.wrapper.glfwVulkanSupported
import io.github.kotlinopenfoundation.vulkan.wrapper.VulkanNativeInterop
import io.github.kotlinopenfoundation.vulkan.wrapper.constants.VK_KHR_PORTABILITY_ENUMERATION_EXTENSION_NAME
import io.github.kotlinopenfoundation.vulkan.wrapper.enums.VulkanInstanceCreateFlags
import io.github.kotlinopenfoundation.vulkan.wrapper.functions.vkCreateInstance
import io.github.kotlinopenfoundation.vulkan.wrapper.functions.vkDestroyInstance
import io.github.kotlinopenfoundation.vulkan.wrapper.functions.vkEnumeratePhysicalDevices
import io.github.kotlinopenfoundation.vulkan.wrapper.functions.vkGetPhysicalDeviceQueueFamilyProperties
import io.github.kotlinopenfoundation.vulkan.wrapper.handles.VulkanInstanceHandle
import io.github.kotlinopenfoundation.vulkan.wrapper.handles.VulkanPhysicalDeviceHandle
import io.github.kotlinopenfoundation.vulkan.wrapper.indices.VulkanQueueFamilyIndex
import io.github.kotlinopenfoundation.vulkan.wrapper.loader.VulkanLoader
import io.github.kotlinopenfoundation.vulkan.wrapper.structs.VulkanInstanceCreateInfo
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.reinterpret
import platform.posix.getenv
import kotlin.experimental.ExperimentalNativeApi

/** Set in CI, where skipping the driver tests would hide that the Vulkan driver is not installed correctly. */
private const val REQUIRE_VULKAN_VARIABLE = "KOF_REQUIRE_VULKAN"

/** A queue family of [physicalDevice]. */
internal data class VulkanQueueFamily(val physicalDevice: VulkanPhysicalDeviceHandle, val index: VulkanQueueFamilyIndex)

/**
 * The Vulkan driver of the test machine, called through the Vulkan loader that GLFW uses.
 *
 * @param instance An instance with the extensions GLFW requires.
 */
internal class VulkanDriver private constructor(val instance: VulkanInstanceHandle) {

  /** The queue families of all physical devices. */
  fun queueFamilies(): List<VulkanQueueFamily> = vkEnumeratePhysicalDevices(instance).flatMap { physicalDevice ->
    vkGetPhysicalDeviceQueueFamilyProperties(physicalDevice).indices.map { index ->
      VulkanQueueFamily(physicalDevice, VulkanQueueFamilyIndex(index.toUInt()))
    }
  }

  companion object {

    /**
     * Runs [test] with GLFW initialized and the Vulkan driver of the test machine.
     *
     * Without a driver the test is skipped, or fails if the environment variable `KOF_REQUIRE_VULKAN` is set.
     */
    @OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
    fun use(test: (VulkanDriver) -> Unit) {
      glfwInitVulkanLoader(homebrewVulkanLoader())
      try {
        glfwInit()
        if (isAvailable()) useAvailable(test)
      } finally {
        glfwTerminate()
        glfwInitVulkanLoader(null)
      }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun isAvailable(): Boolean {
      // a loader without a driver supports no surface extensions, so GLFW requires none
      val available = glfwVulkanSupported() && glfwGetRequiredInstanceExtensions().isNotEmpty()
      if (!available) {
        check(getenv(REQUIRE_VULKAN_VARIABLE) == null) {
          "No Vulkan driver was found, but $REQUIRE_VULKAN_VARIABLE is set (loader found: ${glfwVulkanSupported()})"
        }
        println("Test skipped, as no Vulkan driver was found")
      }
      return available
    }

    private fun useAvailable(test: (VulkanDriver) -> Unit) {
      val driver = VulkanDriver(createInstance())
      try {
        test(driver)
      } finally {
        vkDestroyInstance(driver.instance)
      }
    }

    @OptIn(ExperimentalNativeApi::class)
    private fun createInstance(): VulkanInstanceHandle {
      // the loader hides drivers that do not fully conform to Vulkan, like MoltenVK on macOS, unless asked for them
      val needsPortabilityDrivers = Platform.osFamily == OsFamily.MACOSX
      val portabilityExtensions =
        if (needsPortabilityDrivers) listOf(VK_KHR_PORTABILITY_ENUMERATION_EXTENSION_NAME) else emptyList()
      val createInfo = VulkanInstanceCreateInfo(
        flags =
          if (needsPortabilityDrivers) VulkanInstanceCreateFlags.EnumeratePortability
          else VulkanInstanceCreateFlags.None,
        enabledExtensionNames = glfwGetRequiredInstanceExtensions() + portabilityExtensions
      )

      return vkCreateInstance(loaderOfGlfw(), createInfo)
    }

    /** `VulkanLoader.open()` would not find the loader that CI puts next to the test binaries on Windows. */
    @OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class, VulkanNativeInterop::class)
    private fun loaderOfGlfw(): VulkanLoader {
      val getInstanceProcAddr = checkNotNull(glfwGetInstanceProcAddress(null, "vkGetInstanceProcAddr")) {
        "vkGetInstanceProcAddr is not available"
      }
      return VulkanLoader(getInstanceProcAddr.reinterpret())
    }
  }
}
