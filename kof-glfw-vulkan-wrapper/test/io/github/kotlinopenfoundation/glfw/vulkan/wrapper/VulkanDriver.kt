package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types.VulkanInstanceHandle
import io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types.VulkanPhysicalDeviceHandle
import io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types.VulkanQueueFamilyIndex
import io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types.VulkanSurfaceHandle
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetRequiredInstanceExtensions
import io.github.kotlinopenfoundation.glfw.wrapper.glfwInit
import io.github.kotlinopenfoundation.glfw.wrapper.glfwTerminate
import io.github.kotlinopenfoundation.glfw.wrapper.glfwVulkanSupported
import io.github.kotlinopenfoundation.vulkan.cinterop.*
import kotlinx.cinterop.*
import platform.posix.getenv
import kotlin.experimental.ExperimentalNativeApi

/** Set in CI, where skipping the driver tests would hide that the Vulkan driver is not installed correctly. */
private const val REQUIRE_VULKAN_VARIABLE = "KOF_REQUIRE_VULKAN"

/** A queue family of [physicalDevice]. */
internal data class VulkanQueueFamily(val physicalDevice: VulkanPhysicalDeviceHandle, val index: VulkanQueueFamilyIndex)

/**
 * The Vulkan driver of the test machine, called through the function addresses GLFW returns.
 *
 * @param instance An instance with the extensions GLFW requires.
 */
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
internal class VulkanDriver private constructor(val instance: VulkanInstanceHandle) {

  /** The queue families of all physical devices. */
  fun queueFamilies(): List<VulkanQueueFamily> = physicalDevices().flatMap { physicalDevice ->
    (0u until queueFamilyCountOf(physicalDevice)).map { index ->
      VulkanQueueFamily(physicalDevice, VulkanQueueFamilyIndex(index))
    }
  }

  fun canPresent(queueFamily: VulkanQueueFamily, surface: VulkanSurfaceHandle): Boolean = memScoped {
    val getSurfaceSupport: PFN_vkGetPhysicalDeviceSurfaceSupportKHR =
      functionOf(instance, "vkGetPhysicalDeviceSurfaceSupportKHR").reinterpret()
    val supported = alloc<VkBool32Var>()

    val result = getSurfaceSupport(
      queueFamily.physicalDevice.nativePointer, queueFamily.index.value, surface.nativePointer, supported.ptr
    )

    checkSuccess(result, "vkGetPhysicalDeviceSurfaceSupportKHR")
    supported.value == VK_TRUE
  }

  fun currentExtentOf(
    surface: VulkanSurfaceHandle, physicalDevice: VulkanPhysicalDeviceHandle
  ): IntVector2 = memScoped {
    val getSurfaceCapabilities: PFN_vkGetPhysicalDeviceSurfaceCapabilitiesKHR =
      functionOf(instance, "vkGetPhysicalDeviceSurfaceCapabilitiesKHR").reinterpret()
    val capabilities = alloc<VkSurfaceCapabilitiesKHR>()

    val result = getSurfaceCapabilities(physicalDevice.nativePointer, surface.nativePointer, capabilities.ptr)

    checkSuccess(result, "vkGetPhysicalDeviceSurfaceCapabilitiesKHR")
    capabilities.currentExtent.run { IntVector2(width.toInt(), height.toInt()) }
  }

  fun destroy(surface: VulkanSurfaceHandle) {
    val destroySurface: PFN_vkDestroySurfaceKHR = functionOf(instance, "vkDestroySurfaceKHR").reinterpret()
    destroySurface(instance.nativePointer, surface.nativePointer, null)
  }

  private fun destroyInstance() {
    val destroyInstance: PFN_vkDestroyInstance = functionOf(instance, "vkDestroyInstance").reinterpret()
    destroyInstance(instance.nativePointer, null)
  }

  private fun physicalDevices(): List<VulkanPhysicalDeviceHandle> = memScoped {
    val enumeratePhysicalDevices: PFN_vkEnumeratePhysicalDevices =
      functionOf(instance, "vkEnumeratePhysicalDevices").reinterpret()
    val count = alloc<UIntVar>()
    checkSuccess(enumeratePhysicalDevices(instance.nativePointer, count.ptr, null), "vkEnumeratePhysicalDevices")
    val devices = allocArray<VkPhysicalDeviceVar>(count.value.toInt())
    checkSuccess(enumeratePhysicalDevices(instance.nativePointer, count.ptr, devices), "vkEnumeratePhysicalDevices")

    (0 until count.value.toInt()).map { index ->
      VulkanPhysicalDeviceHandle(checkNotNull(devices[index]) { "Physical device $index is null" })
    }
  }

  private fun queueFamilyCountOf(physicalDevice: VulkanPhysicalDeviceHandle): UInt = memScoped {
    val getQueueFamilyProperties: PFN_vkGetPhysicalDeviceQueueFamilyProperties =
      functionOf(instance, "vkGetPhysicalDeviceQueueFamilyProperties").reinterpret()
    val count = alloc<UIntVar>()
    getQueueFamilyProperties(physicalDevice.nativePointer, count.ptr, null)
    count.value
  }

  companion object {

    /**
     * Runs [test] with GLFW initialized and the Vulkan driver of the test machine.
     *
     * Without a driver the test is skipped, or fails if the environment variable `KOF_REQUIRE_VULKAN` is set.
     */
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
        driver.destroyInstance()
      }
    }

    @OptIn(ExperimentalNativeApi::class)
    private fun createInstance(): VulkanInstanceHandle = memScoped {
      val createInstance: PFN_vkCreateInstance = functionOf(instance = null, "vkCreateInstance").reinterpret()
      // the loader hides drivers that do not fully conform to Vulkan, like MoltenVK on macOS, unless asked for them
      val needsPortabilityDrivers = Platform.osFamily == OsFamily.MACOSX
      val portabilityExtensions =
        if (needsPortabilityDrivers) listOf(VK_KHR_PORTABILITY_ENUMERATION_EXTENSION_NAME) else emptyList()
      val extensions = glfwGetRequiredInstanceExtensions() + portabilityExtensions
      val createInfo = cValue<VkInstanceCreateInfo> {
        sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO
        flags = if (needsPortabilityDrivers) VK_INSTANCE_CREATE_ENUMERATE_PORTABILITY_BIT_KHR else 0u
        enabledExtensionCount = extensions.size.toUInt()
        ppEnabledExtensionNames = extensions.toCStringArray(memScope)
      }
      val instance = alloc<VkInstanceVar>()

      checkSuccess(createInstance(createInfo.ptr, null, instance.ptr), "vkCreateInstance")
      VulkanInstanceHandle(checkNotNull(instance.value) { "vkCreateInstance succeeded, but returned no instance" })
    }

    private fun functionOf(instance: VulkanInstanceHandle?, name: String): PFN_vkVoidFunction =
      checkNotNull(glfwGetInstanceProcAddress(instance, name)) { "$name is not available" }

    private fun checkSuccess(result: VkResult, functionName: String) {
      check(result == VK_SUCCESS) { "$functionName failed with the VkResult $result" }
    }
  }
}
