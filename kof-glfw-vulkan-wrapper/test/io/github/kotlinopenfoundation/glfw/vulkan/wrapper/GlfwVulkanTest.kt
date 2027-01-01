package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.exception.ApiUnavailableGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NotInitializedGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformErrorGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwInitHint
import io.github.kotlinopenfoundation.vulkan.cinterop.PFN_vkGetInstanceProcAddr
import io.github.kotlinopenfoundation.vulkan.cinterop.VkAllocationCallbacks
import io.github.kotlinopenfoundation.vulkan.wrapper.VulkanNativeInterop
import io.github.kotlinopenfoundation.vulkan.wrapper.indices.VulkanQueueFamilyIndex
import kotlinx.cinterop.COpaque
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlin.experimental.ExperimentalNativeApi
import kotlin.test.*

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwVulkanTest {

  private val allocator = FailingAllocator()

  @AfterTest
  fun restoreDefaults() {
    allocator.failsToDeallocate = false
    glfwTerminate()
    glfwInitAllocator<COpaque>(null)
    FakeVulkan.reset()
    glfwInitVulkanLoader(null)
    glfwInitHint(GlfwInitHint.Platform, null)
  }

  @Test
  fun `GLFW uses the Vulkan loader set before initialization`() {
    initGlfwWith(FakeVulkan.loader)

    assertEquals<COpaquePointer?>(FakeVulkan.loader, glfwGetInstanceProcAddress(null, "vkGetInstanceProcAddr"))
  }

  @Test
  fun `the address of a function unknown to the Vulkan loader is null`() {
    initGlfwWith(FakeVulkan.loader)

    assertNull(glfwGetInstanceProcAddress(FakeVulkan.instance, "vkUnknownFunction"))
  }

  @Test
  fun `querying Vulkan support with a broken Vulkan loader throws ApiUnavailableGlfwException`() {
    initGlfwWith(FakeVulkan.emptyLoader)

    assertFailsWith<ApiUnavailableGlfwException> { glfwVulkanSupported() }
  }

  @Test
  fun `querying a function address without Vulkan throws ApiUnavailableGlfwException`() {
    initGlfwWith(FakeVulkan.emptyLoader)

    assertFailsWith<ApiUnavailableGlfwException> { glfwGetInstanceProcAddress(null, "vkCreateInstance") }
  }

  @Test
  fun `querying a function address before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwGetInstanceProcAddress(null, "vkCreateInstance") }
  }

  @Test
  @OptIn(VulkanNativeInterop::class)
  fun `the returned Vulkan loader is the one GLFW uses`() {
    initGlfwWith(FakeVulkan.loader)

    assertEquals(FakeVulkan.loader, glfwGetVulkanLoader().vkGetInstanceProcAddr)
  }

  @Test
  fun `getting the Vulkan loader without Vulkan throws ApiUnavailableGlfwException`() {
    initGlfwWith(FakeVulkan.emptyLoader)

    assertFailsWith<ApiUnavailableGlfwException> { glfwGetVulkanLoader() }
  }

  @Test
  fun `getting the Vulkan loader before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwGetVulkanLoader() }
  }

  @Test
  fun `a queue family that can present supports presentation`() {
    initGlfwWith(FakeVulkan.loader)

    assertTrue(presentationSupportOf(FakeVulkan.presentingQueueFamily))
  }

  @Test
  @OptIn(ExperimentalNativeApi::class)
  fun `a queue family that cannot present does not support presentation`() {
    // GLFW does not query Vulkan on macOS, where every queue family can present
    if (Platform.osFamily == OsFamily.MACOSX) return
    initGlfwWith(FakeVulkan.loader)

    assertFalse(presentationSupportOf(FakeVulkan.nonPresentingQueueFamily))
  }

  @Test
  fun `querying presentation support without surface extensions throws ApiUnavailableGlfwException`() {
    // the Null platform supports no surface extensions
    glfwInitHint(GlfwInitHint.Platform, GlfwPlatform.Null)
    initGlfwWith(FakeVulkan.loader)

    assertFailsWith<ApiUnavailableGlfwException> { presentationSupportOf(FakeVulkan.presentingQueueFamily) }
  }

  @Test
  fun `querying presentation support before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { presentationSupportOf(FakeVulkan.presentingQueueFamily) }
  }

  @Test
  fun `the surface created by Vulkan is returned`() {
    initGlfwWith(FakeVulkan.loader)

    val surface = glfwCreateWindowSurface(FakeVulkan.instance, createHiddenWindow())

    assertEquals(FakeVulkan.surface, surface)
  }

  @Test
  fun `the allocator is passed to Vulkan when creating a surface`() = memScoped {
    initGlfwWith(FakeVulkan.loader)

    val surface = glfwCreateWindowSurface(
      FakeVulkan.instance, createHiddenWindow(), alloc<VkAllocationCallbacks>().ptr
    )

    assertEquals(FakeVulkan.surfaceOfCustomAllocator, surface)
  }

  @Test
  fun `a surface creation failed by Vulkan throws PlatformErrorGlfwException`() {
    initGlfwWith(FakeVulkan.loader)
    val window = createHiddenWindow()

    assertFailsWith<PlatformErrorGlfwException> { glfwCreateWindowSurface(FakeVulkan.instanceOutOfMemory, window) }
  }

  @Test
  fun `creating a surface of a window with a client API throws InvalidValueGlfwException`() {
    initGlfwWith(FakeVulkan.loader)
    val window = createHiddenWindow(GlfwClientApi.OpenGL)

    assertFailsWith<InvalidValueGlfwException> { glfwCreateWindowSurface(FakeVulkan.instance, window) }
  }

  @Test
  fun `creating a surface without Vulkan throws ApiUnavailableGlfwException`() {
    initGlfwWith(FakeVulkan.emptyLoader)
    val window = createHiddenWindow()

    assertFailsWith<ApiUnavailableGlfwException> { glfwCreateWindowSurface(FakeVulkan.instance, window) }
  }

  @Test
  fun `the created surface is returned although GLFW reported an error`() {
    initGlfwWith(FakeVulkan.loader)

    val surface = glfwCreateWindowSurface(FakeVulkan.instanceMisusingGlfw, createHiddenWindow())

    assertEquals(FakeVulkan.surface, surface)
    assertEquals(emptyList(), FakeVulkan.surfaceDestructions)
  }

  @Test
  fun `the created surface is destroyed if the GLFW allocator fails during the creation`() {
    glfwInitAllocator(allocator)
    initGlfwWith(FakeVulkan.loader)
    val window = createHiddenWindow()
    allocator.failsToDeallocate = true

    val failure = assertFailsWith<IllegalStateException> { glfwCreateWindowSurface(FakeVulkan.instance, window) }

    assertEquals(FailingAllocator.FAILURE_MESSAGE, failure.message)
    assertEquals(
      listOf(FakeVulkan.SurfaceDestruction(FakeVulkan.surface, allocator = null)), FakeVulkan.surfaceDestructions
    )
  }

  @Test
  fun `a surface with a custom allocator is destroyed with the same allocator`() = memScoped {
    glfwInitAllocator(allocator)
    initGlfwWith(FakeVulkan.loader)
    val window = createHiddenWindow()
    val vulkanAllocator = alloc<VkAllocationCallbacks>().ptr
    allocator.failsToDeallocate = true

    assertFailsWith<IllegalStateException> {
      glfwCreateWindowSurface(FakeVulkan.instance, window, vulkanAllocator)
    }

    assertEquals(
      listOf(FakeVulkan.SurfaceDestruction(FakeVulkan.surfaceOfCustomAllocator, vulkanAllocator)),
      FakeVulkan.surfaceDestructions
    )
  }

  private fun initGlfwWith(loader: PFN_vkGetInstanceProcAddr) {
    glfwInitVulkanLoader(loader)
    glfwInit()
  }

  private fun presentationSupportOf(queueFamilyIndex: VulkanQueueFamilyIndex): Boolean =
    glfwGetPhysicalDevicePresentationSupport(FakeVulkan.instance, FakeVulkan.physicalDevice, queueFamilyIndex)
}
