package io.github.kotlinopenfoundation.glfw.wrapper.types

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointed
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop

/**
 * Provides custom heap memory allocation, reallocation, and deallocation.
 *
 * The functions must not call any GLFW function.
 * They may be called from any thread that calls GLFW functions,
 * also while GLFW is being initialized or terminated.
 *
 * An exception thrown by an allocator function is rethrown by the GLFW function that triggered the allocation;
 * a failed allocation or reallocation then returns `null` to GLFW.
 *
 * @param T The type of user data that is passed to allocation methods, which extends [CPointed].
 * @since GLFW 3.4
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
interface MemoryAllocator<T : CPointed> {
  /**
   * Returns a memory block at least [size] bytes long, or `null` if allocation failed.
   *
   * The block must be aligned for any object type, like blocks returned by `malloc`.
   * The size is always greater than zero.
   */
  fun allocate(size: ULong, userData: CPointer<T>?): COpaquePointer?

  /**
   * Resizes the specified memory block to at least [size] bytes, keeping its contents,
   * and returns the possibly moved block, or `null` if reallocation failed.
   *
   * The returned block must be aligned for any object type, like blocks returned by `realloc`.
   * The block is never `null`, and the size is always greater than zero.
   */
  fun reallocate(block: COpaquePointer?, size: ULong, userData: CPointer<T>?): COpaquePointer?

  /** Deallocates the specified memory block, which is never `null`. */
  fun deallocate(block: COpaquePointer?, userData: CPointer<T>?)
}
