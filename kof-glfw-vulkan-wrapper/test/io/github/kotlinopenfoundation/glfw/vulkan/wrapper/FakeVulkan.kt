package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import cnames.structs.VkInstance_T
import cnames.structs.VkPhysicalDevice_T
import cnames.structs.VkSurfaceKHR_T
import io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint
import io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types.VulkanInstanceHandle
import io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types.VulkanPhysicalDeviceHandle
import io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types.VulkanQueueFamilyIndex
import io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types.VulkanSurfaceHandle
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.vulkan.cinterop.*
import kotlinx.cinterop.*

private const val UNKNOWN_WINDOW_HINT = -1

/**
 * Vulkan loader for tests, which makes them independent of the Vulkan support of the test machine.
 *
 * It supports the surface extensions of all platforms.
 * GLFW passes the Vulkan handles through without accessing them, so they are arbitrary addresses.
 */
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
internal object FakeVulkan {
  val instance = VulkanInstanceHandle(checkNotNull(0x10L.toCPointer<VkInstance_T>()))

  /** An instance in which creating surfaces fails with `VK_ERROR_OUT_OF_HOST_MEMORY`. */
  val instanceOutOfMemory = VulkanInstanceHandle(checkNotNull(0x20L.toCPointer<VkInstance_T>()))

  /** An instance in which creating a surface succeeds, but makes a failing GLFW call. */
  val instanceMisusingGlfw = VulkanInstanceHandle(checkNotNull(0x60L.toCPointer<VkInstance_T>()))

  val physicalDevice = VulkanPhysicalDeviceHandle(checkNotNull(0x30L.toCPointer<VkPhysicalDevice_T>()))

  /** The only queue family of [physicalDevice] that supports presentation. */
  val presentingQueueFamily = VulkanQueueFamilyIndex(1u)
  val nonPresentingQueueFamily = VulkanQueueFamilyIndex(2u)

  val surface = VulkanSurfaceHandle(checkNotNull(0x40L.toCPointer<VkSurfaceKHR_T>()))
  val surfaceOfCustomAllocator = VulkanSurfaceHandle(checkNotNull(0x50L.toCPointer<VkSurfaceKHR_T>()))

  /** A call of `vkDestroySurfaceKHR`. */
  data class SurfaceDestruction(val surface: VulkanSurfaceHandle, val allocator: CPointer<VkAllocationCallbacks>?)

  private val mutableSurfaceDestructions = mutableListOf<SurfaceDestruction>()

  /** The surfaces destroyed since the last [reset]. */
  val surfaceDestructions: List<SurfaceDestruction> get() = mutableSurfaceDestructions

  val instanceExtensions = listOf(
    "VK_KHR_surface",
    "VK_KHR_win32_surface",
    "VK_EXT_metal_surface",
    "VK_KHR_xlib_surface",
    "VK_KHR_xcb_surface",
    "VK_KHR_wayland_surface",
  )

  val loader: PFN_vkGetInstanceProcAddr = staticCFunction { _, functionName ->
    functionOf(functionName?.toKString().orEmpty())
  }

  /** A loader that finds no functions, like a broken Vulkan installation. */
  val emptyLoader: PFN_vkGetInstanceProcAddr = staticCFunction { _, _ -> null }

  fun reset() {
    mutableSurfaceDestructions.clear()
  }

  private fun functionOf(name: String): PFN_vkVoidFunction? = when {
    name == "vkEnumerateInstanceExtensionProperties" -> enumerateInstanceExtensions.reinterpret()
    name.endsWith("PresentationSupportKHR") -> getPresentationSupport.reinterpret()
    name.startsWith("vkCreate") && "Surface" in name -> createSurface.reinterpret()
    name == "vkDestroySurfaceKHR" -> destroySurface.reinterpret()
    else -> null
  }

  private val enumerateInstanceExtensions =
    staticCFunction { _: CPointer<ByteVar>?, count: CPointer<UIntVar>?, properties: CPointer<VkExtensionProperties>? ->
      properties?.let(::writeInstanceExtensions)
      count?.pointed?.value = instanceExtensions.size.toUInt()
      VK_SUCCESS
    }

  private fun writeInstanceExtensions(properties: CPointer<VkExtensionProperties>) {
    instanceExtensions.forEachIndexed { index, name ->
      val nullTerminatedName = name.encodeToByteArray() + 0
      nullTerminatedName.forEachIndexed { position, byte -> properties[index].extensionName[position] = byte }
    }
  }

  /** All `vkGetPhysicalDevice*PresentationSupportKHR` functions start with these parameters; the others are ignored. */
  private val getPresentationSupport = staticCFunction { _: VkPhysicalDevice?, queueFamilyIndex: UInt ->
    if (queueFamilyIndex == presentingQueueFamily.value) VK_TRUE else VK_FALSE
  }

  /** All `vkCreate*Surface*` functions have these parameters, the create info being platform-specific. */
  private val createSurface =
    staticCFunction { instance: VkInstance?, _: COpaquePointer?, allocator: CPointer<VkAllocationCallbacks>?,
                      createdSurface: CPointer<VkSurfaceKHRVar>? ->
      if (instance == instanceOutOfMemory.nativePointer) {
        VK_ERROR_OUT_OF_HOST_MEMORY
      } else {
        if (instance == instanceMisusingGlfw.nativePointer) glfwWindowHint(UNKNOWN_WINDOW_HINT, 0)
        createdSurface?.pointed?.value =
          (if (allocator == null) surface else surfaceOfCustomAllocator).nativePointer
        VK_SUCCESS
      }
    }

  private val destroySurface =
    staticCFunction { _: VkInstance?, surface: VkSurfaceKHR?, allocator: CPointer<VkAllocationCallbacks>? ->
      surface?.let { mutableSurfaceDestructions += SurfaceDestruction(VulkanSurfaceHandle(it), allocator) }
      Unit
    }
}
