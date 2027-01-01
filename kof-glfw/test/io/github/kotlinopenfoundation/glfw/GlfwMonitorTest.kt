package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.Bounds
import io.github.kotlinopenfoundation.geometry.FloatVector2
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_CONNECTED
import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_DISCONNECTED
import io.github.kotlinopenfoundation.glfw.cinterop.GLFWwindowrefreshfun
import io.github.kotlinopenfoundation.glfw.cinterop.glfwSetMonitorCallback
import io.github.kotlinopenfoundation.glfw.cinterop.glfwSetWindowRefreshCallback
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwConnectionEvent
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwGammaRamp
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwVideoMode
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.invoke
import kotlin.test.*

private const val MONITOR_NAME = "Null SuperNoop 0"
private val VIDEO_MODE = GlfwVideoMode(1920, 1080, 8, 8, 8, 60)

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwMonitorTest {

  @Test
  fun `a monitor has the properties GLFW reports`() = withMonitor { _, monitor ->
    assertEquals(MONITOR_NAME, monitor.name)
    assertTrue(monitor.isConnected)
    assertEquals(IntVector2(0, 0), monitor.position)
    assertEquals(Bounds(0, 10, 1920, 1070), monitor.workArea)
    assertEquals(IntVector2(345, 194), monitor.physicalSize)
    assertEquals(FloatVector2(1f, 1f), monitor.contentScale)
    assertEquals(VIDEO_MODE, monitor.videoMode)
    assertEquals(listOf(VIDEO_MODE), monitor.videoModes)
  }

  @Test
  fun `a connected monitor is always the same object`() = withMonitor { glfw, monitor ->
    assertSame(monitor, glfw.primaryMonitor)
    assertSame(monitor, glfw.monitors.single())
  }

  @Test
  fun `a connected monitor is sent to the listeners`() = withMonitor { glfw, monitor ->
    val events = glfw.monitorEvents.record()

    glfw.sendConnection(monitor, GLFW_CONNECTED)

    assertEquals(listOf(GlfwMonitorEvent(monitor, GlfwConnectionEvent.Connected)), events)
    assertTrue(monitor.isConnected)
  }

  @Test
  fun `only the name of a disconnected monitor can be used by the listeners`() = withMonitor { glfw, monitor ->
    val events = glfw.monitorEvents.record()
    var nameInListener: String? = null
    glfw.monitorEvents.listen { event ->
      nameInListener = event.monitor.name
      assertFalse(event.monitor.isConnected)
      assertFailsWith<IllegalStateException> { event.monitor.videoMode }
    }

    glfw.sendConnection(monitor, GLFW_DISCONNECTED)

    assertEquals(listOf(GlfwMonitorEvent(monitor, GlfwConnectionEvent.Disconnected)), events)
    assertEquals(MONITOR_NAME, nameInListener)
  }

  /** GLFW may be going through its monitors during the callback, and would do it again if the video mode changed. */
  @Test
  fun `a monitor is sent after the call and is invalid before`() = withMonitor { glfw, monitor ->
    val events = glfw.monitorEvents.record()
    val handle = monitor.handle.nativePointer
    var eventsDuringCall: List<GlfwMonitorEvent>? = null
    var wasConnectedDuringCall = true

    glfw.invokeCallback(::glfwSetMonitorCallback) { callback ->
      callback(handle, GLFW_DISCONNECTED)
      eventsDuringCall = events.toList()
      wasConnectedDuringCall = monitor.isConnected
    }

    assertEquals(emptyList(), eventsDuringCall)
    assertFalse(wasConnectedDuringCall)
    assertEquals(1, events.size)
  }

  @Test
  fun `a monitor disconnected during a native dialog is sent with the next call`() =
    withMonitor { glfw, monitor ->
      val window = glfw.createTestWindow { fullScreenMonitor = monitor }
      val handle = monitor.handle.nativePointer
      val events = glfw.monitorEvents.record()
      glfw.monitorEvents.listen { window.close() }

      invokeCallbackWithoutCall(::glfwSetMonitorCallback) { callback -> callback(handle, GLFW_DISCONNECTED) }

      assertFalse(monitor.isConnected)
      assertEquals(emptyList(), events)
      glfw.pollEvents()
      assertEquals(1, events.size)
      assertTrue(window.isClosed)
    }

  /** As if both events were sent while the application shows a native dialog. */
  @Test
  fun `the failure of an earlier listener does not prevent a monitor event`() = withNullPlatformSession { glfw ->
    val window = glfw.createTestWindow()
    val windowHandle = window.handle.nativePointer
    val monitorHandle = glfw.untrackedMonitorHandle()
    val events = mutableListOf<GlfwMonitorEvent>()
    glfw.monitorEvents.listen { event ->
      window.title = "changed by the monitor listener"
      events += event
    }
    window.refreshRequests.listen { throw NoSuchElementException("listener") }

    invokeCallbackWithoutCall(
      { callback: GLFWwindowrefreshfun? -> glfwSetWindowRefreshCallback(windowHandle, callback) }
    ) { callback -> callback(windowHandle) }
    invokeCallbackWithoutCall(::glfwSetMonitorCallback) { callback -> callback(monitorHandle, GLFW_DISCONNECTED) }

    assertFailsWith<NoSuchElementException> { glfw.pollEvents() }
    assertEquals(listOf(GlfwConnectionEvent.Disconnected), events.map { it.connection })
  }

  @Test
  fun `a monitor that was not used before is sent when it is disconnected`() = withNullPlatformSession { glfw ->
    val events = glfw.monitorEvents.record()
    val handle = glfw.untrackedMonitorHandle()

    glfw.invokeCallback(::glfwSetMonitorCallback) { callback -> callback(handle, GLFW_DISCONNECTED) }

    assertEquals(listOf(MONITOR_NAME), events.map { it.monitor.name })
    assertFalse(events.single().monitor.isConnected)
  }

  @Test
  fun `a disconnected monitor is invalid also without a listener`() = withMonitor { glfw, monitor ->
    glfw.sendConnection(monitor, GLFW_DISCONNECTED)

    assertFalse(monitor.isConnected)
    val failure = assertFailsWith<IllegalStateException> { monitor.position }
    assertEquals(
      "GlfwMonitor.position was used after the monitor '$MONITOR_NAME' was disconnected or the session was closed",
      failure.message
    )
    assertFailsWith<IllegalStateException> { monitor.handle }
    assertFailsWith<IllegalStateException> { monitor.gamma?.ramp }
  }

  /** The handle stays valid on the Null platform, as if GLFW reused it for another monitor. */
  @Test
  fun `a monitor with the handle of a disconnected one is a new object`() = withMonitor { glfw, monitor ->
    glfw.sendConnection(monitor, GLFW_DISCONNECTED)

    val other = glfw.monitors.single()

    assertNotSame(monitor, other)
    assertEquals(VIDEO_MODE, other.videoMode)
    assertFalse(monitor.isConnected)
  }

  @Test
  fun `closing the session makes its monitors invalid`() {
    val glfw = Glfw.initialize { platform = GlfwPlatform.Null }
    val monitor = glfw.monitors.single()

    glfw.close()

    assertFalse(monitor.isConnected)
    assertEquals(MONITOR_NAME, monitor.name)
    assertFailsWith<IllegalStateException> { monitor.videoMode }
    assertFailsWith<IllegalStateException> { glfw.monitors }
    assertFailsWith<IllegalStateException> { glfw.primaryMonitor }
    assertFailsWith<IllegalStateException> { glfw.monitorEvents.listen { } }
  }

  @Test
  fun `a disconnected monitor is invalid also if a listener fails`() = withMonitor { glfw, monitor ->
    glfw.monitorEvents.listen { throw NoSuchElementException("listener") }

    assertFailsWith<NoSuchElementException> { glfw.sendConnection(monitor, GLFW_DISCONNECTED) }

    assertFalse(monitor.isConnected)
  }

  @Test
  fun `only the name and connection of a monitor can be used on another thread`() = withMonitor { glfw, monitor ->
    assertEquals(MONITOR_NAME, onOtherThread { monitor.name }.getOrThrow())
    assertTrue(onOtherThread { monitor.isConnected }.getOrThrow())
    assertFailsWith<IllegalStateException> { onOtherThread { monitor.videoMode }.getOrThrow() }
    assertFailsWith<IllegalStateException> { onOtherThread { glfw.monitors }.getOrThrow() }
  }

  @Test
  fun `a gamma ramp can be replaced`() = withGamma { gamma ->
    val channel = UShortArray(256) { (it * 100).toUShort() }
    val ramp = GlfwGammaRamp(channel, channel, channel)

    gamma.setRamp(ramp)

    assertEquals(ramp, gamma.ramp)
  }

  @Test
  fun `a gamma ramp of another size is refused`() = withGamma { gamma ->
    val original = gamma.ramp
    val channel = UShortArray(128)

    val failure = assertFailsWith<IllegalArgumentException> { gamma.setRamp(GlfwGammaRamp(channel, channel, channel)) }

    assertEquals("The gamma ramp of the monitor '$MONITOR_NAME' has 256 entries, not 128", failure.message)
    assertEquals(original, gamma.ramp)
  }

  @Test
  fun `the gamma exponent 1 sets a linear ramp`() = withGamma { gamma ->
    gamma.setExponent(1f)

    val ramp = assertNotNull(gamma.ramp)
    assertEquals(0u, ramp.red.first())
    assertEquals(128 * 257, ramp.red[128].toInt())
    assertEquals(UShort.MAX_VALUE, ramp.red.last())
  }

  @Test
  fun `an invalid gamma exponent is refused`() = withGamma { gamma ->
    for (exponent in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY)) {
      assertFailsWith<InvalidValueGlfwException> { gamma.setExponent(exponent) }
    }
  }

  @Test
  fun `gamma is missing only on Wayland`() {
    assertEquals(listOf(GlfwPlatform.Wayland), GlfwPlatform.entries.filterNot { it.supportsMonitorGamma })
  }

  private fun withMonitor(test: (Glfw, GlfwMonitor) -> Unit) = withNullPlatformSession { glfw ->
    test(glfw, glfw.monitors.single())
  }

  private fun withGamma(test: (GlfwMonitorGamma) -> Unit) = withMonitor { _, monitor ->
    test(assertNotNull(monitor.gamma))
  }

  /** Sends an event of [monitor] without changing the monitors of GLFW. */
  private fun Glfw.sendConnection(monitor: GlfwMonitor, connection: Int) {
    val handle = monitor.handle.nativePointer
    invokeCallback(::glfwSetMonitorCallback) { callback -> callback(handle, connection) }
  }

  /** Returns the handle of the monitor with the C binding, so the session does not know it yet. */
  private fun Glfw.untrackedMonitorHandle() =
    calls.run("test") { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetPrimaryMonitor() }
}
