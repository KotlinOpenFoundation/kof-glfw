package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.glfwNativeCall

/**
 * Runs the calls of a session that GLFW allows only on the main thread, which is the thread creating this object.
 *
 * GLFW forbids destroying objects in a callback, and may invoke callbacks during any call.
 * Code of the application that runs during a call can only be a callback,
 * so objects released meanwhile are destroyed when that call has returned.
 *
 * The system may also invoke callbacks without such a call, e.g. while a native dialog is open.
 * They are recognized if they use [runCallback], and what they defer runs with the next call.
 */
internal class MainThreadCalls {

  private val mainThread = currentThread
  private val deferredActions = ArrayDeque<() -> Unit>()

  /** Whether a call or callback is in progress, so the asking code runs in a callback; only for the main thread. */
  var isCallInProgress = false
    private set

  fun checkMainThread(operation: String) {
    check(currentThread === mainThread) { "$operation must be called on the thread that initialized GLFW" }
  }

  /**
   * Runs [nativeCall], then the actions deferred by callbacks invoked during it, also if it failed.
   * Actions deferred by callbacks invoked without a call run before it.
   *
   * @param operation The name of the called API, for the error message.
   */
  fun <T> run(operation: String, nativeCall: () -> T): T {
    checkMainThread(operation)
    if (isCallInProgress) return nativeCall()

    val earlierFailures = runDeferredActions()
    val result = runOutermost(nativeCall)
    val actionFailures = earlierFailures + runDeferredActions()

    if (actionFailures.isNotEmpty()) (listOfNotNull(result.exceptionOrNull()) + actionFailures).throwFirst()
    return result.getOrThrow()
  }

  /** Runs [callback], which GLFW invoked, so that it is recognized as one even if no call is in progress. */
  fun runCallback(callback: () -> Unit) {
    if (isCallInProgress) callback() else runOutermost(callback).getOrThrow()
  }

  /** Runs [release] now, or if called in a callback, once GLFW allows it. */
  fun release(operation: String, release: () -> Unit) {
    checkMainThread(operation)
    if (isCallInProgress) {
      runAfterCall(release)
      return
    }
    run(operation, release)
  }

  /** Runs [action] when the outermost call has returned; only for callbacks. Objects can be released in it. */
  fun runAfterCall(action: () -> Unit) {
    deferredActions += action
  }

  /** Runs the deferred actions, including the ones deferred meanwhile, and returns their failures. */
  @OptIn(GlfwNativeInterop::class)
  private fun runDeferredActions(): List<Throwable> {
    var failures = emptyList<Throwable>()
    while (deferredActions.isNotEmpty()) {
      val action = deferredActions.removeFirst()
      // one call of the wrapper, so that no call in the action throws the failure of another listener and aborts it
      runOutermost { glfwNativeCall(action) }.onFailure { failures += it }
    }
    return failures
  }

  private fun <T> runOutermost(nativeCall: () -> T): Result<T> {
    isCallInProgress = true
    try {
      return runCatching(nativeCall)
    } finally {
      isCallInProgress = false
    }
  }
}
