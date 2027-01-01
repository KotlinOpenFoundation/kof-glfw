package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.Bounds
import io.github.kotlinopenfoundation.geometry.FloatVector2
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwConnectionEvent
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformErrorGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwMonitorHandle
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwVideoMode
import kotlin.concurrent.Volatile

/**
 * A connected monitor, see [Glfw.monitors].
 *
 * Unless documented otherwise, it can be used only on the thread that initialized GLFW,
 * and only until it is disconnected or the session is closed.
 * Violations throw an [IllegalStateException].
 *
 * A monitor that is connected again is represented by a new object.
 *
 * @param name The name, which is the make and model or the name of the connector, depending on the platform.
 *   Several monitors can share it.
 *   It can be used on any thread, also after the monitor was disconnected.
 */
class GlfwMonitor internal constructor(
  private val session: Glfw,
  private val connectedHandle: GlfwMonitorHandle,
  val name: String
) {

  /** Whether the monitor is connected and the session open. Can be used on any thread. */
  @Volatile
  var isConnected: Boolean = true
    private set

  /**
   * The handle for calling functions of the wrapper, which bypass the checks of this class.
   *
   * They must not set the monitor callback, as the session needs it to notice disconnected monitors.
   */
  @GlfwNativeInterop
  val handle: GlfwMonitorHandle
    get() = checkedHandle("GlfwMonitor.handle")

  /** The position of the upper-left corner on the virtual desktop in screen coordinates. */
  val position: IntVector2
    get() = run("GlfwMonitor.position", ::glfwGetMonitorPos)

  /**
   * The area not covered by a task bar or menu bar of the system, in screen coordinates.
   * Wayland does not tell it, so it is the whole monitor there, with the size of the [videoMode].
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred, e.g. because the monitor is switched off.
   */
  val workArea: Bounds
    get() = run("GlfwMonitor.workArea") {
      checkSwitchedOn(it)
      glfwGetMonitorWorkarea(it)
    }

  /** The size of the display area in millimeters, which some systems do not know exactly or at all. */
  val physicalSize: IntVector2
    get() = run("GlfwMonitor.physicalSize", ::glfwGetMonitorPhysicalSize)

  /**
   * The ratio between the current and the default pixel density of the platform.
   * On Wayland, it is rounded up to an integer, so prefer [GlfwWindow.contentScale].
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  val contentScale: FloatVector2
    get() = run("GlfwMonitor.contentScale", ::glfwGetMonitorContentScale)

  /**
   * The current video mode, which a full-screen window may have changed.
   * Its size is in screen coordinates, but in pixels on Wayland.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred, e.g. because the monitor is switched off.
   */
  val videoMode: GlfwVideoMode
    get() = run("GlfwMonitor.videoMode", ::glfwGetVideoMode)

  /**
   * The supported video modes, ordered by color depth, area, width and refresh rate, starting with the lowest.
   * On Wayland, they have the order of the compositor, which usually sends only the current one.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred, e.g. because the monitor is switched off.
   */
  val videoModes: List<GlfwVideoMode>
    get() = run("GlfwMonitor.videoModes") {
      checkSwitchedOn(it)
      glfwGetVideoModes(it)
    }

  /** The gamma ramp of the monitor, or `null` on Wayland, where applications can neither read nor change it. */
  val gamma: GlfwMonitorGamma? = if (session.platform.supportsMonitorGamma) GlfwMonitorGamma(this) else null

  override fun toString(): String = "the monitor '$name'"

  internal fun markDisconnected() {
    isConnected = false
  }

  internal fun checkedHandle(operation: String): GlfwMonitorHandle {
    check(isConnected) { "$operation was used after $this was disconnected or the session was closed" }
    return connectedHandle
  }

  /** Returns the handle for a full-screen window, which ends the process on X11 if the monitor is gone. */
  internal fun fullScreenHandle(operation: String): GlfwMonitorHandle {
    val handle = checkedHandle(operation)
    checkSwitchedOn(handle)
    // an unplugged monitor can still have a current video mode, but does not support any
    check(glfwGetVideoModes(handle).isNotEmpty()) {
      "$operation was used with $this, which has no video modes, as it is being disconnected"
    }
    return handle
  }

  /** Throws if the monitor is off but not yet reported as disconnected, where GLFW can crash on X11 and macOS. */
  private fun checkSwitchedOn(handle: GlfwMonitorHandle) {
    val _ = glfwGetVideoMode(handle)
  }

  internal fun <T> run(operation: String, nativeCall: (GlfwMonitorHandle) -> T): T = session.calls.run(operation) {
    nativeCall(checkedHandle(operation))
  }
}

/** Returns the request that keeps the current video mode of the monitor with [handle]. */
internal fun currentVideoMode(handle: GlfwMonitorHandle): GlfwRequestedVideoMode {
  val mode = glfwGetVideoMode(handle)
  return GlfwRequestedVideoMode(IntVector2(mode.width, mode.height), mode.refreshRate)
}

/**
 * A monitor was connected or disconnected.
 *
 * @param monitor The monitor; only its [GlfwMonitor.name] can be used once [GlfwMonitor.isConnected] is `false`,
 *   which can also be the case for a connected one if it was disconnected shortly after.
 * @param connection Whether it was connected or disconnected.
 */
data class GlfwMonitorEvent(
  val monitor: GlfwMonitor,
  val connection: GlfwConnectionEvent
)
