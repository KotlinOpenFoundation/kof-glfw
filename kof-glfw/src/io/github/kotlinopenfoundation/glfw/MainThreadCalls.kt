package io.github.kotlinopenfoundation.glfw

/**
 * Runs the calls of a session that GLFW allows only on the main thread, which is the thread creating this object.
 *
 * GLFW forbids destroying objects in a callback, and may invoke callbacks during any call.
 * Code of the application that runs during a call can only be a callback,
 * so objects released meanwhile are destroyed when that call has returned.
 *
 * The system may also invoke callbacks without such a call, e.g. while a native dialog is open.
 * They are recognized if they use [runCallback], and objects released by them are destroyed by the next call.
 */
internal class MainThreadCalls {

  private val mainThread = currentThread
  private val deferredReleases = ArrayDeque<() -> Unit>()

  /** Whether a call or callback is in progress, so the asking code runs in a callback; only for the main thread. */
  var isCallInProgress = false
    private set

  fun checkMainThread(operation: String) {
    check(currentThread === mainThread) { "$operation must be called on the thread that initialized GLFW" }
  }

  /**
   * Runs [nativeCall], then the releases deferred by callbacks invoked during it, also if it failed.
   * Releases deferred by callbacks invoked without a call run before it.
   *
   * @param operation The name of the called API, for the error message.
   */
  fun <T> run(operation: String, nativeCall: () -> T): T {
    checkMainThread(operation)
    if (isCallInProgress) return nativeCall()

    val earlierFailures = runDeferredReleases()
    val result = runOutermost(nativeCall)
    val releaseFailures = earlierFailures + runDeferredReleases()

    if (releaseFailures.isNotEmpty()) (listOfNotNull(result.exceptionOrNull()) + releaseFailures).throwFirst()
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
      deferredReleases += release
      return
    }
    run(operation, release)
  }

  /** Runs the deferred releases, including the ones deferred meanwhile, and returns their failures. */
  private fun runDeferredReleases(): List<Throwable> {
    var failures = emptyList<Throwable>()
    while (deferredReleases.isNotEmpty()) {
      runOutermost(deferredReleases.removeFirst()).onFailure { failures += it }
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
