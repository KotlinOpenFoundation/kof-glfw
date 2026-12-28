package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.exception.ApiUnavailableGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NotInitializedGlfwException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GlfwVulkanTest {

  @Test
  fun `the required instance extensions are available exactly if Vulkan is supported`() = withGlfw {
    val extensionsAvailable = try {
      glfwGetRequiredInstanceExtensions()
      true
    } catch (vulkanUnavailable: ApiUnavailableGlfwException) {
      false
    }

    assertEquals(glfwVulkanSupported(), extensionsAvailable)
  }

  @Test
  fun `querying Vulkan support before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwVulkanSupported() }
  }

  @Test
  fun `querying the required instance extensions before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwGetRequiredInstanceExtensions() }
  }
}
