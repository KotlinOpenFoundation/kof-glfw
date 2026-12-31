package io.github.kotlinopenfoundation.glfw

/**
 * Delivers the events of one kind, e.g. [GlfwWindow.keyEvents], to listeners.
 *
 * Listeners run on the thread that initialized GLFW, before the call that caused the event returns.
 * This is usually [Glfw.pollEvents], but some systems send events during other calls too,
 * or without a call while the application shows a native dialog.
 *
 * A listener can cause another event, e.g. by resizing the window, which is delivered immediately.
 * The listeners after it then get the current event last, although it is outdated:
 * a listener that needs the current state should read it from the window.
 *
 * If listeners throw, the other ones still get the event.
 * Then the outermost GLFW call in progress throws the first exception, with the later ones suppressed;
 * without a call, the next one throws it.
 *
 * @param T The type of the events.
 */
interface GlfwEventSource<out T> {

  /**
   * Calls [listener] for each event, after the listeners added before,
   * until the returned registration or the source of the events is closed.
   *
   * Adding or closing a registration in a listener takes effect from the next event.
   *
   * @return The registration, which can be ignored to listen as long as the source of the events exists.
   */
  fun listen(listener: (T) -> Unit): AutoCloseable
}
