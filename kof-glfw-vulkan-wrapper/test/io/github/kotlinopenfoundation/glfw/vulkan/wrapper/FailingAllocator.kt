package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.types.MemoryAllocator
import kotlinx.cinterop.COpaque
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.free
import platform.posix.malloc
import platform.posix.realloc

/** Allocator that throws on deallocation, after freeing the memory, while [failsToDeallocate] is set. */
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
internal class FailingAllocator : MemoryAllocator<COpaque> {
  var failsToDeallocate = false

  override fun allocate(size: ULong, userData: CPointer<COpaque>?): COpaquePointer? = malloc(size)

  override fun reallocate(block: COpaquePointer?, size: ULong, userData: CPointer<COpaque>?): COpaquePointer? =
    realloc(block, size)

  override fun deallocate(block: COpaquePointer?, userData: CPointer<COpaque>?) {
    free(block)
    check(!failsToDeallocate) { FAILURE_MESSAGE }
  }

  companion object {
    const val FAILURE_MESSAGE = "deallocation failure of the test"
  }
}
