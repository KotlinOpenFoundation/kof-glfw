package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwConnectionEvent
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetMonitorName
import io.github.kotlinopenfoundation.glfw.wrapper.glfwSetMonitorCallback
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwMonitorHandle

/**
 * Keeps one [GlfwMonitor] for each connected monitor of a session.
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
    // as a callback, so that no window is destroyed before all of them left a disconnected monitor
    glfwSetMonitorCallback { handle, connection -> session.calls.runCallback { update(handle, connection) } }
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
    try {
      if (connection == GlfwConnectionEvent.Disconnected) disconnect(handle, monitor)
    } finally {
      emit(GlfwMonitorEvent(monitor, connection))
    }
  }

  private fun disconnect(handle: GlfwMonitorHandle, monitor: GlfwMonitor) {
    monitorsByHandle -= handle
    // before the listeners run, as GLFW provides only the name of a disconnected monitor
    monitor.markDisconnected()

    // GLFW did this already, but a window listener may have entered full screen again,
    // and the window would then use the monitor after GLFW frees it
    session.openWindows.toList()
      .mapNotNull { window -> runCatching { window.leaveDisconnectedMonitor(handle) }.exceptionOrNull() }
      .throwFirst()
  }
}
