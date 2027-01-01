package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.cinterop.GLFWglproc
import io.github.kotlinopenfoundation.glfw.wrapper.*
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformErrorGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import kotlinx.cinterop.ExperimentalForeignApi
import kotlin.concurrent.AtomicReference
import kotlin.native.concurrent.ThreadLocal

/** The context that is current on this thread, unless the wrapper made another one current. */
@ThreadLocal
private var contextOfThread: GlfwContext? = null

/**
 * The OpenGL or OpenGL ES context of a [GlfwContextWindow].
 *
 * It can be used on any thread until its window is closed, but it can be current only on one thread at a time.
 * To use it on another thread, [detach] it on the old one first.
 *
 * A thread must also detach it before it ends, best in a `finally` block.
 * Otherwise the context stays current there, and neither its window nor the session can be closed anymore.
 *
 * Violations throw an [IllegalStateException].
 * They are not noticed for a context made current with the wrapper, so applications should not mix both.
 */
class GlfwContext internal constructor(private val window: GlfwContextWindow) {

  /** The thread on which this context is current. */
  private val thread = AtomicReference<Any?>(null)

  /**
   * Makes this context current on the calling thread, instead of the one that was current before.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  fun makeCurrent() {
    window.checkOpen("GlfwContext.makeCurrent")
    val claimed = thread.compareAndSet(null, currentThread)
    check(claimed || isCurrent) { "GlfwContext.makeCurrent was called while $this is current on another thread" }

    switchContext(this)
  }

  /**
   * Makes no context current on the calling thread.
   * It has no effect if this context is not current there, also after its window was closed.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  fun detach() {
    if (isCurrent) switchContext(null)
  }

  /**
   * Shows what was drawn, by swapping the front and back buffers of the window.
   * It waits for the number of screen updates set by [setSwapInterval].
   *
   * The context must be current on the calling thread, which GLFW requires only on some platforms.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  fun swapBuffers() {
    checkCurrent("GlfwContext.swapBuffers")
    glfwSwapBuffers(window.openHandle)
  }

  /**
   * Sets the number of screen updates [swapBuffers] waits for, which is called vertical synchronization.
   * The initial value depends on the platform, and some drivers ignore the value.
   *
   * The context must be current on the calling thread.
   *
   * @param interval The number of screen updates, or 0 for not waiting.
   *   A negative number does not wait if a frame is late, which requires the extension `WGL_EXT_swap_control_tear`
   *   or `GLX_EXT_swap_control_tear`.
   * @throws IllegalArgumentException If [interval] is negative and the context does not support such an extension.
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  fun setSwapInterval(interval: Int) {
    checkCurrent("GlfwContext.setSwapInterval")
    // without the extension, it is an X11 error, which ends the process
    require(interval >= 0 || LATE_SWAP_EXTENSIONS.any(::glfwExtensionSupported)) {
      "The swap interval $interval requires ${LATE_SWAP_EXTENSIONS.joinToString(" or ")}, which $this does not support"
    }
    glfwSwapInterval(interval)
  }

  /**
   * Returns whether the context supports [extension], which belongs to OpenGL, OpenGL ES or the context creation API.
   *
   * The context must be current on the calling thread.
   * The result does not change, but each call searches all extensions.
   *
   * @throws InvalidValueGlfwException If [extension] is empty.
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  fun isExtensionSupported(extension: String): Boolean {
    checkCurrent("GlfwContext.isExtensionSupported")
    return glfwExtensionSupported(extension)
  }

  /**
   * Returns the address of the OpenGL or OpenGL ES function [name], or `null` if it is not available.
   *
   * The context must be current on the calling thread.
   * The address is valid only for this context, until its window is closed.
   * There may be an address although the function is not supported,
   * so check the version returned by the OpenGL function `glGetString`, or [isExtensionSupported] first.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  @GlfwNativeInterop
  @OptIn(ExperimentalForeignApi::class)
  fun getProcAddress(name: String): GLFWglproc? {
    checkCurrent("GlfwContext.getProcAddress")
    return glfwGetProcAddress(name)
  }

  override fun toString(): String = "the context of the window created as '${window.initialTitle}'"

  /** Returns the handle for sharing the objects of this context, which must be open and not current elsewhere. */
  internal fun shareableHandle(operation: String): GlfwWindowHandle {
    window.checkOpen(operation)
    checkNotCurrentElsewhere(operation)
    return window.openHandle
  }

  /** Checks what GLFW requires for closing the window, and on Windows for sharing the objects of this context. */
  internal fun checkNotCurrentElsewhere(operation: String) {
    check(thread.value == null || isCurrent) {
      "$operation was called while $this is current on another thread, which must detach it first, also before it ends"
    }
  }

  /** Forgets that this context is current on the calling thread, as closing the window detaches it. */
  internal fun forgetThread() {
    if (!isCurrent) return
    contextOfThread = null
    thread.value = null
  }

  private val isCurrent: Boolean
    get() = thread.value === currentThread

  private fun checkCurrent(operation: String) {
    window.checkOpen(operation)
    check(isCurrent) { "$operation was called although $this is not current on the calling thread" }
  }

  internal companion object {

    private val LATE_SWAP_EXTENSIONS = listOf("WGL_EXT_swap_control_tear", "GLX_EXT_swap_control_tear")

    /**
     * Runs [create], during which GLFW makes the new context current and then the previous one again.
     * If that fails, another context or none stays current, also if the window was created.
     */
    internal fun trackCreation(create: () -> GlfwContextWindow): GlfwContextWindow {
      var created: GlfwContextWindow? = null
      try {
        return create().also { created = it }
      } finally {
        updateContextOfThread(created?.context)
      }
    }

    private fun switchContext(target: GlfwContext?) {
      try {
        glfwMakeContextCurrent(target?.window?.openHandle)
      } finally {
        // if it failed, the previous context or none is current, depending on the platform
        updateContextOfThread(target)
      }
    }

    /** Asks GLFW whether the previous context, [candidate] or none is current now. */
    private fun updateContextOfThread(candidate: GlfwContext?) {
      val contexts = setOfNotNull(contextOfThread, candidate)
      val currentWindow = glfwGetCurrentContext()
      val current = contexts.find { it.window.openHandle == currentWindow }

      contextOfThread = current
      current?.thread?.value = currentThread
      contexts.filter { it !== current }.forEach { it.thread.value = null }
    }
  }
}
