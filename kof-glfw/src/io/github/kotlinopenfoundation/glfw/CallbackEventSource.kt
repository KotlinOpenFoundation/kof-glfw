package io.github.kotlinopenfoundation.glfw

/**
 * Distributes the events of a GLFW callback, of which there can be only one, to any number of listeners.
 *
 * @param owner What the events belong to.
 * @param operation The name of the source, for error messages.
 * @param setCallback Sets the callback that calls `emit` with each event; called for the first listener.
 */
internal class CallbackEventSource<T>(
  private val owner: Owner,
  private val operation: String,
  private val setCallback: (emit: (T) -> Unit) -> Unit
) : GlfwEventSource<T> {

  /** The object whose events are delivered. */
  interface Owner {
    val isClosed: Boolean

    fun checkMainThread(operation: String)

    /** Runs [nativeCall], unless the owner is closed or this is not the main thread. */
    fun runCall(operation: String, nativeCall: () -> Unit)

    /** Runs the listeners of an event, in which the owner can be closed safely. */
    fun runCallback(callback: () -> Unit)
  }

  // replaced on each change, so an event is delivered to the listeners there were when it started
  private var registrations = emptyList<Registration>()
  private var isCallbackSet = false

  override fun listen(listener: (T) -> Unit): AutoCloseable {
    val registration = Registration(listener)
    owner.runCall(operation) {
      if (!isCallbackSet) {
        setCallback(::emit)
        isCallbackSet = true
      }
      registrations += registration
    }
    return registration
  }

  private fun emit(event: T) = owner.runCallback {
    var failures = emptyList<Throwable>()
    for (registration in registrations) {
      // a previous listener may have closed it, so the next ones could not use it anymore
      if (owner.isClosed) break
      runCatching { registration.listener(event) }.onFailure { failures += it }
    }
    failures.throwFirst()
  }

  private inner class Registration(val listener: (T) -> Unit) : AutoCloseable {
    override fun close() {
      owner.checkMainThread(operation)
      registrations -= this
    }
  }
}
