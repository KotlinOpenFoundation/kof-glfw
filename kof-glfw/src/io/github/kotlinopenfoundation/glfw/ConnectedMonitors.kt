package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwConnectionEvent
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetMonitorName
import io.github.kotlinopenfoundation.glfw.wrapper.glfwSetMonitorCallback
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwMonitorHandle

/**
 * Keeps one [GlfwMonitor] for each connected monitor of a session, and windows away from disconnected ones.
 *
 * GLFW may reuse the handle of a disconnected monitor for another one,
 * so the monitor callback is set from the beginning and not with the first listener.
 *
 * @param eventOwner What the events belong to.
 */
internal class ConnectedMonitors(private val session: Glfw, eventOwner: CallbackEventSource.Owner) {

  private val monitorsByHandle = mutableMapOf<GlfwMonitorHandle, GlfwMonitor>()
  private var emit: (GlfwMonitorEvent) -> Unit = {}

  val events: GlfwEventSource<GlfwMonitorEvent> = CallbackEventSource(eventOwner, "Glfw.monitorEvents") { emit = it }

  init {
    glfwSetMonitorCallback(::update)
  }

  /** Returns the monitor with [handle], which must be connected. */
  operator fun get(handle: GlfwMonitorHandle): GlfwMonitor =
    monitorsByHandle.getOrPut(handle) { GlfwMonitor(session, handle, glfwGetMonitorName(handle)) }

  /** Forgets all monitors when the session is closed. */
  fun clear() {
    monitorsByHandle.values.forEach(GlfwMonitor::markDisconnected)
    monitorsByHandle.clear()
  }

  private fun update(handle: GlfwMonitorHandle, connection: GlfwConnectionEvent) {
    val monitor = get(handle)
    // not now, as GLFW is going through its monitors: a listener changing the video mode would make Windows
    // send another change, and GLFW would then report and free the remaining monitors twice
    session.calls.runAfterCall { emit(GlfwMonitorEvent(monitor, connection)) }

    if (connection == GlfwConnectionEvent.Disconnected) disconnect(handle, monitor)
  }

  private fun disconnect(handle: GlfwMonitorHandle, monitor: GlfwMonitor) {
    monitor.markDisconnected()
    try {
      // GLFW did this already, but a window listener may have entered full screen again,
      // and the window would then use the monitor after GLFW frees it
      session.existingWindows.toList()
        .mapNotNull { window -> runCatching { window.leaveDisconnectedMonitor(handle) }.exceptionOrNull() }
        .throwFirst()
    } finally {
      // last, as a window listener asking for the monitor of another window would add it again
      monitorsByHandle -= handle
    }
  }
}
