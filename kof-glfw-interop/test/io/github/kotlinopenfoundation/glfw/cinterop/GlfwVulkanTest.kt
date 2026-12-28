package io.github.kotlinopenfoundation.glfw.cinterop

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.toKString
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Names of the Vulkan functions GLFW requested from the loader of the test, whose C function cannot capture state. */
private val requestedFunctionNames = mutableListOf<String?>()

@OptIn(ExperimentalForeignApi::class)
class GlfwVulkanTest {

  @AfterTest
  fun cleanUp() {
    glfwTerminate()
    glfwInitVulkanLoader(null)
    glfwGetError(null)
    requestedFunctionNames.clear()
  }

  @Test
  fun `the Vulkan loader function set before initialization is used by GLFW`() {
    glfwInitVulkanLoader(staticCFunction { _, functionName ->
      requestedFunctionNames += functionName?.toKString()
      null
    })
    assertEquals(GLFW_TRUE, glfwInit())

    glfwGetInstanceProcAddress(null, "vkCreateInstance")

    // GLFW gives up, as it needs this function first
    assertEquals(listOf<String?>("vkEnumerateInstanceExtensionProperties"), requestedFunctionNames)
  }
}
