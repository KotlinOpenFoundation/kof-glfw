package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_TRUE
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.exception.ApiUnavailableGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NotInitializedGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformErrorGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetRequiredInstanceExtensions
import io.github.kotlinopenfoundation.glfw.wrapper.glfwInit
import io.github.kotlinopenfoundation.glfw.wrapper.glfwNativeCall
import io.github.kotlinopenfoundation.glfw.wrapper.glfwNativeCreationCall
import io.github.kotlinopenfoundation.glfw.wrapper.glfwVulkanSupported
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwInitHint
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import io.github.kotlinopenfoundation.vulkan.cinterop.*
import io.github.kotlinopenfoundation.vulkan.wrapper.VulkanNativeInterop
import io.github.kotlinopenfoundation.vulkan.wrapper.functions.vkCreateInstance
import io.github.kotlinopenfoundation.vulkan.wrapper.functions.vkDestroySurfaceKHR
import io.github.kotlinopenfoundation.vulkan.wrapper.handles.VulkanInstanceHandle
import io.github.kotlinopenfoundation.vulkan.wrapper.handles.VulkanPhysicalDeviceHandle
import io.github.kotlinopenfoundation.vulkan.wrapper.handles.VulkanSurfaceHandle
import io.github.kotlinopenfoundation.vulkan.wrapper.indices.VulkanQueueFamilyIndex
import io.github.kotlinopenfoundation.vulkan.wrapper.loader.VulkanLoader
import kotlinx.cinterop.*

// GLFW reference: https://www.glfw.org/docs/3.4/group__vulkan.html
// glfwInitVulkanLoader: https://www.glfw.org/docs/3.4/group__init.html
// Functions without Vulkan types (glfwVulkanSupported, glfwGetRequiredInstanceExtensions) are in kof-glfw-wrapper.

/**
 * Sets the `vkGetInstanceProcAddr` function that GLFW uses for all Vulkan related entry point queries.
 *
 * This is mostly useful on macOS, if the Vulkan loader is in a location where GLFW cannot find it,
 * or if the application is linked with the static library version of the loader.
 *
 * By default, or if [loader] is `null`, GLFW loads the Vulkan loader dynamically by its standard name.
 *
 * The function is never reset by GLFW, but it only takes effect at the next [glfwInit].
 * As GLFW uses it again after every [glfwInit], it must stay valid
 * until the library is terminated and another loader or `null` is set.
 *
 * Can be called before GLFW is initialized.
 *
 * This function must only be called from the main thread.
 *
 * @param loader The address of the function to use, or `null` for the default.
 * @since GLFW 3.4
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwInitVulkanLoader(loader: PFN_vkGetInstanceProcAddr?) {
  glfwNativeCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwInitVulkanLoader(loader) }
}

/**
 * Returns the address of the specified Vulkan core or extension function for the specified instance.
 *
 * Without an instance it can return any function exported from the Vulkan loader, including at least
 * `vkEnumerateInstanceExtensionProperties`, `vkEnumerateInstanceLayerProperties`, `vkCreateInstance`
 * and `vkGetInstanceProcAddr`.
 *
 * It is equivalent to calling `vkGetInstanceProcAddr`
 * with a platform-specific query of the Vulkan loader as a fallback.
 *
 * The bindings contain no Vulkan functions, only their pointer types (`PFN_vkCreateInstance`, ...),
 * to which the returned address has to be converted with `reinterpret()`.
 * The address is valid until the library is terminated.
 *
 * This function may be called from any thread.
 *
 * @param instance The Vulkan instance to query, or `null` to retrieve functions related to instance creation.
 * @param procName The ASCII-encoded name of the function.
 * @return The address of the function, or `null` if the function is not available.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws ApiUnavailableGlfwException If Vulkan is not available, see [glfwVulkanSupported].
 * @since GLFW 3.2
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class, VulkanNativeInterop::class)
fun glfwGetInstanceProcAddress(instance: VulkanInstanceHandle?, procName: String): PFN_vkVoidFunction? =
  glfwNativeCall {
    io.github.kotlinopenfoundation.glfw.cinterop.glfwGetInstanceProcAddress(instance?.nativePointer, procName)
  }

/**
 * Returns the Vulkan loader that GLFW uses, for creating an instance with [vkCreateInstance].
 *
 * GLFW has no such function; this one wraps the `vkGetInstanceProcAddr` function
 * returned by [glfwGetInstanceProcAddress].
 * Unlike [VulkanLoader.open], it also finds a loader set with [glfwInitVulkanLoader].
 *
 * The loader and the instances created with it must not be used after the library is terminated,
 * as GLFW may unload the Vulkan loader.
 *
 * This function may be called from any thread.
 *
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws ApiUnavailableGlfwException If Vulkan is not available, see [glfwVulkanSupported].
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class, VulkanNativeInterop::class)
fun glfwGetVulkanLoader(): VulkanLoader {
  val getInstanceProcAddr = checkNotNull(glfwGetInstanceProcAddress(null, "vkGetInstanceProcAddr")) {
    "GLFW found a Vulkan loader, but returned no vkGetInstanceProcAddr"
  }
  return VulkanLoader(getInstanceProcAddr.reinterpret())
}

/**
 * Returns whether the specified queue family of the specified physical device supports presentation
 * to the platform GLFW was built for.
 *
 * On macOS it always returns `true`, as the underlying Vulkan extensions have no query for it.
 *
 * This function may be called from any thread.
 * For synchronization details of Vulkan objects, see the Vulkan specification.
 *
 * @param instance The instance that the physical device belongs to,
 *   created with the extensions returned by [glfwGetRequiredInstanceExtensions].
 * @param physicalDevice The physical device that the queue family belongs to.
 * @param queueFamilyIndex The index of the queue family to query.
 * @return `true` if the queue family supports presentation, `false` otherwise.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws ApiUnavailableGlfwException If Vulkan or the required instance extensions are not available.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.2
 */
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class, VulkanNativeInterop::class)
fun glfwGetPhysicalDevicePresentationSupport(
  instance: VulkanInstanceHandle,
  physicalDevice: VulkanPhysicalDeviceHandle,
  queueFamilyIndex: VulkanQueueFamilyIndex
): Boolean = GLFW_TRUE == glfwNativeCall {
  io.github.kotlinopenfoundation.glfw.cinterop.glfwGetPhysicalDevicePresentationSupport(
    instance.nativePointer, physicalDevice.nativePointer, queueFamilyIndex.vulkanValue
  )
}

