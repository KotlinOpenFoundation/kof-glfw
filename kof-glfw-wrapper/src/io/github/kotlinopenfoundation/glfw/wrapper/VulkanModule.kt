package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.exception.ApiUnavailableGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NotInitializedGlfwException
import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_TRUE
import kotlinx.cinterop.*

// GLFW reference: https://www.glfw.org/docs/3.4/group__vulkan.html
// The functions taking Vulkan types are in the separate module kof-glfw-vulkan-wrapper,
// so that only applications using Vulkan depend on the Vulkan bindings.

/**
 * Returns whether the Vulkan loader and any minimally functional ICD have been found.
 *
 * The availability of a Vulkan loader and even an ICD does not by itself guarantee that
 * surface creation or even instance creation is possible. Call [glfwGetRequiredInstanceExtensions]
 * to check whether the extensions necessary for Vulkan surface creation are available.
 *
 * This function may be called from any thread.
 *
 * @return `true` if Vulkan is minimally available, `false` otherwise.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws ApiUnavailableGlfwException If a Vulkan loader was found but is broken, e.g. lacks a required function.
 * @since GLFW 3.2
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwVulkanSupported(): Boolean =
  GLFW_TRUE == glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwVulkanSupported() }

/**
 * Returns the names of Vulkan instance extensions required by GLFW for creating
 * Vulkan surfaces for GLFW windows.
 *
 * If successful, the list will always contain `VK_KHR_surface`, so if you don't require
 * any additional extensions, you can pass this list directly to the `VkInstanceCreateInfo` struct.
 *
 * Before adding other extensions, check that they are not in the list already,
 * as specifying an extension more than once is an error and future GLFW versions may require more extensions.
 *
 * This function may be called from any thread.
 *
 * @return A list of extension names required by GLFW, empty if Vulkan is available
 *   but GLFW does not support creating window surfaces with it, e.g. on headless systems.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws ApiUnavailableGlfwException If Vulkan is not available.
 * @since GLFW 3.2
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetRequiredInstanceExtensions(): List<String> = memScoped {
  val count = alloc<UIntVar>()
  val names = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetRequiredInstanceExtensions(count.ptr) }
    ?: return emptyList()
  (0 until count.value.toInt()).map { index ->
    checkNotNull(names[index]) { "GLFW returned a null Vulkan instance extension at index $index" }.toKString()
  }
}
