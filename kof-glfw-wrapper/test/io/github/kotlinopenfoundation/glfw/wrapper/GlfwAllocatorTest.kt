package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.exception.NotInitializedGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.types.MemoryAllocator
import kotlinx.cinterop.COpaque
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.free
import platform.posix.malloc
import platform.posix.realloc
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwAllocatorTest {

  @AfterTest
  fun restoreDefaultAllocator() {
    glfwInitAllocator<COpaque>(null)
  }

  @Test
  fun `an allocator set while GLFW is initialized is not used by the running instance`() {
    val runningAllocator = CountingAllocator()
    val nextAllocator = CountingAllocator()
    glfwInitAllocator(runningAllocator)

    withHiddenWindow(setHints = { glfwInitAllocator(nextAllocator) }) {}

    assertEquals(0, nextAllocator.allocationCount)
  }

  @Test
  fun `an allocator set while GLFW is initialized is used by the next initialization`() {
    val nextAllocator = CountingAllocator()
    withGlfw { glfwInitAllocator(nextAllocator) }

    withGlfw {}

    assertTrue(nextAllocator.allocationCount > 0)
  }

  @Test
  fun `GLFW is terminated if a callback failed during its initialization`() {
    glfwInitAllocator(CallbackFailureAllocator())

    assertFailsWith<IllegalStateException> { glfwInit() }

    assertFailsWith<NotInitializedGlfwException> { glfwGetMonitors() }
  }

  /** Allocates memory successfully, but leaves a callback failure behind. */
  private class CallbackFailureAllocator : MemoryAllocator<COpaque> by CountingAllocator() {
    override fun allocate(size: ULong, userData: CPointer<COpaque>?): COpaquePointer? {
      recordCallbackFailure(IllegalStateException("callback failure"))
      return malloc(size)
    }
  }

  private class CountingAllocator : MemoryAllocator<COpaque> {
    var allocationCount = 0

    override fun allocate(size: ULong, userData: CPointer<COpaque>?): COpaquePointer? {
      allocationCount++
      return malloc(size)
    }

    override fun reallocate(block: COpaquePointer?, size: ULong, userData: CPointer<COpaque>?): COpaquePointer? {
      allocationCount++
      return realloc(block, size)
    }

    override fun deallocate(block: COpaquePointer?, userData: CPointer<COpaque>?) {
      free(block)
    }
  }
}
