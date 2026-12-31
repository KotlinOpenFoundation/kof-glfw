package io.github.kotlinopenfoundation.glfw

/**
 * Runs the calls of a session that GLFW allows only on the main thread, which is the thread creating this object.
 *
 * GLFW forbids destroying objects in a callback, and may invoke callbacks during any call.
 * Code of the application that runs during a call can only be a callback,
 * so objects released meanwhile are destroyed when that call has returned.
 */
internal class MainThreadCalls {

  private val mainThread = currentThread
  private val deferredReleases = ArrayDeque<() -> Unit>()

  /** Whether a call is in progress, so the code asking for it runs in a callback; only valid on the main thread. */
  var isCallInProgress = false
    private set

  fun checkMainThread(operation: String) {
    check(currentThread === mainThread) { "$operation must be called on the thread that initialized GLFW" }
  }

  /**
   * Runs [nativeCall], then the releases deferred by callbacks invoked during it, also if it failed.
   *
   * @param operation The name of the called API, for the error message.
   */
  fun <T> run(operation: String, nativeCall: () -> T): T {
    checkMainThread(operation)
    if (isCallInProgress) return nativeCall()

    val result = runOutermost(nativeCall)
    val failures = listOfNotNull(result.exceptionOrNull()) + runDeferredReleases()
    throwFirst(failures)
    return result.getOrThrow()
  }

  /** Runs [release] now, or when the call in progress has returned. */
  fun release(operation: String, release: () -> Unit) {
    checkMainThread(operation)
    if (isCallInProgress) {
      deferredReleases += release
      return
    }
    run(operation, release)
  }

  /** Runs the deferred releases, including the ones deferred meanwhile, and returns their failures. */
  private fun runDeferredReleases(): List<Throwable> = buildList {
    while (deferredReleases.isNotEmpty()) {
      runOutermost(deferredReleases.removeFirst()).exceptionOrNull()?.let(::add)
    }
  }

  private fun <T> runOutermost(nativeCall: () -> T): Result<T> {
    isCallInProgress = true
    try {
      return runCatching(nativeCall)
    } finally {
      isCallInProgress = false
    }
  }

  private fun throwFirst(failures: List<Throwable>) {
    val first = failures.firstOrNull() ?: return
    failures.drop(1).forEach(first::addSuppressed)
    throw first
  }
}