/**
 * Creates a Vulkan surface for the specified window.
 *
 * The window must have been created with [GlfwWindowHint.ClientApi] set to `GlfwClientApi.NoApi`.
 *
 * The surface must be destroyed with [vkDestroySurfaceKHR] before the window and the instance;
 * GLFW does not destroy it.
 *
 * On macOS this function creates a `CAMetalLayer` and sets it for the content view of the window,
 * which MoltenVK requires.
 * On X11 GLFW prefers the `VK_KHR_xcb_surface` extension to `VK_KHR_xlib_surface`,
 * unless [GlfwInitHint.X11XcbVulkanSurface] is set to `false`.
 *
 * This function may be called from any thread.
 * For synchronization details of Vulkan objects, see the Vulkan specification.
 *
 * @param instance The Vulkan instance to create the surface in,
 *   created with the extensions returned by [glfwGetRequiredInstanceExtensions].
 * @param window The window to create the surface for.
 * @return The created surface.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws ApiUnavailableGlfwException If Vulkan or the required instance extensions are not available.
 * @throws InvalidValueGlfwException If the window has a client API.
 * @throws PlatformErrorGlfwException If Vulkan failed to create the surface, in which case the message describes
 *   the `VkResult`, or if a platform-specific error occurred before.
 * @since GLFW 3.2
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwCreateWindowSurface(instance: VulkanInstanceHandle, window: GlfwWindowHandle): VulkanSurfaceHandle =
  createWindowSurface(instance, window, allocator = null)

/**
 * Variant of [glfwCreateWindowSurface] for surfaces whose memory is allocated by [allocator].
 *
 * The surface must be destroyed with a compatible allocator, which [vkDestroySurfaceKHR] does not support.
 * Call the function returned by [glfwGetInstanceProcAddress] instead.
 *
 * @param instance The Vulkan instance to create the surface in,
 *   created with the extensions returned by [glfwGetRequiredInstanceExtensions].
 * @param window The window to create the surface for.
 * @param allocator The Vulkan allocator to use.
 * @return The created surface.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws ApiUnavailableGlfwException If Vulkan or the required instance extensions are not available.
 * @throws InvalidValueGlfwException If the window has a client API.
 * @throws PlatformErrorGlfwException If Vulkan failed to create the surface, in which case the message describes
 *   the `VkResult`, or if a platform-specific error occurred before.
 * @since GLFW 3.2
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun glfwCreateWindowSurface(
  instance: VulkanInstanceHandle,
  window: GlfwWindowHandle,
  allocator: CPointer<VkAllocationCallbacks>
): VulkanSurfaceHandle = createWindowSurface(instance, window, allocator)

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class, VulkanNativeInterop::class)
private fun createWindowSurface(
  instance: VulkanInstanceHandle,
  window: GlfwWindowHandle,
  allocator: CPointer<VkAllocationCallbacks>?
): VulkanSurfaceHandle = memScoped {
  val surface = alloc<VkSurfaceKHRVar>()
  var result = VK_SUCCESS
  val createdSurface = glfwNativeCreationCall(release = { destroySurface(instance, it, allocator) }) {
    result = io.github.kotlinopenfoundation.glfw.cinterop.glfwCreateWindowSurface(
      instance.nativePointer, window.nativePointer, allocator, surface.ptr
    )
    surface.value.takeIf { result == VK_SUCCESS }
  }
  VulkanSurfaceHandle(
    checkNotNull(createdSurface) {
      "No surface of $window was created, but without a GLFW error; the VkResult is $result"
    }
  )
}

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class, VulkanNativeInterop::class)
private fun destroySurface(
  instance: VulkanInstanceHandle,
  surface: VkSurfaceKHR,
  allocator: CPointer<VkAllocationCallbacks>?
) {
  val destroySurface: PFN_vkDestroySurfaceKHR =
    checkNotNull(glfwGetInstanceProcAddress(instance, "vkDestroySurfaceKHR")) {
      "vkDestroySurfaceKHR is not available, so $surface of $instance is not destroyed"
    }.reinterpret()
  destroySurface(instance.nativePointer, surface, allocator)
}
