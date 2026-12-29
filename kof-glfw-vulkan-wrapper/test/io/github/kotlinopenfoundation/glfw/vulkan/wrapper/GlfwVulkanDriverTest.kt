package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import io.github.kotlinopenfoundation.glfw.vulkan.wrapper.types.VulkanSurfaceHandle
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetFramebufferSize
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Tests with a real Vulkan driver; the cases a driver cannot produce on demand are in [GlfwVulkanTest]. */
class GlfwVulkanDriverTest {

  @Test
  fun `a queue family that supports presentation can present to the created surface`() = VulkanDriver.use { driver ->
    withSurface(driver) { _, surface ->
      assertTrue(driver.canPresent(presentingQueueFamilyOf(driver), surface))
    }
  }

  @Test
  fun `the created surface has the size of the window`() = VulkanDriver.use { driver ->
    // on Wayland a surface has no size until its swapchain defines one
    if (glfwGetPlatform() == GlfwPlatform.Wayland) return@use

    withSurface(driver) { window, surface ->
      val extent = driver.currentExtentOf(surface, presentingQueueFamilyOf(driver).physicalDevice)

      assertEquals(glfwGetFramebufferSize(window), extent)
    }
  }

  private fun withSurface(driver: VulkanDriver, test: (GlfwWindowHandle, VulkanSurfaceHandle) -> Unit) {
    val window = createHiddenWindow()
    val surface = glfwCreateWindowSurface(driver.instance, window)
    try {
      test(window, surface)
    } finally {
      driver.destroy(surface)
    }
  }

  private fun presentingQueueFamilyOf(driver: VulkanDriver): VulkanQueueFamily {
    val queueFamilies = driver.queueFamilies()
    return checkNotNull(
      queueFamilies.find { glfwGetPhysicalDevicePresentationSupport(driver.instance, it.physicalDevice, it.index) }
    ) { "GLFW reports presentation support for none of the queue families $queueFamilies" }
  }
}
